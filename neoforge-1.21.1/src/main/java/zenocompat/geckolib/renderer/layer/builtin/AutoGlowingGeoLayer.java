package zenocompat.geckolib.renderer.layer.builtin;

import software.bernie.geckolib.animatable.GeoAnimatable;
import zenocompat.geckolib.renderer.base.GeoRenderState;
import zenocompat.geckolib.renderer.base.GeoRenderer;
import zenocompat.geckolib.renderer.layer.GeoRenderLayer;

/**
 * GeckoLib 5's emissive layer ({@code <texture>_glowmask.png}), drawn by GeckoLib 4's {@code AutoGlowingGeoLayer}.
 * GeckoLib 4 draws the mask full bright with its own emissive render type; GeckoLib 5's lighting and z-offset hooks
 * ({@code shouldRespectWorldLighting}, {@code shouldAddZOffset}, {@code getBrightness}) are not offered.
 */
public class AutoGlowingGeoLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends GeoRenderLayer<T, O, R> {
    public AutoGlowingGeoLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer, new software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer<>(renderer));
    }
}
