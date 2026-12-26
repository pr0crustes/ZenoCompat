package zenocompat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Locale;

/** Codecs 26.1 has and 1.21.1 lacks. */
public final class ZCodecs {
    private ZCodecs() {}

    /** An opaque RGB color: {@code "#RRGGBB"} or an int (26.1 {@code ExtraCodecs.STRING_RGB_COLOR}). */
    public static final Codec<Integer> STRING_RGB_COLOR = Codec.withAlternative(Codec.STRING.comapFlatMap(s -> {
        if (!s.startsWith("#") || s.length() != 7) return DataResult.error(() -> "Not a #RRGGBB color: " + s);
        try {
            return DataResult.success(0xFF000000 | Integer.parseInt(s.substring(1), 16));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Not a #RRGGBB color: " + s);
        }
    }, c -> String.format(Locale.ROOT, "#%06X", c & 0xFFFFFF)), Codec.INT.xmap(c -> 0xFF000000 | c, c -> c & 0xFFFFFF));

    /** A position or vector as three doubles (26.1 {@code Vec3.STREAM_CODEC}). */
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, net.minecraft.world.phys.Vec3> VEC3_STREAM =
            net.minecraft.network.codec.StreamCodec.composite(
                    net.minecraft.network.codec.ByteBufCodecs.DOUBLE, net.minecraft.world.phys.Vec3::x,
                    net.minecraft.network.codec.ByteBufCodecs.DOUBLE, net.minecraft.world.phys.Vec3::y,
                    net.minecraft.network.codec.ByteBufCodecs.DOUBLE, net.minecraft.world.phys.Vec3::z,
                    net.minecraft.world.phys.Vec3::new);
}
