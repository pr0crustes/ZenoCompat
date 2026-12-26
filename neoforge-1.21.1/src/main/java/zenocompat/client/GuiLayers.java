package zenocompat.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * Registers HUD layers drawn with a {@link GuiGraphicsExtractor}, as 26.1's {@code RegisterGuiLayersEvent} takes them.
 * The target rules turn {@code event.registerAbove(...)} and its siblings into calls here.
 */
public final class GuiLayers {
    private GuiLayers() {}

    /** 26.1's HUD layer: draws with the extractor. */
    @FunctionalInterface
    public interface Layer {
        void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    }

    public static void registerAbove(RegisterGuiLayersEvent event, ResourceLocation other, ResourceLocation id, Layer layer) {
        event.registerAbove(other, id, (graphics, delta) -> layer.render(GuiGraphicsExtractor.of(graphics), delta));
    }

    public static void registerBelow(RegisterGuiLayersEvent event, ResourceLocation other, ResourceLocation id, Layer layer) {
        event.registerBelow(other, id, (graphics, delta) -> layer.render(GuiGraphicsExtractor.of(graphics), delta));
    }

    public static void registerAboveAll(RegisterGuiLayersEvent event, ResourceLocation id, Layer layer) {
        event.registerAboveAll(id, (graphics, delta) -> layer.render(GuiGraphicsExtractor.of(graphics), delta));
    }

    public static void registerBelowAll(RegisterGuiLayersEvent event, ResourceLocation id, Layer layer) {
        event.registerBelowAll(id, (graphics, delta) -> layer.render(GuiGraphicsExtractor.of(graphics), delta));
    }
}
