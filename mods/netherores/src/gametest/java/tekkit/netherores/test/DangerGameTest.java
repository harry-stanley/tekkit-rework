package tekkit.netherores.test;

import java.util.List;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import tekkit.netherores.NetherOre;
import tekkit.netherores.NetherOreBlock;
import tekkit.netherores.NetherOres;

/**
 * The Danger section of SPEC.md.
 *
 * <p>Tests share one world and run side by side. Those with pigmen or changed game rules start and finish within
 * one tick, so they can't affect the others.
 */
public class DangerGameTest {
	private static final BlockPos CENTER = new BlockPos(4, 4, 4);
	private static final BlockState ORE = NetherOre.COAL.block().defaultBlockState();
	private static final BlockState ARMED = ORE.setValue(NetherOreBlock.ARMED, true);

	/** Changes a block without telling anyone, so clearing up doesn't arm more ores. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS;

	private static final int FUSE = 75;

	// Pigmen

	/** The box reaches 32 blocks past the ore, so its top is 33 above the ore's own corner. */
	@GameTest
	public void pigmenInRangeAreHit(GameTestHelper helper) {
		ZombifiedPiglin inside = pigman(helper, 32.9);
		ZombifiedPiglin alerted = pigman(helper, 60);
		ZombifiedPiglin calm = pigman(helper, 100);
		ServerPlayer player = mine(helper, Items.IRON_PICKAXE, GameType.SURVIVAL);

		helper.assertTrue(inside.getTarget() == player, "A pigman in range should be angry");
		helper.assertTrue(inside.hurtTime > 0 && inside.getDeltaMovement().horizontalDistance() > 0, "A pigman in range should flinch and be knocked back");
		helper.assertValueEqual(inside.getHealth(), inside.getMaxHealth(), "health of a pigman in range");
		helper.assertTrue(alerted.getTarget() == player, "A pigman near an angry one should be angry");
		helper.assertValueEqual(alerted.hurtTime, 0, "hurt time of an alerted pigman");
		helper.assertTrue(calm.getTarget() == null, "A pigman near neither should be calm");
		remove(inside, alerted, calm);
		helper.succeed();
	}

	@GameTest
	public void pigmenOutOfRangeAreCalm(GameTestHelper helper) {
		ZombifiedPiglin outside = pigman(helper, 33.1);
		mine(helper, Items.IRON_PICKAXE, GameType.SURVIVAL);
		helper.assertTrue(outside.getTarget() == null && outside.hurtTime == 0, "A pigman out of range should be calm");
		remove(outside);
		helper.succeed();
	}

	@GameTest
	public void creativeOrWrongToolAngersNobody(GameTestHelper helper) {
		ZombifiedPiglin pigman = pigman(helper, 2);
		mine(helper, Items.IRON_PICKAXE, GameType.CREATIVE);
		helper.assertTrue(pigman.getTarget() == null && pigman.hurtTime == 0, "Mining in creative mode should anger nobody");
		mine(helper, Items.WOODEN_PICKAXE, GameType.SURVIVAL);
		helper.assertTrue(pigman.getTarget() == null && pigman.hurtTime == 0, "Mining with the wrong tool should anger nobody");
		mine(helper, Items.STONE_PICKAXE, GameType.SURVIVAL);
		helper.assertTrue(pigman.getTarget() != null, "The same pigman should mind an ore mined properly");
		remove(pigman);
		helper.succeed();
	}

	// Arming

	/** 1 - (19/27)^3 is 65.2%. With 3,000 tries, being 5 points off by chance is less likely than one in a million. */
	@GameTest
	public void armsOneOfEightCorners(GameTestHelper helper) {
		int armed = 0;

		for (int i = 0; i < 3000; i++) {
			corners().forEach(corner -> helper.setBlock(corner, ORE, QUIETLY));
			removeCenter(helper);
			int now = countArmed(helper);
			helper.assertTrue(now <= 1, "One ore should arm at most one other, not " + now);
			armed += now;
		}

		clear(helper);
		helper.assertValueInBetween(0.60, armed / 3000.0, 0.70, "chance with eight corners");
		helper.succeed();
	}

	/** 1 - (26/27)^3 is 10.7%. */
	@GameTest
	public void armsOneCornerRarely(GameTestHelper helper) {
		BlockPos corner = CENTER.offset(1, -1, 1);
		int armed = 0;

		for (int i = 0; i < 3000; i++) {
			helper.setBlock(corner, ORE, QUIETLY);
			removeCenter(helper);
			armed += countArmed(helper);
		}

		clear(helper);
		helper.assertValueInBetween(0.077, armed / 3000.0, 0.137, "chance with one corner");
		helper.succeed();
	}

	@GameTest
	public void neverArmsFacesOrEdges(GameTestHelper helper) {
		cube(1).filter(pos -> !corners().contains(pos)).forEach(pos -> helper.setBlock(pos, ORE, QUIETLY));

		for (int i = 0; i < 300; i++) {
			removeCenter(helper);
		}

		int armed = countArmed(helper);
		clear(helper);
		helper.assertValueEqual(armed, 0, "armed ores that are not at a corner");
		helper.succeed();
	}

