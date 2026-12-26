package tekkit.netherores.test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import tekkit.netherores.NetherOre;
import tekkit.netherores.NetherOreBlock;

/** Goes to the Nether, finds a place with many ores in sight and looks at them. */
@SuppressWarnings("UnstableApiUsage")
public class GenerationClientGameTest implements FabricClientGameTest {
	private static final int CHUNKS = 5;

	private record View(BlockPos eye, Direction facing, int kinds, int ores) {
		boolean betterThan(View other) {
			return other == null || kinds > other.kinds || kinds == other.kinds && ores > other.ores;
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			var server = singleplayer.getServer();
			server.runOnServer(minecraft -> assertNoTin(minecraft.getLevel(Level.NETHER)));
			View view = server.computeOnServer(minecraft -> findView(minecraft.getLevel(Level.NETHER)));

			if (view.kinds() < 3) {
				throw new AssertionError("Expected at least 3 kinds of ore in sight, not " + view.kinds());
			}

			server.runCommand("gamemode spectator @p");
			server.runCommand("execute in minecraft:the_nether run tp @p %d.5 %.2f %d.5 %.0f 0".formatted(
					view.eye().getX(), view.eye().getY() + 0.5 - 1.62, view.eye().getZ(), view.facing().toYRot()));
			context.waitFor(client -> client.level != null && client.level.dimension() == Level.NETHER && client.gui.screen() == null, 400);
			singleplayer.getConnection().waitForChunksRender();
			context.getInput().pressKey(options -> options.keyToggleGui);
			context.waitTicks(20);
			context.takeScreenshot("nether");
			server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
			context.waitTicks(20);
			context.takeScreenshot("nether_with_night_vision");
			context.getInput().pressKey(options -> options.keyToggleGui);
			context.waitTick();
		}
	}

	/** No mod supplies tin here, unlike on the game test server. */
	private static void assertNoTin(ServerLevel nether) {
		int tin = 0;
		int copper = 0;

		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, CHUNKS * 16 - 1, 127, CHUNKS * 16 - 1)) {
			tin += nether.getBlockState(pos).is(NetherOre.TIN.block()) ? 1 : 0;
			copper += nether.getBlockState(pos).is(NetherOre.COPPER.block()) ? 1 : 0;
		}

		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(NetherOre.TIN));
		boolean smelts = nether.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, nether).isPresent();

		if (tin > 0 || copper == 0 || smelts) {
			throw new AssertionError("Without tin from another mod, nether tin should not generate or smelt. Tin: " + tin + ", copper: " + copper + ", smelts: " + smelts);
		}
	}

	private static View findView(ServerLevel nether) {
		List<BlockPos> ores = new ArrayList<>();
		List<BlockPos> eyes = new ArrayList<>();

		for (BlockPos pos : BlockPos.betweenClosed(1, 32, 1, CHUNKS * 16 - 2, 110, CHUNKS * 16 - 2)) {
			if (nether.getBlockState(pos).getBlock() instanceof NetherOreBlock) {
				ores.add(pos.immutable());
			} else if (pos.getX() % 6 == 0 && pos.getY() % 6 == 0 && pos.getZ() % 6 == 0
					&& BlockPos.betweenClosedStream(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)).allMatch(near -> nether.getBlockState(near).isAir())) {
				eyes.add(pos.immutable());
			}
		}

		View best = null;

		for (BlockPos eye : eyes) {
			for (Direction facing : Direction.Plane.HORIZONTAL) {
				Set<Block> kinds = new HashSet<>();
				int seen = 0;

				for (BlockPos ore : ores) {
					if (ore.closerThan(eye, 14) && inSight(nether, eye, facing, ore)) {
						kinds.add(nether.getBlockState(ore).getBlock());
						seen++;
					}
				}

				View view = new View(eye, facing, kinds.size(), seen);
				best = view.betterThan(best) ? view : best;
			}
		}

		return best;
	}

	/** Whether the ore is well inside the picture with nothing in front of it. */
	private static boolean inSight(ServerLevel nether, BlockPos eye, Direction facing, BlockPos ore) {
		Vec3 from = Vec3.atCenterOf(eye);
		Vec3 to = Vec3.atCenterOf(ore);

		if (to.subtract(from).normalize().dot(Vec3.atLowerCornerOf(facing.getUnitVec3i())) < 0.85) {
			return false;
		}

		return nether.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty())).getBlockPos().equals(ore);
	}
}
