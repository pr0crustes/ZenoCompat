package zenocompat.client;

import net.minecraft.client.Camera;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import zenocompat.ZenoCompat;

/**
 * 26.1's fog data over 1.21.1's {@link ViewportEvent.RenderFog}: {@link #of(ViewportEvent.RenderFog)} gives a mutable
 * view of the event's distances. Once a handler has asked for it, the library's last listener writes the values back
 * and cancels the event (1.21.1 ignores a fog change from an event that is not cancelled).
 * <p>
 * {@code environmentalStart}/{@code environmentalEnd} are the near and far plane distances. {@code skyEnd},
 * {@code cloudEnd}, {@code renderDistanceStart}/{@code renderDistanceEnd} are kept for the callers but 1.21.1 has no
 * separate fog for them.
 */
public final class FogData {
    private static FogData pending;

    public float environmentalStart;
    public float environmentalEnd;
    public float renderDistanceStart;
    public float renderDistanceEnd;
    public float skyEnd;
    public float cloudEnd;
    private final ViewportEvent.RenderFog event;
    private final float startAtCreation;
    private final float endAtCreation;

    private FogData(ViewportEvent.RenderFog event) {
        this.event = event;
        this.environmentalStart = this.renderDistanceStart = startAtCreation = event.getNearPlaneDistance();
        this.environmentalEnd = this.renderDistanceEnd = this.skyEnd = this.cloudEnd = endAtCreation = event.getFarPlaneDistance();
    }

    public static FogData of(ViewportEvent.RenderFog event) {
        if (pending == null || pending.event != event) pending = new FogData(event);
        return pending;
    }

    public Camera camera() {
        return event.getCamera();
    }

    /** The library's last listener on the main bus. */
    @EventBusSubscriber(modid = ZenoCompat.MODID, value = Dist.CLIENT)
    public static final class Applier {
        private Applier() {}

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onRenderFog(ViewportEvent.RenderFog event) {
            apply(event);
        }
    }

    private static void apply(ViewportEvent.RenderFog event) {
        FogData data = pending;
        pending = null;
        if (data == null || data.event != event) return;
        if (data.environmentalStart == data.startAtCreation && data.environmentalEnd == data.endAtCreation) return;
        event.setNearPlaneDistance(data.environmentalStart);
        event.setFarPlaneDistance(data.environmentalEnd);
        event.setCanceled(true);
    }
}
