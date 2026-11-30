package nomowanderer;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;
import nomowanderer.blocks.NoSolicitingSignStand;
import nomowanderer.blocks.NoSolicitingSignWall;
import nomowanderer.blocks.TraderRugBlock;
import nomowanderer.items.AntiSolicitorTalismanItem;
import nomowanderer.items.NoSolicitingSignItem;
import nomowanderer.items.TraderRugItem;
import nomowanderer.registry.RegistryObject;
import nomowanderer.registry.RegistryProvider;
import nomowanderer.registry.Services;
import nomowanderer.signs.NoSolicitingSignRegistry;
import nomowanderer.tileentity.NoSolicitingSignBlockEntity;
import nomowanderer.tileentity.TraderRugBlockEntity;

public class CommonRegistry {

    public static final RegistryProvider<Block> BLOCKS =
            RegistryProvider.get(Registries.BLOCK, NoMoWandererConstants.MODID);
    public static final RegistryProvider<Item> ITEMS =
            RegistryProvider.get(Registries.ITEM, NoMoWandererConstants.MODID);
    public static final RegistryProvider<BlockEntityType<?>> BLOCK_ENTITIES =
            RegistryProvider.get(Registries.BLOCK_ENTITY_TYPE, NoMoWandererConstants.MODID);

    //===============
    // Blocks
    //===============
    public static final RegistryObject<Block> NO_SOLICITING_SIGN_STAND = BLOCKS.register(NoSolicitingSignStand.ID, NoSolicitingSignStand::new);
    public static final RegistryObject<Block> NO_SOLICITING_SIGN_WALL = BLOCKS.register(NoSolicitingSignWall.ID,
            () -> new NoSolicitingSignWall(
                    WoodType.OAK,
                    BlockBehaviour.Properties.ofLegacyCopy(Blocks.OAK_SIGN)
                            .setId(NoSolicitingSignWall.KEY)
                            .overrideLootTable(NO_SOLICITING_SIGN_STAND.get().getLootTable())
                            .overrideDescription(NO_SOLICITING_SIGN_STAND.get().getDescriptionId())
            ));
    public static final RegistryObject<Block> TRADER_RUG_BLOCK = BLOCKS.register(TraderRugBlock.ID, TraderRugBlock::new);

    //===============
    // Tile Entities
    //===============
    public static final RegistryObject<BlockEntityType<NoSolicitingSignBlockEntity>> NO_SOLICITING_SIGN_BE;
    public static final RegistryObject<BlockEntityType<TraderRugBlockEntity>> TRADER_RUG_BE;

    //===============
    // Items
    //===============
    public static final RegistryObject<Item> NO_SOLICITING_SIGN_ITEM = ITEMS.register(NoSolicitingSignItem.ID, NoSolicitingSignItem::new);
    public static final RegistryObject<Item> NO_SOLICITING_TALISMAN = ITEMS.register(AntiSolicitorTalismanItem.ID, AntiSolicitorTalismanItem::new);
    public static final RegistryObject<Item> TRADER_RUG_ITEM = ITEMS.register(TraderRugBlock.ID, TraderRugItem::new);

    static {
        NO_SOLICITING_SIGN_BE = BLOCK_ENTITIES.register(NoSolicitingSignBlockEntity.ID,
                () -> Services.REGISTRY_UTIL.registerBlockEntityType(NoSolicitingSignBlockEntity::new,
                        NO_SOLICITING_SIGN_STAND.get(), NO_SOLICITING_SIGN_WALL.get()));
        TRADER_RUG_BE = BLOCK_ENTITIES.register(TraderRugBlockEntity.ID,
                () -> Services.REGISTRY_UTIL.registerBlockEntityType(TraderRugBlockEntity::new,
                        TRADER_RUG_BLOCK.get()));

        Identifier oakSourceId = Identifier.withDefaultNamespace("oak_sign");
        NoSolicitingSignRegistry.registerVariant(
                WoodType.OAK,
                NoSolicitingSignRegistry.idsFor(WoodType.OAK, oakSourceId),
                oakSourceId,
                (StandingSignBlock) Blocks.OAK_SIGN,
                () -> (NoSolicitingSignStand) NO_SOLICITING_SIGN_STAND.get(),
                () -> (NoSolicitingSignWall) NO_SOLICITING_SIGN_WALL.get(),
                () -> (NoSolicitingSignItem) NO_SOLICITING_SIGN_ITEM.get()
        );
    }

    public static void init() {}

}
