package nomowanderer;


import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import nomowanderer.blocks.NoSolicitingCeilingHangingSign;
import nomowanderer.blocks.NoSolicitingSignStand;
import nomowanderer.blocks.NoSolicitingSignWall;
import nomowanderer.blocks.NoSolicitingWallHangingSign;
import nomowanderer.client.ClientSetup;
import nomowanderer.commands.NoMoWandererBaseCommand;
import nomowanderer.compat.ExternalMods;
import nomowanderer.config.ConfigManagerHolder;
import nomowanderer.config.NeoForgeConfigManager;
import nomowanderer.items.AntiSolicitorTalismanItem;
import nomowanderer.items.NoSolicitingHangingSignItem;
import nomowanderer.items.NoSolicitingSignItem;
import nomowanderer.pack.DynamicSignPackRepositorySource;
import nomowanderer.signs.NoSolicitingHangingSignVariant;
import nomowanderer.signs.NoSolicitingSignRegistry;
import nomowanderer.signs.NoSolicitingSignVariant;
import nomowanderer.world.EntitySpawnHandler;
import nomowanderer.world.SpawnHandlerResult;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Mod(NoMoWandererConstants.MODID)
public class NoMoWandererNeoForgeMod {

    public static final boolean CURIOS = ExternalMods.CURIOS.isLoaded();

    public NoMoWandererNeoForgeMod(IEventBus modEventBus) {
        ConfigManagerHolder.setInstance(new NeoForgeConfigManager());
        NoMoWandererCommonMod.init();
        NoMoWandererCommonMod.initConfig();

        if (CURIOS) {
            NeoForgeGameTestRegistry.init();
        }

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            ClientSetup.init(modEventBus);
        }

