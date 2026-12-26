package tekkit.netherores;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

public class NetherOres implements ModInitializer {
	public static final String ID = "netherores";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		for (NetherOre ore : NetherOre.values()) {
			ore.register();
		}

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS)
				.register(output -> output.insertAfter(Items.NETHER_QUARTZ_ORE, NetherOre.values()));
	}
}
