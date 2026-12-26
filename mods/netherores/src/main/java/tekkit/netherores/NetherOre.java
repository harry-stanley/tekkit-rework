package tekkit.netherores;

import java.util.Locale;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** The eight ores. Pickaxe levels, drops and smelting are data files. */
public enum NetherOre implements ItemLike {
	COAL, DIAMOND, GOLD, IRON, LAPIS, REDSTONE, COPPER, TIN;

	private static final float HARDNESS = 5.0F;
	private static final float BLAST_RESISTANCE = 0.6F;

	private final ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, NetherOres.id("nether_" + name().toLowerCase(Locale.ROOT) + "_ore"));
	private final Block block = new NetherOreBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.NETHER)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(HARDNESS, BLAST_RESISTANCE)
			.sound(BlockSoundSets.STONE)
			.setId(key));
	private final Item item = new BlockItem(block, new Item.Properties()
			.useBlockDescriptionPrefix()
			.setId(ResourceKey.create(Registries.ITEM, key.identifier())));

	public Block block() {
		return block;
	}

	@Override
	public Item asItem() {
		return item;
	}

	void register() {
		Registry.register(BuiltInRegistries.BLOCK, key, block);
		Registry.register(BuiltInRegistries.ITEM, key.identifier(), item);
	}
}
