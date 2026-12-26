package tekkit.smoke.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import tekkit.smoke.SmokeMod;

/** Plays the real client: look at the box, open it, move an item out of it with the mouse, and take screenshots. */
@SuppressWarnings("UnstableApiUsage")
public class BoxClientGameTest implements FabricClientGameTest {
	private static final int MENU_WIDTH = 176;
	private static final int MENU_HEIGHT = 166;
	private static final int FIRST_PLAYER_SLOT = 9;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			BlockPos box = context.computeOnClient(client -> BlockPos.containing(client.player.position()).east(2).above());
			String at = "%d %d %d".formatted(box.getX(), box.getY(), box.getZ());

			singleplayer.getServer().runCommand("setblock " + at + " tekkit_smoke:box");
			singleplayer.getServer().runCommand("item replace block " + at + " container.0 with minecraft:diamond");
			context.waitFor(client -> client.level.getBlockState(box).is(SmokeMod.BOX));
			context.getInput().lookAt(box);
			singleplayer.getConnection().waitForChunksRender();
			context.takeScreenshot("box_in_world");

			context.getInput().pressKey(options -> options.keyUse);
			context.waitForScreen(DispenserScreen.class);
			context.waitFor(client -> client.player.containerMenu.getSlot(0).getItem().is(Items.DIAMOND));
			context.takeScreenshot("box_open");

			clickSlot(context, 0);
			context.waitFor(client -> client.player.containerMenu.getCarried().is(Items.DIAMOND));
			clickSlot(context, FIRST_PLAYER_SLOT);
			context.waitFor(client -> client.player.containerMenu.getCarried().isEmpty());
			singleplayer.getConnection().waitForServerboundPackets();
			context.takeScreenshot("diamond_moved_to_inventory");

			boolean moved = singleplayer.getServer().computeOnServer(server -> {
				var menu = singleplayer.getConnection().getServerPlayer().containerMenu;
				return menu.getSlot(0).getItem().isEmpty() && menu.getSlot(FIRST_PLAYER_SLOT).getItem().is(Items.DIAMOND);
			});

			if (!moved) {
				throw new AssertionError("Expected the server to have moved the diamond from the box to the player");
			}

			context.setScreen(() -> null);
		}
	}

	/** Moves the real mouse cursor over a slot and clicks it. */
	private static void clickSlot(ClientGameTestContext context, int index) {
		double[] cursor = context.computeOnClient(client -> {
			Slot slot = client.player.containerMenu.getSlot(index);
			double scale = client.getWindow().getGuiScale();
			double left = (client.getWindow().getGuiScaledWidth() - MENU_WIDTH) / 2;
			double top = (client.getWindow().getGuiScaledHeight() - MENU_HEIGHT) / 2;
			return new double[] {(left + slot.x + 8) * scale, (top + slot.y + 8) * scale};
		});
		context.getInput().setCursorPos(cursor[0], cursor[1]);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}
}
