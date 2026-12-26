package tekkit.netherores;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;

public class NetherOres implements ModInitializer {
	public static final String ID = "netherores";

	/** A creeper is 3 and TNT is 4. Much more than 10 could freeze a server once blasts chain. */
	public static final GameRule<Integer> EXPLOSION_POWER = GameRuleBuilder.forInteger(2)
			.range(1, 10)
			.category(GameRuleCategory.UPDATES)
			.buildAndRegister(id("explosion_power"));

	/** How often a removed ore looks for another to arm. 0 turns explosions off. */
	public static final GameRule<Integer> ARMING_TRIES = GameRuleBuilder.forInteger(3)
			.range(0, 100)
			.category(GameRuleCategory.UPDATES)
			.buildAndRegister(id("arming_tries"));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		for (NetherOre ore : NetherOre.values()) {
			ore.register();
			ore.generate();
		}

		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("tin_smelting"), TinSmeltingRecipe.SERIALIZER);
		// So recipe viewers on the client can show it.
		RecipeSynchronization.synchronizeRecipeSerializer(TinSmeltingRecipe.SERIALIZER);

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS)
				.register(output -> output.insertAfter(Items.NETHER_QUARTZ_ORE, NetherOre.values()));
	}
}
