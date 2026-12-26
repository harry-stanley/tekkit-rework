package tekkit.smoke.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import tekkit.smoke.BoxBlockEntity;
import tekkit.smoke.SmokeMod;

public class BoxGameTest {
	private static final BlockPos BOX = new BlockPos(1, 1, 1);

	/** The box ticks along with vanilla: a hopper above it must push its item in. */
	@GameTest(maxTicks = 100)
	public void hopperFillsBox(GameTestHelper helper) {
		helper.setBlock(BOX, SmokeMod.BOX);
		helper.setBlock(BOX.above(), Blocks.HOPPER);
		helper.getBlockEntity(BOX.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND));

		helper.succeedWhen(() -> helper.assertTrue(
				helper.getBlockEntity(BOX, BoxBlockEntity.class).getItem(0).is(Items.DIAMOND),
				"Expected the hopper to move its diamond into the box"));
	}
}
