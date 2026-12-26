package zenocompat;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.crafting.CompoundIngredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.crafting.CompoundFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Recipe JSON in the 26.1 shape on 1.21.1. Since 1.21.2 an ingredient is an id, a {@code #tag} or a list of ids
 * ({@code "minecraft:water"}); 1.21.1 wants objects ({@code {"fluid": "minecraft:water"}}). Both are accepted here, so
 * the data files stay the same on every version.
 */
public final class RecipeCodecs {
    private RecipeCodecs() {}

    private static final Codec<List<String>> IDS = Codec.either(Codec.STRING, Codec.STRING.listOf())
            .xmap(e -> e.map(List::of, l -> l), l -> l.size() == 1 ? Either.left(l.get(0)) : Either.right(l));

    public static final Codec<Ingredient> INGREDIENT = Codec.either(IDS, Ingredient.CODEC).xmap(
            e -> e.map(RecipeCodecs::items, i -> i), Either::right);

    public static final Codec<FluidIngredient> FLUID_INGREDIENT = Codec.either(IDS, FluidIngredient.CODEC).xmap(
            e -> e.map(RecipeCodecs::fluids, i -> i), Either::right);

    public static final Codec<SizedIngredient> SIZED_INGREDIENT = RecordCodecBuilder.create(i -> i.group(
            INGREDIENT.fieldOf("ingredient").forGetter(SizedIngredient::ingredient),
            Codec.INT.optionalFieldOf("count", 1).forGetter(SizedIngredient::count)
    ).apply(i, SizedIngredient::new));

    public static final Codec<SizedFluidIngredient> SIZED_FLUID_INGREDIENT = RecordCodecBuilder.create(i -> i.group(
            FLUID_INGREDIENT.fieldOf("ingredient").forGetter(SizedFluidIngredient::ingredient),
            Codec.INT.optionalFieldOf("amount", FluidType.BUCKET_VOLUME).forGetter(SizedFluidIngredient::amount)
    ).apply(i, SizedFluidIngredient::new));

    private static Ingredient items(List<String> ids) {
        List<Ingredient> parts = new ArrayList<>();
        for (String id : ids) {
            if (id.startsWith("#")) {
                parts.add(Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.parse(id.substring(1)))));
            } else {
                Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id))
                        .orElseThrow(() -> new IllegalArgumentException("unknown item " + id));
                parts.add(Ingredient.of(item));
            }
        }
        return parts.size() == 1 ? parts.get(0) : CompoundIngredient.of(parts.toArray(Ingredient[]::new));
    }

    private static FluidIngredient fluids(List<String> ids) {
        List<FluidIngredient> parts = new ArrayList<>();
        for (String id : ids) {
            if (id.startsWith("#")) {
                parts.add(FluidIngredient.tag(TagKey.create(Registries.FLUID, ResourceLocation.parse(id.substring(1)))));
            } else {
                Fluid fluid = BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(id))
                        .orElseThrow(() -> new IllegalArgumentException("unknown fluid " + id));
                parts.add(FluidIngredient.single(fluid));
            }
        }
        return parts.size() == 1 ? parts.get(0) : CompoundFluidIngredient.of(parts.toArray(FluidIngredient[]::new));
    }

}
