package nomowanderer.signs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import nomowanderer.NoMoWandererConstants;
import nomowanderer.blocks.NoSolicitingSignStand;
import nomowanderer.blocks.NoSolicitingSignWall;
import nomowanderer.items.NoSolicitingSignItem;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public record NoSolicitingSignVariant(
        WoodType woodType,
        String woodPath,
        Identifier sourceStandingSignId,
        StandingSignBlock sourceStandingSign,
        Identifier standingId,
        Identifier wallId,
        Identifier itemId,
        Supplier<NoSolicitingSignStand> standingBlock,
        Supplier<NoSolicitingSignWall> wallBlock,
        Supplier<NoSolicitingSignItem> item
) {

    /**
     * Resolves the source {@link WallSignBlock}'s {@link Identifier} after block registration has completed.
     * Falls back to replacing {@code _sign} with {@code _wall_sign} on {@link #sourceStandingSignId} if no
     * matching {@link WallSignBlock} is found.
     */
    public Identifier resolveSourceWallSignId() {
        for (Map.Entry<net.minecraft.resources.ResourceKey<Block>, Block> entry : BuiltInRegistries.BLOCK.entrySet()) {
            Identifier id = entry.getKey().identifier();
            if (NoMoWandererConstants.MODID.equals(id.getNamespace())) {
                continue;
            }
            if (entry.getValue() instanceof WallSignBlock wallSign && wallSign.type().equals(this.woodType)) {
                return id;
            }
        }
        String path = this.sourceStandingSignId.getPath();
        String wallPath = path.endsWith("_sign")
                ? path.substring(0, path.length() - "_sign".length()) + "_wall_sign"
                : path + "_wall";
        return Identifier.fromNamespaceAndPath(this.sourceStandingSignId.getNamespace(), wallPath);
    }

    /**
     * Resolves the source sign's {@link Item} {@link Identifier} after item registration has completed.
     */
    public Optional<Identifier> resolveSourceSignItemId() {
        Item sourceItem = this.sourceStandingSign.asItem();
        if (sourceItem == Items.AIR) {
            return Optional.empty();
        }
        return Optional.of(BuiltInRegistries.ITEM.getKey(sourceItem));
    }

    /**
     * Converts the wood path (e.g. {@code dark_oak}, {@code poplar}) into Title Case (e.g. {@code Dark Oak}, {@code Poplar}).
     */
    public String displayWoodName() {
        String[] parts = this.woodPath.split("[_/-]+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return sb.isEmpty() ? this.woodPath : sb.toString();
    }

    public String displayName() {
        return displayWoodName() + " No Soliciting Sign";
    }
}
