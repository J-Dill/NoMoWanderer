package nomowanderer;


import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import nomowanderer.blocks.NoSolicitingCeilingHangingSign;
import nomowanderer.blocks.NoSolicitingSignStand;
import nomowanderer.blocks.NoSolicitingSignWall;
import nomowanderer.blocks.NoSolicitingWallHangingSign;
import nomowanderer.commands.NoMoWandererBaseCommand;
import nomowanderer.items.NoSolicitingHangingSignItem;
import nomowanderer.items.NoSolicitingSignItem;
import nomowanderer.signs.NoSolicitingSignRegistry;
import nomowanderer.world.EntitySpawnHandler;
import nomowanderer.world.SpawnHandlerResult;

import java.util.Optional;

public class NoMoWandererFabricMod implements ModInitializer {

    @Override
    public void onInitialize() {
        NoMoWandererCommonMod.init();
        registerDynamicSigns();
        registerCommands();
        registerEntitySpawnWatching();
        registerCreativeTabs();
    }

    private static void registerDynamicSigns() {
        RegistryEntryAddedCallback.allEntries(BuiltInRegistries.BLOCK, holder -> {
            Identifier sourceId = holder.key().identifier();
            Block block = holder.value();
            if (NoSolicitingSignRegistry.isEligibleSourceSign(sourceId, block)) {
                StandingSignBlock sourceSign = (StandingSignBlock) block;
                WoodType woodType = sourceSign.type();
                NoSolicitingSignRegistry.SignIds ids = NoSolicitingSignRegistry.idsFor(woodType, sourceId);

                NoSolicitingSignStand stand = Registry.register(
                        BuiltInRegistries.BLOCK,
                        ids.standingId(),
                        NoSolicitingSignRegistry.createStandingBlock(woodType, ids.standingId(), sourceSign)
                );
                NoSolicitingSignWall wall = Registry.register(
                        BuiltInRegistries.BLOCK,
                        ids.wallId(),
                        NoSolicitingSignRegistry.createWallBlock(woodType, ids.wallId(), stand, sourceSign)
                );
                NoSolicitingSignItem item = Registry.register(
                        BuiltInRegistries.ITEM,
                        ids.itemId(),
                        NoSolicitingSignRegistry.createSignItem(ids.itemId(), stand, wall)
                );

                CommonRegistry.NO_SOLICITING_SIGN_BE.get().addValidBlock(stand);
                CommonRegistry.NO_SOLICITING_SIGN_BE.get().addValidBlock(wall);

                NoSolicitingSignRegistry.registerVariant(
                        woodType,
                        ids,
                        sourceId,
                        sourceSign,
                        () -> stand,
                        () -> wall,
                        () -> item
                );
            } else if (NoSolicitingSignRegistry.isEligibleSourceHangingSign(sourceId, block)) {
                CeilingHangingSignBlock sourceHanging = (CeilingHangingSignBlock) block;
                WoodType woodType = sourceHanging.type();
                NoSolicitingSignRegistry.SignIds ids = NoSolicitingSignRegistry.hangingIdsFor(woodType, sourceId);

                NoSolicitingCeilingHangingSign ceiling = Registry.register(
                        BuiltInRegistries.BLOCK,
                        ids.standingId(),
                        NoSolicitingSignRegistry.createCeilingHangingBlock(woodType, ids.standingId(), sourceHanging)
                );
                NoSolicitingWallHangingSign wall = Registry.register(
                        BuiltInRegistries.BLOCK,
                        ids.wallId(),
                        NoSolicitingSignRegistry.createWallHangingBlock(woodType, ids.wallId(), ceiling, sourceHanging)
                );
                NoSolicitingHangingSignItem item = Registry.register(
                        BuiltInRegistries.ITEM,
                        ids.itemId(),
                        NoSolicitingSignRegistry.createHangingSignItem(ids.itemId(), ceiling, wall)
                );

                CommonRegistry.NO_SOLICITING_SIGN_BE.get().addValidBlock(ceiling);
                CommonRegistry.NO_SOLICITING_SIGN_BE.get().addValidBlock(wall);

                NoSolicitingSignRegistry.registerHangingVariant(
                        woodType,
                        ids,
                        sourceId,
                        sourceHanging,
                        () -> ceiling,
                        () -> wall,
                        () -> item
                );
            }
        });
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dis, reg, env) -> {
            dis.register(NoMoWandererBaseCommand.create(dis));
        });
    }

    private static void registerEntitySpawnWatching() {
        ServerEntityEvents.ENTITY_LOAD.register(((entity, level) -> {
            SpawnHandlerResult result = EntitySpawnHandler.maybeChangeEntitySpawn(entity, level, Optional.empty());
            if (SpawnHandlerResult.CANCELLED.equals(result)) {
                if (!entity.isRemoved()) {
                    entity.remove(Entity.RemovalReason.DISCARDED);
                }
            }
        }));
    }

    private static void registerCreativeTabs() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            for (Item signItem : NoSolicitingSignRegistry.getCreativeTabItems()) {
                entries.accept(signItem);
            }
            entries.accept(CommonRegistry.TRADER_RUG_ITEM.get());
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(CommonRegistry.NO_SOLICITING_TALISMAN.get().getDefaultInstance());
        });
    }
}