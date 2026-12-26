package zenocompat.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** Value IO over a tag: what a block entity or entity saves comes back. */
class ValueIOTest {
    @Test
    void roundTrip() {
        CompoundTag tag = new CompoundTag();
        ValueOutput out = TagValueIO.output(tag, RegistryAccess.EMPTY);
        out.putInt("energy", 1200);
        out.putString("mode", "pulse");
        out.putBoolean("on", true);
        out.store("ratio", Codec.DOUBLE, 0.25);
        out.child("tank").putLong("amount", 9000L);
        var list = out.list("names", Codec.STRING);
        list.add("a");
        list.add("b");

        ValueInput in = TagValueIO.input(tag, RegistryAccess.EMPTY);
        assertEquals(1200, in.getIntOr("energy", 0));
        assertEquals("pulse", in.getStringOr("mode", ""));
        assertTrue(in.getBooleanOr("on", false));
        assertEquals(0.25, in.read("ratio", Codec.DOUBLE).orElseThrow());
        assertEquals(9000L, in.childOrEmpty("tank").getLongOr("amount", 0));
        assertEquals(List.of("a", "b"), in.listOrEmpty("names", Codec.STRING).stream().toList());
        assertEquals(7, in.getIntOr("missing", 7));
        assertTrue(in.childOrEmpty("missing").getInt("x").isEmpty());
    }
}
