package tekkit.netherores.test;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import tekkit.netherores.NetherOre;

/**
 * The Generation section of SPEC.md.
 *
 * <p>The test server normally has a flat Nether of basalt. The world preset in this test mod's data gives it a real
 * one, always from the same seed.
 */
public class GenerationGameTest {
	/** Chunks along each side of the square that is counted. */
	private static final int SIZE = 16;
	private static final int HEIGHT = 128;

	/**
	 * What the spec asks for.
	 *
	 * @param blocks how many blocks a vein of the spec's size has in solid netherrack, on average. Worked out by running
	 *               Minecraft's formula 20,000 times. Lapis is so low because most veins of size 3 miss every block.
	 */
	private record Veins(NetherOre ore, int perChunk, double blocks, int top) {
	}

	private static final List<Veins> SPEC = List.of(
			new Veins(NetherOre.COAL, 24, 11.62, 127),
			new Veins(NetherOre.DIAMOND, 3, 5.71, 31),
			new Veins(NetherOre.GOLD, 4, 8.40, 95),
			new Veins(NetherOre.IRON, 8, 15.28, 95),
			new Veins(NetherOre.LAPIS, 6, 0.46, 127),
			new Veins(NetherOre.REDSTONE, 8, 6.78, 95),
			new Veins(NetherOre.COPPER, 8, 15.28, 95));

	/** Caves and other blocks leave less room for ores, so this only expects ores where there was netherrack. */
	@GameTest(maxTicks = 400)
	public void amountsAndHeights(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		int[][] ores = new int[NetherOre.values().length][HEIGHT];
		int[] room = new int[HEIGHT];

		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				count(nether.getChunk(x, z), ores, room);
			}
		}

		for (Veins veins : SPEC) {
			int[] found = ores[veins.ore().ordinal()];
			int quarter = (veins.top() + 1) / 4;
			compare(helper, veins, found, room, 0, veins.top() + 1);

			// Quarters show whether the heights are spread evenly.
			for (int from = 0; from <= veins.top(); from += quarter) {
				compare(helper, veins, found, room, from, from + quarter);
			}

			for (int y = veins.top() + 3; y < HEIGHT; y++) {
				helper.assertValueEqual(found[y], 0, veins.ore() + " at height " + y);
			}
		}

		for (int y = 0; y < HEIGHT; y++) {
			helper.assertValueEqual(ores[NetherOre.TIN.ordinal()][y], 0, "tin at height " + y);
		}

		helper.succeed();
	}

	private static void count(LevelChunk chunk, int[][] ores, int[] room) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 15, HEIGHT - 1, 15)) {
			BlockState state = chunk.getBlockState(pos);

			if (state.is(Blocks.NETHERRACK)) {
				room[pos.getY()]++;
			}

			for (NetherOre ore : NetherOre.values()) {
				if (state.is(ore.block())) {
					ores[ore.ordinal()][pos.getY()]++;
					room[pos.getY()]++;
				}
			}
		}
	}

	private static void compare(GameTestHelper helper, Veins veins, int[] found, int[] room, int from, int to) {
		double density = veins.perChunk() * veins.blocks() / ((veins.top() + 1) * 256);
		double expected = 0;
		int actual = 0;

		// The middle of a vein is on average one block below where it starts.
		for (int y = Math.max(from - 1, 0); y < to - 1; y++) {
			expected += room[y] * density;
			actual += found[y];
		}

		// Four times what chance alone does to this many veins, and a little for veins that overlap.
		double tolerance = 0.04 + 4 * Math.sqrt(Math.max(veins.blocks(), 1.6) / expected);

		helper.assertValueInBetween(1 - tolerance, actual / expected, 1 + tolerance, "share of the expected " + veins.ore() + " from height " + from + " to " + (to - 1));
	}

	@GameTest
	public void everyNetherBiomeHasThem(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		var features = registries.lookupOrThrow(Registries.PLACED_FEATURE);

		for (Holder<Biome> biome : registries.lookupOrThrow(Registries.BIOME).getOrThrow(BiomeTags.IS_NETHER)) {
			for (Veins veins : SPEC) {
				helper.assertTrue(biome.value().getGenerationSettings().hasFeature(features.getValueOrThrow(key(veins.ore()))), biome.getRegisteredName() + " should have " + veins.ore());
			}
		}

		helper.succeed();
	}

	@GameTest
	public void onlyNetherrackIsReplaced(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var features = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
		List<Block> others = List.of(Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SOUL_SAND, Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_BRICKS);
		BlockPos center = new BlockPos(4, 4, 4);
		List<BlockPos> cube = BlockPos.betweenClosedStream(center.offset(-3, -3, -3), center.offset(3, 3, 3)).map(BlockPos::immutable).toList();
		RandomSource random = RandomSource.create(1);

		for (Veins veins : SPEC) {
			PlacedFeature feature = features.getValueOrThrow(key(veins.ore()));

			// Every second block is netherrack.
			for (int i = 0; i < cube.size(); i++) {
				helper.setBlock(cube.get(i), i % 2 == 0 ? Blocks.NETHERRACK : others.get(i % others.size()), Block.UPDATE_CLIENTS);
			}

			for (int i = 0; i < 50; i++) {
				feature.feature().value().place(level, level.getChunkSource().getGenerator(), random, helper.absolutePos(center));
			}

			int placed = 0;

			for (int i = 0; i < cube.size(); i++) {
				if (i % 2 == 0) {
					placed += helper.getBlockState(cube.get(i)).is(veins.ore().block()) ? 1 : 0;
				} else {
					helper.assertBlockPresent(others.get(i % others.size()), cube.get(i));
				}
			}

			helper.assertTrue(placed > 0, veins.ore() + " should have replaced some netherrack");
		}

		// Quietly, so clearing up doesn't arm any ores.
		cube.forEach(pos -> helper.setBlock(pos, Blocks.AIR, Block.UPDATE_CLIENTS));
		helper.succeed();
	}

	private static ResourceKey<PlacedFeature> key(NetherOre ore) {
		return ResourceKey.create(Registries.PLACED_FEATURE, BuiltInRegistries.BLOCK.getKey(ore.block()));
	}
}
