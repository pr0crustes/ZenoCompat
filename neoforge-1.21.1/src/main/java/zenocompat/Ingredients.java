package zenocompat;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.TagFluidIngredient;

/** Ingredient questions whose API changed after 1.21.1 (26.1: holder sets and streams). */
public final class Ingredients {
    private Ingredients() {}

    // ---- 26.1's Ingredient.of and FluidIngredient.of factories (holder sets instead of tag keys)

    public static Ingredient of(ItemLike item) {
        return Ingredient.of(item);
    }

    public static Ingredient of(ItemLike... items) {
        return Ingredient.of(items);
    }

    public static Ingredient of(Stream<? extends ItemLike> items) {
        return Ingredient.of(items.toArray(ItemLike[]::new));
    }

    /** A named set (a tag) stays a tag ingredient; a direct set lists its items. */
    public static Ingredient of(HolderSet<Item> items) {
        if (items instanceof HolderSet.Named<Item> named) return Ingredient.of(named.key());
        return Ingredient.of(items.stream().map(h -> (ItemLike) h.value()).toArray(ItemLike[]::new));
    }

    public static FluidIngredient fluidOf(FluidStack... fluids) {
        return FluidIngredient.of(fluids);
    }

    public static FluidIngredient fluidOf(Fluid... fluids) {
        return FluidIngredient.of(fluids);
    }

    public static FluidIngredient fluidOf(Stream<Fluid> fluids) {
        return FluidIngredient.of(fluids.toArray(Fluid[]::new));
    }

    public static FluidIngredient fluidOf(HolderSet<Fluid> fluids) {
        if (fluids instanceof HolderSet.Named<Fluid> named) return FluidIngredient.tag(named.key());
        return FluidIngredient.of(fluids.stream().map(h -> h.value()).toArray(Fluid[]::new));
    }

    /** True when the ingredient matches no item (a tag nobody fills). Needs bound tags. */
    public static boolean matchesNothing(Ingredient ingredient) {
        return ingredient.hasNoItems();
    }

    public static boolean matchesNothing(FluidIngredient ingredient) {
        return ingredient.hasNoFluids();
    }

    /** The tag id ({@code #ns:path}) when the ingredient is one tag, else its text. */
    public static String describe(Ingredient ingredient) {
        if (ingredient.getCustomIngredient() != null) return ingredient.toString();   // a custom ingredient has no values
        Ingredient.Value[] values = ingredient.getValues();
        if (values.length == 1 && values[0] instanceof Ingredient.TagValue tag) return "#" + tag.tag().location();
        return ingredient.toString();
    }

    public static String describe(FluidIngredient ingredient) {
        return ingredient instanceof TagFluidIngredient tag ? "#" + tag.tag().location() : ingredient.toString();
    }

    // ---- 26.1's Ingredient.items() and FluidIngredient.fluids(): the matching content as registry holders

    /** The distinct items the ingredient matches (tags and custom ingredients resolved, so tags must be bound). */
    @SuppressWarnings("deprecation")
    public static Stream<Holder<Item>> items(Ingredient ingredient) {
        // An empty tag lists as one placeholder barrier named "Empty Tag: ..." on 1.21.1; 26.1 lists nothing.
        return Arrays.stream(ingredient.getItems()).filter(stack -> !isEmptyTagPlaceholder(stack)).map(ItemStack::getItem).distinct()
                .map(Item::builtInRegistryHolder);
    }

    /** The distinct fluids the ingredient matches. */
    @SuppressWarnings("deprecation")
    public static List<Holder<Fluid>> fluids(FluidIngredient ingredient) {
        return Arrays.stream(ingredient.getStacks()).map(FluidStack::getFluid).distinct().<Holder<Fluid>>map(Fluid::builtInRegistryHolder).toList();
    }

    private static boolean isEmptyTagPlaceholder(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.BARRIER) && stack.getHoverName().getString().startsWith("Empty Tag: ");
    }
}
