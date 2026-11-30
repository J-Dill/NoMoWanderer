package nomowanderer.signs;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;
import nomowanderer.NoMoWandererConstants;
import nomowanderer.blocks.NoSolicitingSignStand;
import nomowanderer.blocks.NoSolicitingSignWall;
import nomowanderer.items.NoSolicitingSignItem;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

public final class NoSolicitingSignRegistry {

    private static final Map<WoodType, NoSolicitingSignVariant> VARIANTS = new LinkedHashMap<>();
    private static final Set<String> USED_STANDING_PATHS = new HashSet<>();

    private NoSolicitingSignRegistry() {}

    public record SignIds(String woodPath, Identifier standingId, Identifier wallId, Identifier itemId) {}

    public static synchronized boolean isRegistered(WoodType woodType) {
        return VARIANTS.containsKey(woodType);
    }

    public static synchronized boolean isEligibleSourceSign(Identifier blockId, Block block) {
        if (!(block instanceof StandingSignBlock standingSign)) {
            return false;
        }
        if (NoMoWandererConstants.MODID.equals(blockId.getNamespace())) {
            return false;
        }
        return !VARIANTS.containsKey(standingSign.type());
    }

    public static synchronized SignIds idsFor(WoodType woodType, Identifier sourceBlockId) {
        if (woodType == WoodType.OAK) {
            Identifier standId = Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, NoSolicitingSignStand.ID);
            Identifier wallId = Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, NoSolicitingSignWall.ID);
            Identifier itemId = Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, NoSolicitingSignItem.ID);
            return new SignIds("oak", standId, wallId, itemId);
        }

        String rawName = woodType.name();
        String woodNamespace;
        String woodPath;
        int colon = rawName.indexOf(':');
        if (colon >= 0) {
            woodNamespace = rawName.substring(0, colon);
            woodPath = rawName.substring(colon + 1);
        } else {
            woodNamespace = sourceBlockId.getNamespace();
            woodPath = rawName;
        }

        String cleanNs = sanitizePathSegment(woodNamespace);
        String cleanWood = sanitizePathSegment(woodPath);
        String basePrefix = "minecraft".equals(cleanNs) ? cleanWood : cleanNs + "_" + cleanWood;

        String standingPath = basePrefix + "_no_soliciting_sign";
        String wallPath = basePrefix + "_no_soliciting_wall_sign";
        if (USED_STANDING_PATHS.contains(standingPath)) {
            int suffix = 2;
            while (USED_STANDING_PATHS.contains(basePrefix + "_" + suffix + "_no_soliciting_sign")) {
                suffix++;
            }
            standingPath = basePrefix + "_" + suffix + "_no_soliciting_sign";
            wallPath = basePrefix + "_" + suffix + "_no_soliciting_wall_sign";
        }

        Identifier standId = Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, standingPath);
        Identifier wallId = Identifier.fromNamespaceAndPath(NoMoWandererConstants.MODID, wallPath);
        return new SignIds(cleanWood, standId, wallId, standId);
    }

    public static synchronized void registerVariant(
            WoodType woodType,
            SignIds ids,
            Identifier sourceStandingSignId,
            StandingSignBlock sourceStandingSign,
            Supplier<NoSolicitingSignStand> standingBlock,
            Supplier<NoSolicitingSignWall> wallBlock,
            Supplier<NoSolicitingSignItem> item
    ) {
        NoSolicitingSignVariant existing = VARIANTS.get(woodType);
        if (existing != null) {
            return;
        }
        USED_STANDING_PATHS.add(ids.standingId().getPath());
        NoSolicitingSignVariant variant = new NoSolicitingSignVariant(
                woodType,
                ids.woodPath(),
                sourceStandingSignId,
                sourceStandingSign,
                ids.standingId(),
                ids.wallId(),
                ids.itemId(),
                standingBlock,
                wallBlock,
                item
        );
        VARIANTS.put(woodType, variant);
    }

    public static NoSolicitingSignStand createStandingBlock(
            WoodType woodType,
            Identifier standingId,
            StandingSignBlock sourceStandingSign
    ) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, standingId);
        BlockBehaviour.Properties props = BlockBehaviour.Properties.ofLegacyCopy(sourceStandingSign)
                .setId(key);
        return new NoSolicitingSignStand(woodType, props);
    }

    public static NoSolicitingSignWall createWallBlock(
            WoodType woodType,
            Identifier wallId,
            NoSolicitingSignStand standingBlock,
            StandingSignBlock sourceStandingSign
    ) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, wallId);
        BlockBehaviour.Properties props = BlockBehaviour.Properties.ofLegacyCopy(sourceStandingSign)
                .setId(key)
                .overrideLootTable(standingBlock.getLootTable())
                .overrideDescription(standingBlock.getDescriptionId());
        return new NoSolicitingSignWall(woodType, props);
    }

    public static NoSolicitingSignItem createSignItem(
            Identifier itemId,
            NoSolicitingSignStand standingBlock,
            NoSolicitingSignWall wallBlock
    ) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, itemId);
        return new NoSolicitingSignItem(standingBlock, wallBlock, key);
    }

    public static synchronized Collection<NoSolicitingSignVariant> getAll() {
        return Collections.unmodifiableList(VARIANTS.values().stream().toList());
    }

    public static synchronized Optional<NoSolicitingSignVariant> get(WoodType woodType) {
        return Optional.ofNullable(VARIANTS.get(woodType));
    }

    private static String sanitizePathSegment(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        return sb.isEmpty() ? "wood" : sb.toString();
    }
}
