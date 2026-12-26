package tekkit.netherores;

import java.util.Comparator;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** The tin ore of another mod, if there is one. Without it, nether tin neither generates nor smelts. */
public final class Tin {
	private static final TagKey<Item> ORES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ores/tin"));
	private static final Comparator<Item> ORDER = Comparator
			.comparing(BuiltInRegistries.ITEM::getKey, Comparator.<Identifier>comparingInt(id -> id.getPath().length()).thenComparing(Comparator.naturalOrder()));

	private Tin() {
	}

	/** Item tags are ready before worlds are, so this can decide what generates. */
	public static Optional<Item> ore() {
		return choose(BuiltInRegistries.ITEM.getTagOrEmpty(ORES));
	}

	/**
	 * Always the same one: the shortest name, so tin_ore comes before deepslate_tin_ore, then the first in the alphabet.
	 * Never our own, in case a pack puts it in the tag.
	 */
	public static Optional<Item> choose(Iterable<Holder<Item>> ores) {
		Item best = null;

		for (Holder<Item> ore : ores) {
			if (ore.value() != NetherOre.TIN.asItem() && (best == null || ORDER.compare(ore.value(), best) < 0)) {
				best = ore.value();
			}
		}

		return Optional.ofNullable(best);
	}
}
