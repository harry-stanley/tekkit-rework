package tekkit.netherores;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/** Smelts into whatever tin ore another mod supplies. Which one is only known after recipes have loaded. */
public class TinSmeltingRecipe extends SmeltingRecipe {
	/** The result while there is no tin. The recipe matches nothing then. */
	private static final ItemStackTemplate NONE = new ItemStackTemplate(NetherOre.TIN.asItem());

	private static final MapCodec<SmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> ((TinSmeltingRecipe) recipe).commonInfo),
			AbstractCookingRecipe.CookingBookInfo.MAP_CODEC.forGetter(recipe -> ((TinSmeltingRecipe) recipe).bookInfo),
			Ingredient.CODEC.fieldOf("ingredient").forGetter(SingleItemRecipe::input),
			Codec.INT.fieldOf("cookingtime").forGetter(AbstractCookingRecipe::cookingTime)
	).apply(instance, (common, book, ingredient, time) -> new TinSmeltingRecipe(common, book, ingredient, NONE, 0, time)));
	private static final StreamCodec<RegistryFriendlyByteBuf, SmeltingRecipe> STREAM_CODEC = cookingStreamCodec(TinSmeltingRecipe::new);

	public static final RecipeSerializer<SmeltingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	private TinSmeltingRecipe(Recipe.CommonInfo common, CookingBookInfo book, Ingredient ingredient, ItemStackTemplate result, float experience, int time) {
		super(common, book, ingredient, result, experience, time);
	}

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return Tin.ore().isPresent() && super.matches(input, level);
	}

	@Override
	protected ItemStackTemplate result() {
		return Tin.ore().map(ItemStackTemplate::new).orElse(super.result());
	}

	@Override
	public List<RecipeDisplay> display() {
		return Tin.ore().isPresent() ? super.display() : List.of();
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input) {
		return result().create();
	}

	@Override
	public RecipeSerializer<SmeltingRecipe> getSerializer() {
		return SERIALIZER;
	}
}
