package tekkit.netherores.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRule;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

import tekkit.netherores.NetherOre;
import tekkit.netherores.NetherOreBlock;
import tekkit.netherores.NetherOres;

/** Plays the real client: see an armed ore smoke, save and reload, watch it explode, and anger a pigman. */
@SuppressWarnings("UnstableApiUsage")
public class DangerClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		for (var rule : new GameRule<?>[] {NetherOres.EXPLOSION_POWER, NetherOres.ARMING_TRIES}) {
			for (String key : new String[] {rule.getDescriptionId(), rule.getDescriptionId() + ".description"}) {
				String text = context.computeOnClient(client -> Component.translatable(key).getString());
				check(!text.equals(key), key + " has no translation");
			}
		}

		BlockPos armed;
		TestWorldSave save;

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			save = singleplayer.getWorldSave();
			TestServerContext server = singleplayer.getServer();
			BlockPos feet = context.computeOnClient(client -> client.player.blockPosition());
			armed = feet.offset(0, 1, -5);
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @p");

			angerPigman(context, singleplayer, feet);

			// A wall of netherrack with the ore in the middle. The hole beside it is where ores are removed until it is armed.
			server.runCommand("fill " + at(armed.offset(-4, -1, -1)) + " " + at(armed.offset(4, 3, 0)) + " minecraft:netherrack");
			server.runCommand("setblock " + at(armed) + " " + id(NetherOre.COPPER));
			singleplayer.getServer().runOnServer(minecraft -> {
				var level = singleplayer.getConnection().getServerLevel();
				BlockPos corner = armed.offset(1, 1, -1);

				while (!level.getBlockState(armed).getValue(NetherOreBlock.ARMED)) {
					level.setBlockAndUpdate(corner, NetherOre.COPPER.block().defaultBlockState());
					level.removeBlock(corner, false);
				}
			});

			context.getInput().lookAt(armed);
			context.waitFor(client -> client.level.getBlockState(armed) == NetherOre.COPPER.block().defaultBlockState().setValue(NetherOreBlock.ARMED, true));
			context.waitTicks(30);
			context.takeScreenshot("armed_ore_smoking");
		}

		// The fuse has about 40 ticks left and must carry on in the loaded world.
		try (TestSingleplayerContext singleplayer = save.open()) {
			TestServerContext server = singleplayer.getServer();
			BlockState ore = NetherOre.COPPER.block().defaultBlockState().setValue(NetherOreBlock.ARMED, true);
			check(server.computeOnServer(minecraft -> singleplayer.getConnection().getServerLevel().getBlockState(armed) == ore), "The ore should still be armed after loading");
			server.waitFor(minecraft -> !singleplayer.getConnection().getServerLevel().getBlockState(armed).is(ore.getBlock()), 75);
			check(server.computeOnServer(minecraft -> !singleplayer.getConnection().getServerLevel().getBlockState(armed.above()).is(Blocks.NETHERRACK)), "The explosion should leave a hole");
			context.waitTicks(3);
			context.takeScreenshot("exploding");
			context.waitTicks(40);
			singleplayer.getConnection().waitForChunksRender();
			context.takeScreenshot("crater_and_fire");
		}
	}

	private static void angerPigman(ClientGameTestContext context, TestSingleplayerContext singleplayer, BlockPos feet) {
		TestServerContext server = singleplayer.getServer();
		BlockPos ore = feet.offset(0, 1, -2);
		server.runCommand("difficulty normal");
		server.runCommand("gamemode survival @p");
		server.runCommand("effect give @p minecraft:resistance infinite 255 true");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:iron_pickaxe");
		server.runCommand("setblock " + at(ore) + " " + id(NetherOre.IRON));
		server.runCommand("summon minecraft:zombified_piglin " + at(feet.offset(1, 0, -9)) + " {equipment:{mainhand:{id:\"minecraft:golden_sword\"},head:{id:\"minecraft:golden_helmet\"}}}");
		context.waitFor(client -> client.level.getBlockState(ore).is(NetherOre.IRON.block()) && client.player.getMainHandItem().is(Items.IRON_PICKAXE));
		context.getInput().lookAt(ore);
		context.waitTick();
		check(!server.computeOnServer(minecraft -> pigmanIsAngry(singleplayer)), "The pigman should start calm");

		context.getInput().holdKey(options -> options.keyAttack);
		context.waitFor(client -> client.level.getBlockState(ore).isAir());
		context.getInput().releaseKey(options -> options.keyAttack);
		server.waitFor(minecraft -> pigmanIsAngry(singleplayer), 20);
		context.waitTicks(25);
		context.takeScreenshot("angry_pigman");

		server.runCommand("kill @e[type=!player]");
		server.runCommand("gamemode creative @p");
		server.runCommand("tp @p " + at(feet));
		context.waitTicks(5);
	}

	private static boolean pigmanIsAngry(TestSingleplayerContext singleplayer) {
		return singleplayer.getConnection().getServerLevel().getEntities(EntityTypes.ZOMBIFIED_PIGLIN, pigman -> true).stream().anyMatch(ZombifiedPiglin::isAngry);
	}

	private static String at(BlockPos pos) {
		return "%d %d %d".formatted(pos.getX(), pos.getY(), pos.getZ());
	}

	private static String id(NetherOre ore) {
		return BuiltInRegistries.BLOCK.getKey(ore.block()).toString();
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
