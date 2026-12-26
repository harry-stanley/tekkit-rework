package tekkit.netherores.test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import tekkit.netherores.NetherOre;

/** Plays the real client: look at the ores, carry them, mine one in survival, and smelt one. */
@SuppressWarnings("UnstableApiUsage")
public class OresClientGameTest implements FabricClientGameTest {
	private static final int MENU_WIDTH = 176;
	private static final int MENU_HEIGHT = 166;

	private static final Map<NetherOre, String> NAMES = Map.of(
			NetherOre.COAL, "Nether Coal",
			NetherOre.DIAMOND, "Nether Diamond",
			NetherOre.IRON, "Nether Iron Ore",
			NetherOre.LAPIS, "Nether Lapis Lazuli",
			NetherOre.REDSTONE, "Nether Redstone Ore",
			NetherOre.COPPER, "Nether Copper Ore",
			NetherOre.TIN, "Nether Tin Ore");

	@Override
	public void runTest(ClientGameTestContext context) {
		stoneIsHidden(context);

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			BlockPos feet = context.computeOnClient(client -> client.player.blockPosition());
			server.runCommand("time set noon");

			// Two rows in a wall of netherrack, with Minecraft's own nether ores on the right to compare.
			BlockPos corner = feet.offset(-2, 1, -4);
			server.runCommand("fill " + at(corner.offset(-2, -1, 0)) + " " + at(corner.offset(6, 2, 0)) + " minecraft:netherrack");
			server.runCommand("setblock " + at(corner.offset(4, 1, 0)) + " minecraft:nether_gold_ore");
			server.runCommand("setblock " + at(corner.offset(4, 0, 0)) + " minecraft:nether_quartz_ore");

			for (NetherOre ore : NetherOre.values()) {
				BlockPos pos = corner.offset(ore.ordinal() % 4, 1 - ore.ordinal() / 4, 0);
				server.runCommand("setblock " + at(pos) + " " + id(ore));
			}

			context.waitFor(client -> client.level.getBlockState(corner).is(NetherOre.REDSTONE.block()));
			context.getInput().lookAt(corner.offset(2, 0, 0));
			singleplayer.getConnection().waitForChunksRender();
			context.takeScreenshot("ores_in_world");

			for (NetherOre ore : NetherOre.values()) {
				server.runCommand("give @p " + id(ore));
				String name = context.computeOnClient(client -> new ItemStack(ore).getHoverName().getString());
				check(name.equals(NAMES.get(ore)), ore + " is called " + name);
			}

			context.runOnClient(client -> {
				CreativeModeTabs.tryRebuildTabContents(client.level.enabledFeatures(), false, client.level.registryAccess());
				CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.NATURAL_BLOCKS);

				for (NetherOre ore : NetherOre.values()) {
					check(tab.contains(new ItemStack(ore)), ore + " is missing from the creative tab");
				}
			});

			context.waitFor(client -> client.player.getInventory().contains(new ItemStack(NetherOre.TIN)));
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(InventoryScreen.class);
			pointAtSlot(context, InventoryMenu.USE_ROW_SLOT_START + NetherOre.LAPIS.ordinal());
			context.takeScreenshot("ores_in_inventory");
			context.setScreen(() -> null);