	/** If arming counted as removing, one removal would set off a whole vein. */
	@GameTest
	public void armingDoesNotSpread(GameTestHelper helper) {
		for (int i = 0; i < 50; i++) {
			cube(3).forEach(pos -> helper.setBlock(pos, ORE, QUIETLY));
			helper.setBlock(CENTER, Blocks.AIR);
			helper.assertTrue(countArmed(helper) <= 1, "Arming an ore should not arm more");
		}

		clear(helper);
		helper.succeed();
	}

	@GameTest
	public void armsOtherKindsOfOre(GameTestHelper helper) {
		BlockPos corner = CENTER.offset(1, 1, 1);

		for (NetherOre ore : NetherOre.values()) {
			helper.setBlock(corner, ore.block());
			armBy(helper, corner);
			helper.assertBlockPresent(ore.block(), corner);
		}

		clear(helper);
		helper.succeed();
	}

	// Exploding

	@GameTest(maxTicks = 120)
	public void explodesAfterTheFuse(GameTestHelper helper) {
		BlockPos corner = CENTER.offset(1, 1, 1);
		helper.setBlock(corner, ORE);
		armBy(helper, corner);
		helper.setBlock(corner.above(), Blocks.DIRT);

		helper.runAfterDelay(FUSE - 1, () -> {
			helper.assertBlockProperty(corner, NetherOreBlock.ARMED, true);
			helper.assertBlockPresent(Blocks.DIRT, corner.above());
		});
		helper.runAfterDelay(FUSE, () -> {
			helper.assertBlockNotPresent(NetherOre.COAL.block(), corner);
			helper.assertBlockNotPresent(Blocks.DIRT, corner.above());
			clear(helper);
			helper.succeed();
		});
	}

	/** The fuse belongs to a position, so a moved ore needs a new one or it would smoke for ever. */
	@GameTest(maxTicks = 200)
	public void anArmedOreMovedByAPistonStillExplodes(GameTestHelper helper) {
		BlockPos piston = CENTER.west(2);
		helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
		helper.setBlock(piston.east(), ARMED);

		helper.runAfterDelay(40, () -> helper.setBlock(piston.west(), Blocks.REDSTONE_BLOCK));
		helper.runAfterDelay(50, () -> helper.assertBlockProperty(CENTER, NetherOreBlock.ARMED, true));
		helper.runAfterDelay(50 + FUSE, () -> {
			helper.assertBlockNotPresent(NetherOre.COAL.block(), CENTER);
			clear(helper);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void miningAnArmedOreStopsIt(GameTestHelper helper) {
		BlockPos corner = CENTER.offset(1, 1, 1);
		helper.setBlock(corner, NetherOre.DIAMOND.block());
		armBy(helper, corner);
		helper.setBlock(corner.above(), Blocks.DIRT);

		helper.runAfterDelay(FUSE - 5, () -> {
			helper.assertBlockProperty(corner, NetherOreBlock.ARMED, true);
			mineAt(helper, corner, Items.IRON_PICKAXE, GameType.SURVIVAL);
			List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, corner, 2);
			helper.assertTrue(drops.size() == 1 && drops.getFirst().getItem().is(NetherOre.DIAMOND.asItem()), "An armed ore should drop the normal ore");
			drops.forEach(ItemEntity::discard);
		});
		helper.runAfterDelay(FUSE + 5, () -> {
			helper.assertBlockPresent(Blocks.DIRT, corner.above());
			clear(helper);
			helper.succeed();
		});
	}

	@GameTest
	public void armedOreNeedsTheSamePickaxe(GameTestHelper helper) {
		helper.setBlock(CENTER, NetherOre.DIAMOND.block().defaultBlockState().setValue(NetherOreBlock.ARMED, true));
		mineAt(helper, CENTER, Items.STONE_PICKAXE, GameType.SURVIVAL);
		helper.assertTrue(helper.getEntities(EntityTypes.ITEM, CENTER, 2).isEmpty(), "A stone pickaxe should not mine an armed diamond ore");
		helper.succeed();
	}

	/** A blast in solid ore destroys enough ores that some survivor is all but sure to be armed. */
	@GameTest
	public void blastsArmMoreOres(GameTestHelper helper) {
		cube(3).forEach(pos -> helper.setBlock(pos, ORE, QUIETLY));
		explode(helper);
		int armed = countArmed(helper);
		clear(helper);
		helper.assertTrue(armed > 0, "The blast should have armed another ore");
		helper.succeed();
	}

	@GameTest
	public void blastsStartFires(GameTestHelper helper) {
		int fires = 0;

		for (int i = 0; i < 20; i++) {
			cube(3).filter(pos -> pos.getY() == CENTER.getY() - 1).forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN, QUIETLY));
			explode(helper);
			fires += (int) cube(3).filter(pos -> helper.getBlockState(pos).is(Blocks.FIRE)).count();
			clear(helper);
		}

		helper.assertTrue(fires > 0, "Explosions should start fires");
		helper.succeed();
	}

