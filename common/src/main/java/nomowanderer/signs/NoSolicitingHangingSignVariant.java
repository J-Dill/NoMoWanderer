package nomowanderer.signs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import nomowanderer.NoMoWandererConstants;
import nomowanderer.blocks.NoSolicitingCeilingHangingSign;
import nomowanderer.blocks.NoSolicitingWallHangingSign;
import nomowanderer.items.NoSolicitingHangingSignItem;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public record NoSolicitingHangingSignVariant(
        WoodType woodType,
        String woodPath,
        Identifier sourceCeilingSignId,
        CeilingHangingSignBlock sourceCeilingSign,
        Identifier ceilingId,
        Identifier wallId,
        Identifier itemId,
        Supplier<NoSolicitingCeilingHangingSign> ceilingBlock,
        Supplier<NoSolicitingWallHangingSign> wallBlock,
        Supplier<NoSolicitingHangingSignItem> item
) {

    /**
     * Resolves the source {@link WallHangingSignBlock}'s {@link Identifier} after block registration has completed.
     * Falls back to replacing {@code _hanging_sign} with {@code _wall_hanging_sign} on {@link #sourceCeilingSignId}.
     */
    public Identifier resolveSourceWallHangingSignId() {
        for (Map.Entry<ResourceKey<Block>, Block> entry : BuiltInRegistries.BLOCK.entrySet()) {
            Identifier id = entry.getKey().identifier();
            if (NoMoWandererConstants.MODID.equals(id.getNamespace())) {
                continue;
            }
            if (entry.getValue() instanceof WallHangingSignBlock wallSign && wallSign.type().equals(this.woodType)) {
                return id;
            }
        }
        String path = this.sourceCeilingSignId.getPath();
        String wallPath = path.endsWith("_hanging_sign")
                ? path.substring(0, path.length() - "_hanging_sign".length()) + "_wall_hanging_sign"
                : path + "_wall";
        return Identifier.fromNamespaceAndPath(this.sourceCeilingSignId.getNamespace(), wallPath);
    }

    /**
     * Resolves the source hanging sign's {@link Item} {@link Identifier} after item registration has completed.
     */
    public Optional<Identifier> resolveSourceSignItemId() {
        Item sourceItem = this.sourceCeilingSign.asItem();
        if (sourceItem == Items.AIR) {
            return Optional.empty();
        }
        return Optional.of(BuiltInRegistries.ITEM.getKey(sourceItem));
    }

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
        return displayWoodName() + " No Soliciting Hanging Sign";
    }
}
