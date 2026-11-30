package nomowanderer.pack;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.resources.IoSupplier;
import nomowanderer.NoMoWandererConstants;
import nomowanderer.signs.NoSolicitingHangingSignVariant;
import nomowanderer.signs.NoSolicitingSignRegistry;
import nomowanderer.signs.NoSolicitingSignVariant;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In-memory {@link PackResources} that generates client assets (blockstates, item definitions,
 * layered item models, fallback {@code en_us} lang entries) and server data (loot tables,
 * shapeless upgrade recipes, and tags) for all registered vanilla and modded No Soliciting Sign variants.
 */
public class DynamicSignPackResources implements PackResources {

    private static final Gson GSON = new Gson();
    private static final Identifier ITEM_OVERLAY_TEXTURE = Identifier.fromNamespaceAndPath(
            NoMoWandererConstants.MODID, "item/no_soliciting_sign_overlay");
    private static final Identifier HANGING_ITEM_OVERLAY_TEXTURE = Identifier.fromNamespaceAndPath(
            NoMoWandererConstants.MODID, "item/no_soliciting_hanging_sign_overlay");
    private static final Identifier FALLBACK_SIGN_ITEM_ID = Identifier.withDefaultNamespace("oak_sign");
    private static final Identifier FALLBACK_HANGING_SIGN_ITEM_ID = Identifier.withDefaultNamespace("oak_hanging_sign");

    private static final Set<String> CLIENT_NAMESPACES = Set.of(NoMoWandererConstants.MODID);
    private static final Set<String> SERVER_NAMESPACES = Set.of(NoMoWandererConstants.MODID, "minecraft");

    private final PackLocationInfo location;
    private final PackType packType;
    private volatile @Nullable Map<Identifier, byte[]> resources;

    public DynamicSignPackResources(PackLocationInfo location, PackType packType) {
        this.location = location;
        this.packType = packType;
    }