	// Settings

	@GameTest
	public void settings(GameTestHelper helper) {
		helper.assertValueEqual(rule(helper, NetherOres.EXPLOSION_POWER), 2, "default explosion power");
		helper.assertValueEqual(rule(helper, NetherOres.ARMING_TRIES), 3, "default arming tries");

		try {
			setRule(helper, NetherOres.ARMING_TRIES, 0);
			corners().forEach(corner -> helper.setBlock(corner, ORE, QUIETLY));

			for (int i = 0; i < 50; i++) {
				removeCenter(helper);
			}

			helper.assertValueEqual(countArmed(helper), 0, "armed ores with no tries");
			clear(helper);

			int normal = crater(helper);
			setRule(helper, NetherOres.EXPLOSION_POWER, 1);
			int small = crater(helper);
			helper.assertTrue(small < normal, "Power 1 should make a smaller hole than power 2, not " + small + " against " + normal);
		} finally {
			setRule(helper, NetherOres.ARMING_TRIES, 3);
			setRule(helper, NetherOres.EXPLOSION_POWER, 2);
		}

		helper.succeed();
	}

	private static int rule(GameTestHelper helper, GameRule<Integer> rule) {
		return helper.getLevel().getGameRules().get(rule);
	}

	private static void setRule(GameTestHelper helper, GameRule<Integer> rule, int value) {
		helper.getLevel().getGameRules().set(rule, value, helper.getLevel().getServer());
	}

	/** How many blocks of dirt ten explosions remove. */
	private static int crater(GameTestHelper helper) {
		int removed = 0;

		for (int i = 0; i < 10; i++) {
			cube(3).forEach(pos -> helper.setBlock(pos, Blocks.DIRT, QUIETLY));
			explode(helper);
			removed += (int) cube(3).filter(pos -> !helper.getBlockState(pos).is(Blocks.DIRT)).count();
			clear(helper);
		}

		return removed;
	}

	/** Runs out the fuse of an armed ore in the centre at once. */
	private static void explode(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(CENTER, ARMED, QUIETLY);
		ARMED.tick(level, helper.absolutePos(CENTER), level.getRandom());
		helper.assertBlockNotPresent(NetherOre.COAL.block(), CENTER);
	}

	/** Removes ores next to the given one until it is armed. */
	private static void armBy(GameTestHelper helper, BlockPos corner) {
		for (int i = 0; i < 1000; i++) {
			if (helper.getBlockState(corner).getValue(NetherOreBlock.ARMED)) {
				return;
			}

			removeCenter(helper);
		}

		throw helper.assertionException("The ore was never armed");
	}

	private static void removeCenter(GameTestHelper helper) {
		helper.setBlock(CENTER, ORE, QUIETLY);
		helper.setBlock(CENTER, Blocks.AIR);
	}

	private static int countArmed(GameTestHelper helper) {
		return (int) cube(3).map(helper::getBlockState).filter(state -> state.getBlock() instanceof NetherOreBlock && state.getValue(NetherOreBlock.ARMED)).count();
	}

	private static void clear(GameTestHelper helper) {
		cube(3).forEach(pos -> helper.setBlock(pos, Blocks.AIR, QUIETLY));
		helper.getEntities(EntityTypes.ITEM, CENTER, 8).forEach(ItemEntity::discard);
	}

	private static Stream<BlockPos> cube(int radius) {
		return BlockPos.betweenClosedStream(CENTER.offset(-radius, -radius, -radius), CENTER.offset(radius, radius, radius)).map(BlockPos::immutable);
	}

	private static List<BlockPos> corners() {
		return cube(1).filter(pos -> pos.getX() != CENTER.getX() && pos.getY() != CENTER.getY() && pos.getZ() != CENTER.getZ()).toList();
	}

	/** Above the ore, because the chunks further away may not be loaded. */
	private static ZombifiedPiglin pigman(GameTestHelper helper, double above) {
		return helper.spawn(EntityTypes.ZOMBIFIED_PIGLIN, Vec3.atBottomCenterOf(CENTER).add(0, above, 0));
	}

	private static void remove(ZombifiedPiglin... pigmen) {
		for (ZombifiedPiglin pigman : pigmen) {
			pigman.discard();
		}
	}

	private static ServerPlayer mine(GameTestHelper helper, Item tool, GameType mode) {
		helper.setBlock(CENTER, ORE);
		return mineAt(helper, CENTER, tool, mode);
	}

	private static ServerPlayer mineAt(GameTestHelper helper, BlockPos pos, Item tool, GameType mode) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(mode);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(pos.east(2))));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
		helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pos)), "The ore should break");
		return player;
	}
}
