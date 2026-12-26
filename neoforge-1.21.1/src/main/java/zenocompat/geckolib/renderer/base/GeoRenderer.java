package zenocompat.geckolib.renderer.base;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;

/**
 * GeckoLib 5's renderer hooks that take a render state, over a GeckoLib 4 renderer. Implemented by
 * {@link zenocompat.geckolib.renderer.GeoEntityRenderer}; layers ({@link zenocompat.geckolib.renderer.layer.GeoRenderLayer})
 * take one.
 *
 * <p>GeckoLib 4 renders from the animatable, so the library keeps the state of the pass being drawn
 * ({@link #currentRenderState}) for the hooks GeckoLib 4 calls without one.
 *
 * @param <T> the animatable
 * @param <O> the related object (Void for entities)
 * @param <R> the render state
 */
public interface GeoRenderer<T extends GeoAnimatable, O, R extends GeoRenderState> extends software.bernie.geckolib.renderer.GeoRenderer<T> {
    /** Tint of the model, ARGB. */
    int getRenderColor(T animatable, @Nullable O relatedObject, float partialTick);

    /** The render type of the model, or null to draw nothing (animations still run). */
    @Nullable RenderType getRenderType(R renderState, ResourceLocation texture);

    /** Adds this renderer's data to the state of the frame (after the default extraction). */
    void addRenderData(T animatable, @Nullable O relatedObject, R renderState, float partialTick);

    /** Library addition: the state of the pass being drawn, or null outside a pass. */
    @Nullable R currentRenderState();
}
