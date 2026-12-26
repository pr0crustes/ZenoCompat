package zenocompat.saveddata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** A saved data codec may encode any tag on 26.1 (it is stored under {@code data}); on 1.21.1 a list is wrapped. */
class ZSavedDataTest {
    static final class Numbers extends ZSavedData {
        final List<Long> values = new ArrayList<>();
    }

    private static final Codec<Numbers> LIST = Codec.LONG.listOf().xmap(list -> {
        Numbers numbers = new Numbers();
        numbers.values.addAll(list);
        return numbers;
    }, numbers -> List.copyOf(numbers.values));
    private static final SavedDataType<Numbers> TYPE = new SavedDataType<>(ResourceLocation.fromNamespaceAndPath("test", "numbers"), Numbers::new, LIST);

    private static final HolderLookup.Provider REGISTRIES = HolderLookup.Provider.create(Stream.empty());

    @Test
    void aListCodecRoundTrips() {
        Numbers numbers = ZSavedData.bind(new Numbers(), TYPE);
        numbers.values.addAll(List.of(5L, -7L, 1L << 40));
        CompoundTag saved = numbers.save(new CompoundTag(), REGISTRIES);
        assertTrue(saved.contains(ZSavedData.WRAPPED));
        assertEquals(numbers.values, ZSavedData.decode(TYPE, saved, REGISTRIES).values);
    }
}
