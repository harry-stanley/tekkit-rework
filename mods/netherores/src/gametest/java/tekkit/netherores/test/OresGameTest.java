package tekkit.netherores.test;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import tekkit.netherores.NetherOre;

/** The Blocks section of SPEC.md. */
public class OresGameTest {
	private static final BlockPos ORE = new BlockPos(1, 1, 1);

	private record Expected(Item weakestPickaxe, Item tooWeak, Item smeltsInto, int count) {}

	private static Expected stone(Item smeltsInto, int count) {
		return new Expected(Items.STONE_PICKAXE, Items.WOODEN_PICKAXE, smeltsInto, count);
	}

	private static Expected iron(Item smeltsInto, int count) {
		return new Expected(Items.IRON_PICKAXE, Items.STONE_PICKAXE, smeltsInto, count);
	}

	/** Tin does not smelt until another mod supplies tin ore. */
	private static final Map<NetherOre, Expected> SPEC = Map.of(
			NetherOre.COAL, stone(Items.COAL, 1),
			NetherOre.DIAMOND, iron(Items.DIAMOND, 1),
			NetherOre.GOLD, iron(Items.GOLD_ORE, 1),
			NetherOre.IRON, stone(Items.IRON_ORE, 1),
			NetherOre.LAPIS, iron(Items.LAPIS_LAZULI, 8),
			NetherOre.REDSTONE, iron(Items.REDSTONE, 6),
			NetherOre.COPPER, stone(Items.COPPER_ORE, 1),
			NetherOre.TIN, stone(Items.AIR, 0));

	@GameTest
	public void rightPickaxeDropsTheOre(GameTestHelper helper) {
		for (NetherOre ore : NetherOre.values()) {
			assertDrops(helper, ore, new ItemStack(SPEC.get(ore).weakestPickaxe()), 1);
		}

		helper.succeed();
	}

	@GameTest
	public void weakerPickaxeDropsNothing(GameTestHelper helper) {
		for (NetherOre ore : NetherOre.values()) {
			assertDrops(helper, ore, new ItemStack(SPEC.get(ore).tooWeak()), 0);
			assertDrops(helper, ore, ItemStack.EMPTY, 0);
		}

		helper.succeed();
	}

	@GameTest
	public void fortuneAddsNothing(GameTestHelper helper) {
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);

		for (NetherOre ore : NetherOre.values()) {
			// Often enough that a bonus would show.
			for (int i = 0; i < 20; i++) {
				assertDrops(helper, ore, pickaxe.copy(), 1);
			}
		}

		helper.succeed();
	}

	@GameTest
	public void smelting(GameTestHelper helper) {
		for (NetherOre ore : NetherOre.values()) {
			Expected expected = SPEC.get(ore);
			SingleRecipeInput input = new SingleRecipeInput(new ItemStack(ore));
			var recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, helper.getLevel());

			if (expected.count() == 0) {
				helper.assertTrue(recipe.isEmpty(), ore + " should not smelt yet");
				continue;
			}

			helper.assertTrue(recipe.isPresent(), ore + " should smelt");
			ItemStack result = recipe.get().value().assemble(input);
			helper.assertValueEqual(result.getItem(), expected.smeltsInto(), ore + " smelting result");
			helper.assertValueEqual(result.getCount(), expected.count(), ore + " smelting count");
			helper.assertValueEqual(recipe.get().value().cookingTime(), 200, ore + " smelting time");
			helper.assertValueEqual(recipe.get().value().experience(), 0.0F, ore + " smelting experience");
		}

		helper.succeed();
	}

	@GameTest
	public void hardnessBlastResistanceSoundAndLight(GameTestHelper helper) {
		for (NetherOre ore : NetherOre.values()) {
			helper.setBlock(ORE, ore.block());
			var state = helper.getBlockState(ORE);
			helper.assertValueEqual(state.getDestroySpeed(helper.getLevel(), helper.absolutePos(ORE)), 5.0F, ore + " hardness");
			helper.assertValueEqual(ore.block().getExplosionResistance(), 0.6F, ore + " blast resistance");
			helper.assertTrue(state.getSoundsAsHolder(helper.getLevel()).orElseThrow().is(BlockSoundSets.STONE), ore + " should sound like stone");
			helper.assertValueEqual(state.getLightEmission(), 0, ore + " light");
			helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE), ore + " should be mined with a pickaxe");
		}

		helper.succeed();
	}

	/** Minecraft lists solid blocks by name, so a block left off is see-through from inside and does not suffocate. */
	@GameTest
	public void solidLikeNetherrack(GameTestHelper helper) {
		for (NetherOre ore : NetherOre.values()) {
			helper.setBlock(ORE, ore.block());
			var state = helper.getBlockState(ORE);
			helper.assertTrue(state.isSuffocating(helper.getLevel(), helper.absolutePos(ORE)), ore + " should suffocate");
			helper.assertTrue(state.is(BlockTags.BLOCKS_MOTION_NO_LEAVES), ore + " should block motion");
		}

		helper.succeed();
	}

	/** Other mods' machines would give the wrong amount if they took these for the ordinary ores. */
	@GameTest
	public void notTheOrdinaryOres(GameTestHelper helper) {
		for (NetherOre ore : NetherOre.values()) {
			new ItemStack(ore).tags().forEach(tag -> helper.assertFalse(tag.location().getPath().contains("ores"), ore + " should not be in " + tag.location()));
			ore.block().defaultBlockState().tags().forEach(tag -> helper.assertFalse(tag.location().getPath().contains("ores"), ore + " should not be in " + tag.location()));
		}

		helper.succeed();
	}

	/** Mines the ore the way a survival player does, and counts what falls out. */
	private static void assertDrops(GameTestHelper helper, NetherOre ore, ItemStack tool, int count) {
		String what = ore + " mined with " + tool;
		helper.setBlock(ORE, ore.block());
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(ORE)), what + " should break");
		helper.assertBlockNotPresent(ore.block(), ORE);

		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, ORE, 2);
		int found = 0;

		for (ItemEntity drop : drops) {
			helper.assertValueEqual(drop.getItem().getItem(), ore.asItem(), what + " drop");
			found += drop.getItem().getCount();
			drop.discard();
		}

		helper.assertValueEqual(found, count, what + " drop count");
		helper.assertTrue(helper.getEntities(EntityTypes.EXPERIENCE_ORB, ORE, 2).isEmpty(), what + " should give no experience");
	}
}
