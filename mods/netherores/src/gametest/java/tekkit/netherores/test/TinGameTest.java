package tekkit.netherores.test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import tekkit.netherores.NetherOre;
import tekkit.netherores.Tin;

/** How one tin ore is chosen. That it generates and smelts is tested with the other ores; {@link PretendTin} supplies it. */
public class TinGameTest {
	@GameTest
	public void choosesTheSameTinEveryTime(GameTestHelper helper) {
		assertChosen(helper, null);
		assertChosen(helper, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE, Items.IRON_ORE);
		assertChosen(helper, Items.GOLD_ORE, Items.IRON_ORE, Items.GOLD_ORE);
		helper.succeed();
	}

	/** Otherwise nether tin would smelt into itself. */
	@GameTest
	public void neverChoosesNetherTin(GameTestHelper helper) {
		Item ours = NetherOre.TIN.asItem();
		assertChosen(helper, null, ours);
		assertChosen(helper, Items.DEEPSLATE_REDSTONE_ORE, ours, Items.DEEPSLATE_REDSTONE_ORE);
		helper.succeed();
	}

	private static void assertChosen(GameTestHelper helper, Item expected, Item... ores) {
		List<Holder<Item>> holders = Arrays.stream(ores).<Holder<Item>>map(Item::builtInRegistryHolder).toList();
		helper.assertValueEqual(Tin.choose(holders), Optional.ofNullable(expected), "tin chosen from " + holders);
		helper.assertValueEqual(Tin.choose(holders.reversed()), Optional.ofNullable(expected), "tin chosen from " + holders + " in reverse");
	}
}
