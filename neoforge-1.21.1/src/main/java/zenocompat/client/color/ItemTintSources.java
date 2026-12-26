package zenocompat.client.color;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import org.jspecify.annotations.Nullable;

/** The item tint source types: 26.1's {@code constant}, {@code custom_model_data} and {@code dye}, and the mods' own. */
public final class ItemTintSources {
    private static final Map<ResourceLocation, MapCodec<? extends ItemTintSource>> TYPES = new HashMap<>();

    /** A color as an int or a (possibly unsigned) long, as 26.1's data writes it. */
    private static final Codec<Integer> COLOR = Codec.either(Codec.INT, Codec.LONG)
            .xmap(either -> either.map(v -> v, v -> (int) (long) v), Either::left);

    static {
        TYPES.put(ResourceLocation.withDefaultNamespace("constant"), Constant.MAP_CODEC);
        TYPES.put(ResourceLocation.withDefaultNamespace("custom_model_data"), CustomModel.MAP_CODEC);
        TYPES.put(ResourceLocation.withDefaultNamespace("dye"), Dye.MAP_CODEC);
    }

    private ItemTintSources() {}

    /** Reads {@code {"type": id, ...}}; a type nobody registered gives an error result. */
    public static DataResult<ItemTintSource> parse(JsonElement json) {
        if (!json.isJsonObject() || !json.getAsJsonObject().has("type")) return DataResult.error(() -> "tint source without a type");
        ResourceLocation id = ResourceLocation.tryParse(json.getAsJsonObject().get("type").getAsString());
        MapCodec<? extends ItemTintSource> codec = id == null ? null : TYPES.get(id);
        if (codec == null) return DataResult.error(() -> "unknown tint source type " + json.getAsJsonObject().get("type"));
        return codec.codec().parse(JsonOps.INSTANCE, json).map(source -> (ItemTintSource) source);
    }

    static void register(ResourceLocation id, MapCodec<? extends ItemTintSource> codec) {
        TYPES.put(id, codec);
    }

    static boolean isKnown(ResourceLocation id) {
        return TYPES.containsKey(id);
    }

    private static int opaque(int color) {
        return 0xFF000000 | color;
    }

    /** A fixed color. */
    public record Constant(int value) implements ItemTintSource {
        public static final MapCodec<Constant> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                COLOR.fieldOf("value").forGetter(Constant::value)).apply(i, v -> new Constant(opaque(v))));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return value;
        }

        @Override
        public MapCodec<Constant> type() {
            return MAP_CODEC;
        }
    }

    /**
     * The color kept in the stack's custom model data. 1.21.1's custom model data is one integer: the port keeps a
     * color there (26.1's first color), so only index 0 is read.
     */
    public record CustomModel(int index, int fallback) implements ItemTintSource {
        public static final MapCodec<CustomModel> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("index", 0).forGetter(CustomModel::index),
                COLOR.fieldOf("default").forGetter(CustomModel::fallback)).apply(i, CustomModel::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
            return opaque(data != null && index == 0 ? data.value() : fallback);
        }

        @Override
        public MapCodec<CustomModel> type() {
            return MAP_CODEC;
        }
    }

    /** The dyed color of the stack. */
    public record Dye(int fallback) implements ItemTintSource {
        public static final MapCodec<Dye> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                COLOR.optionalFieldOf("default", 0).forGetter(Dye::fallback)).apply(i, Dye::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            DyedItemColor color = stack.get(DataComponents.DYED_COLOR);
            return opaque(color != null ? color.rgb() : fallback);
        }

        @Override
        public MapCodec<Dye> type() {
            return MAP_CODEC;
        }
    }
}