        modEventBus.addListener(EventPriority.LOWEST, this::registerDynamicSigns);
        modEventBus.addListener(this::addSignBlocksToBlockEntity);
        modEventBus.addListener(this::addDynamicPack);
        modEventBus.addListener(this::registerTabs);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::handleSpawns);
    }

    private void registerDynamicSigns(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            List<Map.Entry<ResourceKey<Block>, Block>> snapshot = List.copyOf(BuiltInRegistries.BLOCK.entrySet());
            for (Map.Entry<ResourceKey<Block>, Block> entry : snapshot) {
                Identifier sourceId = entry.getKey().identifier();
                Block block = entry.getValue();
                if (NoSolicitingSignRegistry.isEligibleSourceSign(sourceId, block)) {
                    StandingSignBlock sourceSign = (StandingSignBlock) block;
                    WoodType woodType = sourceSign.type();
                    NoSolicitingSignRegistry.SignIds ids = NoSolicitingSignRegistry.idsFor(woodType, sourceId);

                    NoSolicitingSignStand stand = NoSolicitingSignRegistry.createStandingBlock(woodType, ids.standingId(), sourceSign);
                    NoSolicitingSignWall wall = NoSolicitingSignRegistry.createWallBlock(woodType, ids.wallId(), stand, sourceSign);

                    event.register(Registries.BLOCK, ids.standingId(), () -> stand);
                    event.register(Registries.BLOCK, ids.wallId(), () -> wall);

                    NoSolicitingSignRegistry.registerVariant(
                            woodType,
                            ids,
                            sourceId,
                            sourceSign,
                            () -> stand,
                            () -> wall,
                            () -> (NoSolicitingSignItem) BuiltInRegistries.ITEM.getValue(ids.itemId())
                    );
                } else if (NoSolicitingSignRegistry.isEligibleSourceHangingSign(sourceId, block)) {
                    CeilingHangingSignBlock sourceHanging = (CeilingHangingSignBlock) block;
                    WoodType woodType = sourceHanging.type();
                    NoSolicitingSignRegistry.SignIds ids = NoSolicitingSignRegistry.hangingIdsFor(woodType, sourceId);

                    NoSolicitingCeilingHangingSign ceiling = NoSolicitingSignRegistry.createCeilingHangingBlock(woodType, ids.standingId(), sourceHanging);
                    NoSolicitingWallHangingSign wall = NoSolicitingSignRegistry.createWallHangingBlock(woodType, ids.wallId(), ceiling, sourceHanging);

                    event.register(Registries.BLOCK, ids.standingId(), () -> ceiling);
                    event.register(Registries.BLOCK, ids.wallId(), () -> wall);

                    NoSolicitingSignRegistry.registerHangingVariant(
                            woodType,
                            ids,
                            sourceId,
                            sourceHanging,
                            () -> ceiling,
                            () -> wall,
                            () -> (NoSolicitingHangingSignItem) BuiltInRegistries.ITEM.getValue(ids.itemId())
                    );
                }
            }
        } else if (event.getRegistryKey().equals(Registries.ITEM)) {
            for (NoSolicitingSignVariant variant : NoSolicitingSignRegistry.getAll()) {
                if (variant.woodType() == WoodType.OAK) {
                    continue;
                }
                event.register(Registries.ITEM, variant.itemId(), () ->
                        NoSolicitingSignRegistry.createSignItem(
                                variant.itemId(),
                                variant.standingBlock().get(),
                                variant.wallBlock().get()
                        ));
            }
            for (NoSolicitingHangingSignVariant variant : NoSolicitingSignRegistry.getAllHanging()) {
                event.register(Registries.ITEM, variant.itemId(), () ->
                        NoSolicitingSignRegistry.createHangingSignItem(
                                variant.itemId(),
                                variant.ceilingBlock().get(),
                                variant.wallBlock().get()
                        ));
            }
        }
    }

    private void addSignBlocksToBlockEntity(BlockEntityTypeAddBlocksEvent event) {
        List<Block> extraSignBlocks = new ArrayList<>();
        for (NoSolicitingSignVariant variant : NoSolicitingSignRegistry.getAll()) {
            if (variant.woodType() == WoodType.OAK) {
                continue;
            }
            extraSignBlocks.add(variant.standingBlock().get());
            extraSignBlocks.add(variant.wallBlock().get());
        }
        for (NoSolicitingHangingSignVariant variant : NoSolicitingSignRegistry.getAllHanging()) {
            extraSignBlocks.add(variant.ceilingBlock().get());
            extraSignBlocks.add(variant.wallBlock().get());
        }
        if (!extraSignBlocks.isEmpty()) {
            event.modify(CommonRegistry.NO_SOLICITING_SIGN_BE.get(), extraSignBlocks.toArray(Block[]::new));
        }
    }

    private void addDynamicPack(AddPackFindersEvent event) {
        event.addRepositorySource(new DynamicSignPackRepositorySource(event.getPackType()));
    }

    public void handleSpawns(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        SpawnHandlerResult result = EntitySpawnHandler.maybeChangeEntitySpawn(
                event.getEntity(),
                serverLevel,
                Optional.of(this::hasAntiSolicitorTalisman));

        if (result == SpawnHandlerResult.CANCELLED) {
            event.setCanceled(true);
        }
    }

    private boolean hasAntiSolicitorTalisman(Player player) {
        if (!CURIOS) {
            return false;
        }

//        return false;
        return CuriosApi.getCuriosInventory(player)
                .map(inventory -> inventory.findFirstCurio(AntiSolicitorTalismanItem::isEnabled).isPresent())
                .orElse(false);
    }

    public void registerTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (Item signItem : NoSolicitingSignRegistry.getCreativeTabItems()) {
                event.accept(signItem);
            }
            event.accept(CommonRegistry.TRADER_RUG_ITEM.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(CommonRegistry.NO_SOLICITING_TALISMAN.get().getDefaultInstance());
        }
    }

    public void registerCommands(RegisterCommandsEvent event) {
        NoMoWandererBaseCommand.create(event.getDispatcher());
    }

}