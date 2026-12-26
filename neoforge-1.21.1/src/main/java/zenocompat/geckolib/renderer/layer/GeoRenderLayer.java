package zenocompat.geckolib.renderer.layer;

import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import zenocompat.geckolib.renderer.base.GeoRenderState;
import zenocompat.geckolib.renderer.base.GeoRenderer;

/**
 * GeckoLib 5's render layer, as a holder of the GeckoLib 4 layer that draws it. {@code withRenderLayer} on
 * {@link zenocompat.geckolib.renderer.GeoEntityRenderer} adds {@link #geckolibLayer()} to the GeckoLib 4 renderer and
 * calls {@link #addRenderData} while the state is extracted.
 *
 * <p>Differences from GeckoLib 5: drawing is GeckoLib 4's ({@code render}, {@code renderForBone} of the held layer);
 * GeckoLib 5's {@code preRender}, {@code submitRenderTask} and {@code addPerBoneRender} are not offered. Built-in
 * layers in this package wrap their GeckoLib 4 counterparts.
 *
 * @param <T> the animatable
 * @param <O> the related object (Void for entities)
 * @param <R> the render state
 */
public abstract class GeoRenderLayer<T extends GeoAnimatable, O, R extends GeoRenderState> {
    protected final GeoRenderer<T, O, R> renderer;
    private final software.bernie.geckolib.renderer.layer.GeoRenderLayer<T> layer;

    protected GeoRenderLayer(GeoRenderer<T, O, R> renderer, software.bernie.geckolib.renderer.layer.GeoRenderLayer<T> layer) {
        this.renderer = renderer;
        this.layer = layer;
    }

    public GeoRenderer<T, O, R> getRenderer() {
        return renderer;
    }

    /** Library addition: the GeckoLib 4 layer that draws this one. */
    public software.bernie.geckolib.renderer.layer.GeoRenderLayer<T> geckolibLayer() {
        return layer;
    }

    /** Adds this layer's data to the state of the frame. */
    public void addRenderData(T animatable, @Nullable O relatedObject, R renderState, float partialTick) {}
}