    @Override
    public PackLocationInfo location() {
        return this.location;
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Override
    public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier location) {
        if (type != this.packType) {
            return null;
        }
        byte[] data = getOrBuildResources().get(location);
        return data != null ? () -> new ByteArrayInputStream(data) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
        if (type != this.packType) {
            return;
        }
        String prefix = directory.isEmpty() ? "" : (directory.endsWith("/") ? directory : directory + "/");
        for (Map.Entry<Identifier, byte[]> entry : getOrBuildResources().entrySet()) {
            Identifier id = entry.getKey();
            if (id.getNamespace().equals(namespace) && id.getPath().startsWith(prefix)) {
                byte[] data = entry.getValue();
                output.accept(id, () -> new ByteArrayInputStream(data));
            }
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        if (type != this.packType) {
            return Set.of();
        }
        return this.packType == PackType.CLIENT_RESOURCES ? CLIENT_NAMESPACES : SERVER_NAMESPACES;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable T getMetadataSection(MetadataSectionType<T> metadataSerializer) {
        if (metadataSerializer == PackMetadataSection.forPackType(this.packType)
                || metadataSerializer == PackMetadataSection.FALLBACK_TYPE) {
            return (T) new PackMetadataSection(
                    Component.literal("NoMoWanderer Dynamic Sign Resources"),
                    SharedConstants.getCurrentVersion().packVersion(this.packType).minorRange()
            );
        }
        return null;
    }

    @Override
    public void close() {
        // Nothing to close for in-memory pack.
    }

    private Map<Identifier, byte[]> getOrBuildResources() {
        Map<Identifier, byte[]> cached = this.resources;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (this.resources == null) {
                this.resources = this.packType == PackType.CLIENT_RESOURCES
                        ? buildClientResources()
                        : buildServerData();
            }
            return this.resources;
        }
    }

    private static Map<Identifier, byte[]> buildClientResources() {
        Map<Identifier, byte[]> map = new HashMap<>();
        Collection<NoSolicitingSignVariant> variants = NoSolicitingSignRegistry.getAll();
        JsonObject lang = new JsonObject();

        for (NoSolicitingSignVariant variant : variants) {
            String standPath = variant.standingId().getPath();
            String wallPath = variant.wallId().getPath();
            String itemPath = variant.itemId().getPath();

            // 1. Standing sign blockstate -> references source standing sign's _rot_0..3 block models
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "blockstates/" + standPath + ".json"),
                    buildStandingBlockstate(variant.sourceStandingSignId()));

            // 2. Wall sign blockstate -> references source wall sign's block model
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "blockstates/" + wallPath + ".json"),
                    buildWallBlockstate(variant.resolveSourceWallSignId()));

            // 3. Item model definition (26.x assets/<ns>/items/<id>.json)
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "items/" + itemPath + ".json"),
                    buildItemDefinition(itemPath));

            // 4. Layered item model (source sign texture + no-soliciting overlay)
            Identifier sourceItemId = variant.resolveSourceSignItemId().orElse(FALLBACK_SIGN_ITEM_ID);
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "models/item/" + itemPath + ".json"),
                    buildItemModel(sourceItemId, ITEM_OVERLAY_TEXTURE));

            // 5. Fallback en_us lang entries
            String displayName = variant.displayName();
            lang.addProperty("block." + NoMoWandererConstants.MODID + "." + standPath, displayName);
            lang.addProperty("item." + NoMoWandererConstants.MODID + "." + itemPath, displayName);
        }

        for (NoSolicitingHangingSignVariant variant : NoSolicitingSignRegistry.getAllHanging()) {
            String ceilingPath = variant.ceilingId().getPath();
            String wallPath = variant.wallId().getPath();
            String itemPath = variant.itemId().getPath();

            // 1. Ceiling hanging sign blockstate -> references source ceiling sign's _rot_0..3 & _attached_rot_0..3 models
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "blockstates/" + ceilingPath + ".json"),
                    buildCeilingHangingBlockstate(variant.sourceCeilingSignId()));

            // 2. Wall hanging sign blockstate -> references source wall hanging sign's block model
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "blockstates/" + wallPath + ".json"),
                    buildWallBlockstate(variant.resolveSourceWallHangingSignId()));

            // 3. Item model definition
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "items/" + itemPath + ".json"),
                    buildItemDefinition(itemPath));

            // 4. Layered item model (source hanging sign texture + hanging no-soliciting overlay)
            Identifier sourceItemId = variant.resolveSourceSignItemId().orElse(FALLBACK_HANGING_SIGN_ITEM_ID);
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "models/item/" + itemPath + ".json"),
                    buildItemModel(sourceItemId, HANGING_ITEM_OVERLAY_TEXTURE));

            // 5. Fallback en_us lang entries
            String displayName = variant.displayName();
            lang.addProperty("block." + NoMoWandererConstants.MODID + "." + ceilingPath, displayName);
            lang.addProperty("item." + NoMoWandererConstants.MODID + "." + itemPath, displayName);
        }

        putJson(map,
                Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "lang/en_us.json"),
                lang);

        return map;
    }

    private static Map<Identifier, byte[]> buildServerData() {
        Map<Identifier, byte[]> map = new HashMap<>();
        Collection<NoSolicitingSignVariant> variants = NoSolicitingSignRegistry.getAll();

        JsonArray axeMineableValues = new JsonArray();
        JsonArray signBlockTagValues = new JsonArray();
        JsonArray signItemTagValues = new JsonArray();
        JsonArray ceilingHangingTagValues = new JsonArray();
        JsonArray wallHangingTagValues = new JsonArray();
        JsonArray hangingBlockTagValues = new JsonArray();
        JsonArray hangingItemTagValues = new JsonArray();

        for (NoSolicitingSignVariant variant : variants) {
            String standPath = variant.standingId().getPath();
            String itemPath = variant.itemId().getPath();

            // 1. Standing sign block loot table (wall signs share this via overrideLootTable)
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "loot_table/blocks/" + standPath + ".json"),
                    buildLootTable(variant.itemId()));

            // 2. Shapeless 1:1 upgrade recipe: source sign + green dye + red dye -> No Soliciting Sign
            Optional<Identifier> sourceItemId = variant.resolveSourceSignItemId();
            sourceItemId.ifPresent(srcItem -> putJson(
                    map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "recipe/" + itemPath + ".json"),
                    buildUpgradeRecipe(srcItem, variant.itemId(), "no_soliciting_sign")
            ));

            // 3. Tags
            String standIdStr = variant.standingId().toString();
            String wallIdStr = variant.wallId().toString();
            String itemIdStr = variant.itemId().toString();

            axeMineableValues.add(standIdStr);
            axeMineableValues.add(wallIdStr);
            signBlockTagValues.add(standIdStr);
            signBlockTagValues.add(wallIdStr);
            signItemTagValues.add(itemIdStr);
        }

        for (NoSolicitingHangingSignVariant variant : NoSolicitingSignRegistry.getAllHanging()) {
            String ceilingPath = variant.ceilingId().getPath();
            String itemPath = variant.itemId().getPath();

            // 1. Ceiling hanging sign block loot table (wall hanging signs share this via overrideLootTable)
            putJson(map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "loot_table/blocks/" + ceilingPath + ".json"),
                    buildLootTable(variant.itemId()));

            // 2. Shapeless 1:1 upgrade recipe: source hanging sign + green dye + red dye -> No Soliciting Hanging Sign
            Optional<Identifier> sourceItemId = variant.resolveSourceSignItemId();
            sourceItemId.ifPresent(srcItem -> putJson(
                    map,
                    Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "recipe/" + itemPath + ".json"),
                    buildUpgradeRecipe(srcItem, variant.itemId(), "no_soliciting_hanging_sign")
            ));

            // 3. Tags
            String ceilingIdStr = variant.ceilingId().toString();
            String wallIdStr = variant.wallId().toString();
            String itemIdStr = variant.itemId().toString();

            axeMineableValues.add(ceilingIdStr);
            axeMineableValues.add(wallIdStr);
            ceilingHangingTagValues.add(ceilingIdStr);
            wallHangingTagValues.add(wallIdStr);
            signBlockTagValues.add(ceilingIdStr);
            signBlockTagValues.add(wallIdStr);
            signItemTagValues.add(itemIdStr);
            hangingBlockTagValues.add(ceilingIdStr);
            hangingBlockTagValues.add(wallIdStr);
            hangingItemTagValues.add(itemIdStr);
        }

        putJson(map,
                Identifier.withDefaultNamespace("tags/block/mineable/axe.json"),
                buildTag(axeMineableValues));
        putJson(map,
                Identifier.withDefaultNamespace("tags/block/ceiling_hanging_signs.json"),
                buildTag(ceilingHangingTagValues));
        putJson(map,
                Identifier.withDefaultNamespace("tags/block/wall_hanging_signs.json"),
                buildTag(wallHangingTagValues));
        putJson(map,
                Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "tags/block/no_soliciting_signs.json"),
                buildTag(signBlockTagValues));
        putJson(map,
                Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "tags/item/no_soliciting_signs.json"),
                buildTag(signItemTagValues));
        putJson(map,
                Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "tags/block/no_soliciting_hanging_signs.json"),
                buildTag(hangingBlockTagValues));
        putJson(map,
                Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, "tags/item/no_soliciting_hanging_signs.json"),
                buildTag(hangingItemTagValues));

        return map;
    }

    private static JsonObject buildCeilingHangingBlockstate(Identifier sourceCeilingSignId) {
        JsonObject variants = new JsonObject();
        String baseModel = sourceCeilingSignId.getNamespace() + ":block/" + sourceCeilingSignId.getPath();
        for (boolean attached : new boolean[]{false, true}) {
            String modelPrefix = attached ? baseModel + "_attached_rot_" : baseModel + "_rot_";
            for (int rotation = 0; rotation < 16; rotation++) {
                int subRot = rotation % 4;
                int yRot = (rotation / 4) * 90;
                JsonObject entry = new JsonObject();
                entry.addProperty("model", modelPrefix + subRot);
                if (yRot != 0) {
                    entry.addProperty("y", yRot);
                }
                variants.add("attached=" + attached + ",rotation=" + rotation, entry);
            }
        }
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    private static JsonObject buildStandingBlockstate(Identifier sourceStandingSignId) {
        JsonObject variants = new JsonObject();
        String baseModel = sourceStandingSignId.getNamespace() + ":block/" + sourceStandingSignId.getPath();
        for (int rotation = 0; rotation < 16; rotation++) {
            int subRot = rotation % 4;
            int yRot = (rotation / 4) * 90;
            JsonObject entry = new JsonObject();
            entry.addProperty("model", baseModel + "_rot_" + subRot);
            if (yRot != 0) {
                entry.addProperty("y", yRot);
            }
            variants.add("rotation=" + rotation, entry);
        }
        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    private static JsonObject buildWallBlockstate(Identifier sourceWallSignId) {
        JsonObject variants = new JsonObject();
        String wallModel = sourceWallSignId.getNamespace() + ":block/" + sourceWallSignId.getPath();

        JsonObject east = new JsonObject();
        east.addProperty("model", wallModel);
        east.addProperty("y", 270);
        variants.add("facing=east", east);

        JsonObject north = new JsonObject();
        north.addProperty("model", wallModel);
        north.addProperty("y", 180);
        variants.add("facing=north", north);

        JsonObject south = new JsonObject();
        south.addProperty("model", wallModel);
        variants.add("facing=south", south);

        JsonObject west = new JsonObject();
        west.addProperty("model", wallModel);
        west.addProperty("y", 90);
        variants.add("facing=west", west);

        JsonObject root = new JsonObject();
        root.add("variants", variants);
        return root;
    }

    private static JsonObject buildItemDefinition(String itemPath) {
        JsonObject model = new JsonObject();
        model.addProperty("type", "minecraft:model");
        model.addProperty("model", NoMoWandererConstants.MODID + ":item/" + itemPath);
        JsonObject root = new JsonObject();
        root.add("model", model);
        return root;
    }

    private static JsonObject buildItemModel(Identifier sourceItemId, Identifier overlayTexture) {
        JsonObject textures = new JsonObject();
        textures.addProperty("layer0", sourceItemId.getNamespace() + ":item/" + sourceItemId.getPath());
        textures.addProperty("layer1", overlayTexture.toString());

        JsonObject root = new JsonObject();
        root.addProperty("parent", "minecraft:item/generated");
        root.add("textures", textures);
        return root;
    }

    private static JsonObject buildLootTable(Identifier dropItemId) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", dropItemId.toString());

        JsonArray entries = new JsonArray();
        entries.add(entry);

        JsonObject condition = new JsonObject();
        condition.addProperty("condition", "minecraft:survives_explosion");

        JsonArray conditions = new JsonArray();
        conditions.add(condition);

        JsonObject pool = new JsonObject();
        pool.addProperty("name", "pool1");
        pool.addProperty("rolls", 1);
        pool.add("entries", entries);
        pool.add("conditions", conditions);

        JsonArray pools = new JsonArray();
        pools.add(pool);

        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:block");
        root.add("pools", pools);
        return root;
    }

    private static JsonObject buildUpgradeRecipe(Identifier sourceSignItemId, Identifier resultItemId, String group) {
        JsonArray ingredients = new JsonArray();
        ingredients.add(sourceSignItemId.toString());
        ingredients.add("#c:dyes/green");
        ingredients.add("#c:dyes/red");

        JsonObject result = new JsonObject();
        result.addProperty("id", resultItemId.toString());
        result.addProperty("count", 1);

        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:crafting_shapeless");
        root.addProperty("category", "misc");
        root.addProperty("group", group);
        root.add("ingredients", ingredients);
        root.add("result", result);
        return root;
    }

    private static JsonObject buildTag(JsonArray values) {
        JsonObject root = new JsonObject();
        root.addProperty("replace", false);
        root.add("values", values);
        return root;
    }

    private static void putJson(Map<Identifier, byte[]> map, Identifier id, JsonObject json) {
        map.put(id, GSON.toJson(json).getBytes(StandardCharsets.UTF_8));
    }
}
