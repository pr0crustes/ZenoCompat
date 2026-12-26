package zenocompat.client;

import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;
import net.neoforged.neoforge.client.event.RegisterNamedRenderTypesEvent;
import zenocompat.ZenoCompat;

/**
 * Named render types for the {@code render_type} of a 1.21.1 model. {@value #UNLIT_TRANSLUCENT}: translucent, and as an
 * item drawn without the directional shading of 1.21.1's entity shader (the light map still applies, so quads with
 * baked light, {@code neoforge_data} on a face, glow). It is what 26.1's unlit item quads look like; a port tool
 * rule puts the emitting elements of an item model in a composite child with this type.
 */
public final class NamedRenderTypes {
    public static final String UNLIT_TRANSLUCENT = "zenocompat:unlit_translucent";

    private NamedRenderTypes() {}

    @EventBusSubscriber(modid = ZenoCompat.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registrar {
        private Registrar() {}

        @SubscribeEvent
        public static void onRegister(RegisterNamedRenderTypesEvent event) {
            event.register(ZenoCompat.id("unlit_translucent"), RenderType.translucent(), NeoForgeRenderTypes.ITEM_UNLIT_TRANSLUCENT.get());
        }
    }
}