			mineOne(context, singleplayer, feet);
			smeltOne(context, singleplayer, feet);
		}
	}

	/** The marks are Minecraft's own ore textures with the stone made see-through. This fails if a new version repaints the stone. */
	private static void stoneIsHidden(ClientGameTestContext context) {
		context.runOnClient(client -> {
			Set<Integer> stone = Arrays.stream(pixels(client, "stone")).boxed().collect(Collectors.toSet());

			for (NetherOre ore : NetherOre.values()) {
				String original = ore == NetherOre.TIN ? "gold_ore" : ore.name().toLowerCase(Locale.ROOT) + "_ore";
				String ours = original + (ore == NetherOre.TIN ? "_as_tin_in_netherrack" : "_in_netherrack");
				SpriteContents marks = client.getAtlasManager().get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, block(ours))).contents();
				check(marks.name().equals(block(ours)), ore + " has no texture");
				int[] pixels = pixels(client, original);
				int hidden = 0;

				for (int i = 0; i < pixels.length; i++) {
					boolean transparent = marks.isTransparent(0, i % 16, i / 16);
					check(transparent == stone.contains(pixels[i]), ore + " is wrong at pixel " + i % 16 + ", " + i / 16);
					hidden += transparent ? 1 : 0;
				}

				check(hidden > 128, ore + " hides only " + hidden + " pixels");
			}
		});
	}

	private static int[] pixels(Minecraft client, String texture) {
		try (InputStream file = client.getResourceManager().open(block(texture).withPath(path -> "textures/" + path + ".png")); NativeImage image = NativeImage.read(file)) {
			return image.getPixels();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Identifier block(String texture) {
		return Identifier.withDefaultNamespace("block/" + texture);
	}

	/** Holds the mouse button until the ore breaks, then waits for the item to be picked up. */
	private static void mineOne(ClientGameTestContext context, TestSingleplayerContext singleplayer, BlockPos feet) {
		TestServerContext server = singleplayer.getServer();
		BlockPos ore = feet.offset(0, 1, 1);
		server.runCommand("clear @p");
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:iron_pickaxe");
		server.runCommand("setblock " + at(ore) + " " + id(NetherOre.DIAMOND));
		context.waitFor(client -> client.level.getBlockState(ore).is(NetherOre.DIAMOND.block()) && client.player.getMainHandItem().is(Items.IRON_PICKAXE));
		context.getInput().lookAt(ore);
		context.waitTick();

		context.getInput().holdKey(options -> options.keyAttack);
		context.waitTicks(10);
		context.takeScreenshot("mining_diamond");
		context.waitFor(client -> client.level.getBlockState(ore).isAir());
		context.getInput().releaseKey(options -> options.keyAttack);

		// Drops scatter, and about one in five lands out of reach.
		singleplayer.getConnection().waitForServerboundPackets();
		server.runCommand("tp @e[type=item] @p");
		context.waitFor(client -> client.player.getInventory().contains(new ItemStack(NetherOre.DIAMOND)));
		context.takeScreenshot("diamond_ore_picked_up");
	}

	/** Lapis, because one ore must become eight. */
	private static void smeltOne(ClientGameTestContext context, TestSingleplayerContext singleplayer, BlockPos feet) {
		TestServerContext server = singleplayer.getServer();
		BlockPos furnace = feet.offset(0, 1, 2);
		server.runCommand("setblock " + at(furnace) + " minecraft:furnace[facing=north]");
		server.runCommand("item replace block " + at(furnace) + " container.0 with " + id(NetherOre.LAPIS));
		server.runCommand("item replace block " + at(furnace) + " container.1 with minecraft:coal");
		context.waitFor(client -> client.level.getBlockState(furnace).is(Blocks.FURNACE));
		context.getInput().lookAt(furnace);
		context.waitTick();
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(FurnaceScreen.class);
		context.waitTicks(60);
		context.takeScreenshot("lapis_smelting");

		context.waitFor(client -> !client.player.containerMenu.getSlot(AbstractFurnaceMenu.RESULT_SLOT).getItem().isEmpty(), 300);
		ItemStack result = context.computeOnClient(client -> client.player.containerMenu.getSlot(AbstractFurnaceMenu.RESULT_SLOT).getItem().copy());
		context.takeScreenshot("lapis_smelted");
		check(result.is(Items.LAPIS_LAZULI) && result.getCount() == 8, "Expected 8 lapis lazuli, got " + result);
		context.setScreen(() -> null);
	}

	/** Moves the real mouse cursor over a slot, so its name shows. */
	private static void pointAtSlot(ClientGameTestContext context, int index) {
		double[] cursor = context.computeOnClient(client -> {
			Slot slot = client.player.containerMenu.getSlot(index);
			double scale = client.getWindow().getGuiScale();
			double left = (client.getWindow().getGuiScaledWidth() - MENU_WIDTH) / 2;
			double top = (client.getWindow().getGuiScaledHeight() - MENU_HEIGHT) / 2;
			return new double[] {(left + slot.x + 8) * scale, (top + slot.y + 8) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTick();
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
