package tekkit.netherores.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;

import tekkit.netherores.NetherOres;

/**
 * Offers a data pack that calls iron ore tin ore, as if another mod supplied tin.
 *
 * <p>The game test server turns on every pack it finds, so all server tests run with tin. New worlds in the client leave
 * it off, so all client tests run without.
 */
public class PretendTin implements ModInitializer {
	@Override
	public void onInitialize() {
		var tests = FabricLoader.getInstance().getModContainer(NetherOres.ID + "_test").orElseThrow();
		ResourceLoader.registerBuiltinPack(NetherOres.id("tin"), tests, PackActivationType.NORMAL);
	}
}
