package zenocompat.geckolib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import zenocompat.client.renderer.entity.state.EntityRenderState;
import zenocompat.client.renderer.entity.state.LivingEntityRenderState;
import zenocompat.geckolib.constant.dataticket.DataTicket;

/** Render states carry GeckoLib 5 ticket data without GeckoLib on the classpath. */
class RenderStateDataTest {
    private static final DataTicket<Float> PITCH = DataTicket.create("test_pitch", Float.class);

    @Test
    void ticketsAreOnePerIdAndType() {
        assertSame(PITCH, DataTicket.create("test_pitch", Float.class));
        assertNotSame(PITCH, DataTicket.create("test_pitch", Boolean.class));
        assertEquals("test_pitch", PITCH.id());
        assertEquals(Float.class, PITCH.dataType());
    }

    @Test
    void statesHoldTicketData() {
        EntityRenderState state = new LivingEntityRenderState();
        assertFalse(state.hasGeckolibData(PITCH));
        assertNull(state.getGeckolibData(PITCH));
        assertEquals(3f, state.getOrDefaultGeckolibData(PITCH, 3f));
        state.addGeckolibData(PITCH, 12f);
        assertTrue(state.hasGeckolibData(PITCH));
        assertEquals(12f, state.getOrDefaultGeckolibData(PITCH, 0f));
        java.util.function.Supplier<Float> zero = () -> 0f;
        assertEquals(12f, state.getOrDefaultGeckolibData(PITCH, zero));
        assertFalse(new EntityRenderState().hasGeckolibData(PITCH));
    }
}
