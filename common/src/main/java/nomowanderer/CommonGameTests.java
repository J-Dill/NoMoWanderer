package nomowanderer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.WoodType;
import nomowanderer.items.AntiSolicitorTalismanItem;
import nomowanderer.signs.NoSolicitingHangingSignVariant;
import nomowanderer.signs.NoSolicitingSignRegistry;
import nomowanderer.signs.NoSolicitingSignVariant;
import nomowanderer.tileentity.NoSolicitingSignBlockEntity;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class CommonGameTests {

    public static final BlockPos RUG_POS = new BlockPos(0, 2, 47);
    public static final BlockPos SIGN_RELATIVE_IN = new BlockPos(1, 2, 46);
    public static final BlockPos SIGN_RELATIVE_OUT = new BlockPos(46, 2, 1);
    public static final BlockPos TALISMAN_PLAYER_SPAWN = new BlockPos(1, 2, 46);

    public static void spawnTraderInRange(GameTestHelper helper) {
        trySpawnTrader(helper, SIGN_RELATIVE_IN);
        helper.succeedWhenEntityNotPresent(EntityTypes.WANDERING_TRADER, SIGN_RELATIVE_IN);
    }

    public static void spawnTraderOutOfRange(GameTestHelper helper) {
        trySpawnTrader(helper, SIGN_RELATIVE_OUT);
        helper.succeedWhenEntityPresent(EntityTypes.WANDERING_TRADER, SIGN_RELATIVE_OUT);
    }

    public static void multiWoodSignsRegistered(GameTestHelper helper) {
        var beType = CommonRegistry.NO_SOLICITING_SIGN_BE.get();
        var recipes = helper.getLevel().recipeAccess();
        long woodCount = WoodType.values().count();
        helper.assertTrue(
                NoSolicitingSignRegistry.getAll().size() >= woodCount,
                "Expected at least " + woodCount + " sign variants, got " + NoSolicitingSignRegistry.getAll().size()
        );

        WoodType.values().forEach(woodType -> {
            NoSolicitingSignVariant variant = NoSolicitingSignRegistry.get(woodType)
                    .orElseThrow(() -> new GameTestAssertException(net.minecraft.network.chat.Component.literal(
                            "Missing NoSolicitingSignVariant for woodType: " + woodType.name()), 0));

            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(variant.standingId()),
                    "Standing sign block not registered: " + variant.standingId());
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(variant.wallId()),
                    "Wall sign block not registered: " + variant.wallId());
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(variant.itemId()),
                    "Sign item not registered: " + variant.itemId());
            helper.assertTrue(beType.isValid(variant.standingBlock().get().defaultBlockState()),
                    "Standing sign block not valid for NO_SOLICITING_SIGN_BE: " + variant.standingId());
            helper.assertTrue(beType.isValid(variant.wallBlock().get().defaultBlockState()),
                    "Wall sign block not valid for NO_SOLICITING_SIGN_BE: " + variant.wallId());

            if (variant.resolveSourceSignItemId().isPresent()) {
                var recipeKey = ResourceKey.create(Registries.RECIPE, variant.itemId());
                helper.assertTrue(recipes.byKey(recipeKey).isPresent(),
                        "Dynamic recipe missing: " + variant.itemId());
            }

            ServerLevel level = helper.getLevel();
            BlockPos testPos = helper.absolutePos(SIGN_RELATIVE_IN);
            List<ItemStack> standDrops = Block.getDrops(variant.standingBlock().get().defaultBlockState(), level, testPos, null);
            helper.assertTrue(standDrops.size() == 1 && standDrops.getFirst().is(variant.item().get()),
                    "Standing sign loot table did not drop expected item for: " + variant.standingId());

            List<ItemStack> wallDrops = Block.getDrops(variant.wallBlock().get().defaultBlockState(), level, testPos, null);
            helper.assertTrue(wallDrops.size() == 1 && wallDrops.getFirst().is(variant.item().get()),
                    "Wall sign loot table did not drop expected item for: " + variant.wallId());

            // Verify hanging sign variant for every WoodType
            NoSolicitingHangingSignVariant hanging = NoSolicitingSignRegistry.getHanging(woodType)
                    .orElseThrow(() -> new GameTestAssertException(net.minecraft.network.chat.Component.literal(
                            "Missing NoSolicitingHangingSignVariant for woodType: " + woodType.name()), 0));

            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(hanging.ceilingId()),
                    "Ceiling hanging sign block not registered: " + hanging.ceilingId());
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(hanging.wallId()),
                    "Wall hanging sign block not registered: " + hanging.wallId());
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(hanging.itemId()),
                    "Hanging sign item not registered: " + hanging.itemId());
            helper.assertTrue(beType.isValid(hanging.ceilingBlock().get().defaultBlockState()),
                    "Ceiling hanging sign not valid for NO_SOLICITING_SIGN_BE: " + hanging.ceilingId());
            helper.assertTrue(beType.isValid(hanging.wallBlock().get().defaultBlockState()),
                    "Wall hanging sign not valid for NO_SOLICITING_SIGN_BE: " + hanging.wallId());
            helper.assertTrue(hanging.ceilingBlock().get().defaultBlockState().is(BlockTags.CEILING_HANGING_SIGNS),
                    "Ceiling hanging sign missing CEILING_HANGING_SIGNS tag: " + hanging.ceilingId());
            helper.assertTrue(hanging.wallBlock().get().defaultBlockState().is(BlockTags.WALL_HANGING_SIGNS),
                    "Wall hanging sign missing WALL_HANGING_SIGNS tag: " + hanging.wallId());

            if (hanging.resolveSourceSignItemId().isPresent()) {
                var hangingRecipeKey = ResourceKey.create(Registries.RECIPE, hanging.itemId());
                helper.assertTrue(recipes.byKey(hangingRecipeKey).isPresent(),
                        "Dynamic hanging sign recipe missing: " + hanging.itemId());
            }

            List<ItemStack> ceilingDrops = Block.getDrops(hanging.ceilingBlock().get().defaultBlockState(), level, testPos, null);
            helper.assertTrue(ceilingDrops.size() == 1 && ceilingDrops.getFirst().is(hanging.item().get()),
                    "Ceiling hanging sign loot table did not drop expected item for: " + hanging.ceilingId());

            List<ItemStack> wallHangingDrops = Block.getDrops(hanging.wallBlock().get().defaultBlockState(), level, testPos, null);
            helper.assertTrue(wallHangingDrops.size() == 1 && wallHangingDrops.getFirst().is(hanging.item().get()),
                    "Wall hanging sign loot table did not drop expected item for: " + hanging.wallId());
        });
        helper.succeed();
    }

    public static void nonOakSignBlocksTrader(GameTestHelper helper) {
        NoSolicitingSignVariant spruce = NoSolicitingSignRegistry.get(WoodType.SPRUCE).orElseThrow();
        NoSolicitingSignVariant bamboo = NoSolicitingSignRegistry.get(WoodType.BAMBOO).orElseThrow();
        NoSolicitingHangingSignVariant cherryHanging = NoSolicitingSignRegistry.getHanging(WoodType.CHERRY).orElseThrow();
        NoSolicitingHangingSignVariant crimsonHanging = NoSolicitingSignRegistry.getHanging(WoodType.CRIMSON).orElseThrow();

        // 1. Place standing spruce sign and verify BE + spawn cancellation
        helper.setBlock(SIGN_RELATIVE_IN, spruce.standingBlock().get());
        BlockEntity standBe = helper.getBlockEntity(SIGN_RELATIVE_IN, NoSolicitingSignBlockEntity.class);
        helper.assertTrue(standBe != null, "Expected NoSolicitingSignBlockEntity for standing spruce sign");
        trySpawnTrader(helper, SIGN_RELATIVE_IN);
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER);

        // 2. Replace with wall bamboo sign and verify BE + spawn cancellation
        helper.setBlock(SIGN_RELATIVE_IN, bamboo.wallBlock().get());
        BlockEntity wallBe = helper.getBlockEntity(SIGN_RELATIVE_IN, NoSolicitingSignBlockEntity.class);
        helper.assertTrue(wallBe != null, "Expected NoSolicitingSignBlockEntity for wall bamboo sign");
        trySpawnTrader(helper, SIGN_RELATIVE_IN);
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER);

        // 3. Replace with ceiling cherry hanging sign and verify BE + spawn cancellation
        helper.setBlock(SIGN_RELATIVE_IN, cherryHanging.ceilingBlock().get());
        BlockEntity ceilingBe = helper.getBlockEntity(SIGN_RELATIVE_IN, NoSolicitingSignBlockEntity.class);
        helper.assertTrue(ceilingBe != null, "Expected NoSolicitingSignBlockEntity for ceiling cherry hanging sign");
        trySpawnTrader(helper, SIGN_RELATIVE_IN);
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER);

        // 4. Replace with wall crimson hanging sign and verify BE + spawn cancellation
        helper.setBlock(SIGN_RELATIVE_IN, crimsonHanging.wallBlock().get());
        BlockEntity wallHangingBe = helper.getBlockEntity(SIGN_RELATIVE_IN, NoSolicitingSignBlockEntity.class);
        helper.assertTrue(wallHangingBe != null, "Expected NoSolicitingSignBlockEntity for wall crimson hanging sign");
        trySpawnTrader(helper, SIGN_RELATIVE_IN);
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER);

        helper.succeed();
    }

    public static void spawnTraderTalismanIn(GameTestHelper helper) {
        spawnPlayerWithTalisman(helper, true);
        trySpawnTrader(helper, TALISMAN_PLAYER_SPAWN);
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER);
        helper.succeed();
    }

    public static void spawnTraderTalismanInBarely(GameTestHelper helper) {
        Player player = spawnPlayerWithTalisman(helper, true);
        trySpawnTraderBarelyIn(helper, getRelativePos(helper, player));
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER);
        helper.succeed();
    }

    public static void spawnTraderTalismanInDisabled(GameTestHelper helper) {
        spawnPlayerWithTalisman(helper, false);
        trySpawnTrader(helper, TALISMAN_PLAYER_SPAWN);
        helper.succeedWhenEntityPresent(EntityTypes.WANDERING_TRADER, TALISMAN_PLAYER_SPAWN);
    }

    public static void spawnTraderTalismanOut(GameTestHelper helper) {
        spawnPlayerWithTalisman(helper, true);
        trySpawnTrader(helper, SIGN_RELATIVE_OUT);
        helper.succeedWhenEntityPresent(EntityTypes.WANDERING_TRADER, SIGN_RELATIVE_OUT);
    }

    public static void spawnTraderTalismanOutDisabled(GameTestHelper helper) {
        spawnPlayerWithTalisman(helper, false);
        trySpawnTrader(helper, SIGN_RELATIVE_OUT);
        helper.succeedWhenEntityPresent(EntityTypes.WANDERING_TRADER, SIGN_RELATIVE_OUT);
    }

    public static void spawnTraderTalismanOutBarely(GameTestHelper helper) {
        Player player = spawnPlayerWithTalisman(helper, true);
        BlockPos barelyOut = trySpawnTraderBarelyOut(helper, getRelativePos(helper, player));
        helper.succeedWhenEntityPresent(EntityTypes.WANDERING_TRADER, barelyOut);
    }

    public static void spawnTraderCapOutBarely(GameTestHelper helper) {
        setSpawnCapConfig(1);
        trySpawnTrader(helper, TALISMAN_PLAYER_SPAWN);
        BlockPos traderPos = trySpawnTraderBarelyOut(helper, TALISMAN_PLAYER_SPAWN);
        helper.succeedWhenEntityPresent(EntityTypes.WANDERING_TRADER, traderPos);
    }

    public static void spawnTraderCapInBarely(GameTestHelper helper) {
        setSpawnCapConfig(1);
        trySpawnTrader(helper, TALISMAN_PLAYER_SPAWN);
        BlockPos barelyIn = trySpawnTraderBarelyIn(helper, TALISMAN_PLAYER_SPAWN);
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER, barelyIn);
        helper.succeed();
    }

    public static void spawnTraderCapInBarelyMany(GameTestHelper helper) {
        setSpawnCapConfig(12);
        trySpawnTrader(helper, TALISMAN_PLAYER_SPAWN);
        BlockPos barelyIn = trySpawnTraderBarelyInMultiple(helper, TALISMAN_PLAYER_SPAWN, 100);
        helper.assertEntitiesPresent(EntityTypes.WANDERING_TRADER, barelyIn, 11, 2);
        helper.succeed();
    }

    public static void spawnTraderCapTraderAndLlamasLimited(GameTestHelper helper) {
        setSpawnCapConfig(1);
        WanderingTrader trader = trySpawnTrader(helper, TALISMAN_PLAYER_SPAWN);
        tryToSpawnLlamaFor(helper, trader);
        tryToSpawnLlamaFor(helper, trader);
        helper.assertEntitiesPresent(EntityTypes.WANDERING_TRADER, TALISMAN_PLAYER_SPAWN, 1, 2);
        helper.assertEntitiesPresent(EntityTypes.TRADER_LLAMA, TALISMAN_PLAYER_SPAWN, 1, 2);
        helper.succeed();
    }

    public static void spawnTraderCapTraderAndLlamasNoLimit(GameTestHelper helper) {
        setSpawnCapConfig(0);
        WanderingTrader trader = trySpawnTrader(helper, TALISMAN_PLAYER_SPAWN);
        tryToSpawnLlamaFor(helper, trader);
        tryToSpawnLlamaFor(helper, trader);
        tryToSpawnLlamaFor(helper, trader);
        helper.assertEntitiesPresent(EntityTypes.WANDERING_TRADER, TALISMAN_PLAYER_SPAWN, 1, 2);
        helper.assertEntitiesPresent(EntityTypes.TRADER_LLAMA, TALISMAN_PLAYER_SPAWN, 3, 0);
        helper.succeed();
    }

    public static void spawnTraderRugOut(GameTestHelper helper) {
        BlockPos blockPos = trySpawnTraderBarelyOut(helper, RUG_POS);
        helper.succeedWhenEntityPresent(EntityTypes.WANDERING_TRADER, blockPos);
    }

    public static void spawnTraderRugIn(GameTestHelper helper) {
        BlockPos blockPos = trySpawnTraderBarelyIn(helper, RUG_POS);
        helper.assertEntityNotPresent(EntityTypes.WANDERING_TRADER, blockPos);
        helper.succeed();
    }

    /*
    ====================== Test Helpers ======================
     */
    public static BlockPos trySpawnTraderBarelyInMultiple(GameTestHelper helper, BlockPos blockPos, int num) {
        BlockPos pos = null;
        for (int i = 0; i <= num; i++) {
            BlockPos barelyIn = trySpawnTraderBarelyIn(helper, blockPos);
            if (pos == null) {
                pos = barelyIn;
            }
        }
        return pos;
    }

    public static void setSpawnCapConfig(int cap) {
        if (Config.ENTITY_SPAWN_CAP.get() != cap) {
            Config.ENTITY_SPAWN_CAP.set(cap);
        }
    }

    public static WanderingTrader trySpawnTrader(GameTestHelper helper, BlockPos pos) {
        return trySpawnTrader(helper, pos, true);
    }

    public static WanderingTrader trySpawnTrader(GameTestHelper helper, BlockPos pos, boolean absolute) {
        ServerLevel level = helper.getLevel();
        WanderingTrader trader = EntityTypes.WANDERING_TRADER.spawn(level, null, null,
                absolute ? helper.absolutePos(pos) : pos, EntitySpawnReason.EVENT, true, false
        );
        if (trader != null) {
            trader.removeFreeWill();
        }
        return trader;
    }

    public static BlockPos trySpawnTraderBarelyIn(GameTestHelper helper, BlockPos pos) {
        return trySpawnTraderBarely(helper, pos, true);
    }

    public static BlockPos trySpawnTraderBarelyOut(GameTestHelper helper, BlockPos pos) {
        return trySpawnTraderBarely(helper, pos, false);
    }

    public static BlockPos trySpawnTraderBarely(GameTestHelper helper, BlockPos pos, boolean in) {
        BlockPos blockPos = getBarelyPos(helper, pos, in);
        trySpawnTrader(helper, blockPos, true);
        return blockPos;
    }

    @NotNull
    public static BlockPos getBarelyPos(GameTestHelper helper, BlockPos pos, boolean in) {
        BlockPos absolutePos = helper.absolutePos(pos);
        ChunkPos chunkPos = helper.getLevel().getChunk(absolutePos).getPos();
        int offset = in ? 15 : 20;
        return getRelativePos(
                helper,
                new BlockPos(
                        chunkPos.getMaxBlockX(),
                        absolutePos.getY(),
                        chunkPos.getMinBlockZ()
                ).offset(offset, 0, -offset)
        );
    }

    public static Player spawnPlayerWithTalisman(GameTestHelper helper, boolean enabled) {
        Player fakePlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.getLevel().addFreshEntity(fakePlayer);
        BlockPos playerPos = helper.absolutePos(TALISMAN_PLAYER_SPAWN);
        fakePlayer.teleportTo(playerPos.getX(), playerPos.getY(), playerPos.getZ());
        AntiSolicitorTalismanItem item = (AntiSolicitorTalismanItem) CommonRegistry.NO_SOLICITING_TALISMAN.get();
        fakePlayer.addItem(item.getDefaultInstance(enabled));
        return fakePlayer;
    }

    public static void tryToSpawnLlamaFor(GameTestHelper helper, WanderingTrader trader) {
        ServerLevel serverLevel = helper.getLevel();
        TraderLlama traderllama = EntityTypes.TRADER_LLAMA.spawn(serverLevel, trader.blockPosition(), EntitySpawnReason.EVENT);
        assert traderllama != null;
        traderllama.removeFreeWill();
    }

    /**
     * Bypasses {@link GameTestHelper#relativePos(BlockPos)} because vanilla rotates by {@code CLOCKWISE_180}
     * (inverting X/Z for {@code Rotation.NONE}), whereas NeoForge 26.3 patches it to use {@code getInverse()}.
     * Subtracting {@code helper.absolutePos(BlockPos.ZERO)} works consistently across both Fabric and NeoForge.
     */
    public static @NotNull BlockPos getRelativePos(GameTestHelper helper, BlockPos absolutePos) {
        return absolutePos.subtract(helper.absolutePos(BlockPos.ZERO));
    }

    public static @NotNull BlockPos getRelativePos(GameTestHelper helper, Player player) {
        return getRelativePos(helper, player.blockPosition());
    }

}
