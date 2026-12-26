package zenocompat.geckolib.renderer.base;

import com.mojang.blaze3d.vertex.PoseStack;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.state.level.CameraRenderState;
import zenocompat.geckolib.constant.dataticket.DataTicket;

/**
 * GeckoLib 5's view of one render pass: renderer, state, pose and lighting. The library builds one where GeckoLib 4
 * calls the matching hook (see {@link zenocompat.geckolib.renderer.GeoEntityRenderer}).
 *
 * <p>Differences from GeckoLib 5: no baked model, per-bone render tasks, bone updaters, position listeners or
 * matrix captures ({@code addPerBoneRender}, {@code addBoneUpdater}, {@code addBonePositionListener},
 * {@code renderPosed}, {@code getPreRenderMatrixState}...). GeckoLib 4 draws at once: use its own
 * {@code GeoRenderer} hooks (patch or override) for those.
 *
 * @param <R> the render state
 */
public class RenderPassInfo<R extends GeoRenderState> {
    private final GeoRenderer<?, ?, R> renderer;
    private final R renderState;
    private final PoseStack poseStack;
    private final int packedLight;
    private final int packedOverlay;
    private final int renderColor;
    private final boolean willRender;
    private @Nullable CameraRenderState cameraState;

    /** Built by the library's renderers. */
    public RenderPassInfo(GeoRenderer<?, ?, R> renderer, R renderState, PoseStack poseStack, int packedLight, int packedOverlay,
                          int renderColor, boolean willRender) {
        this.renderer = renderer;
        this.renderState = renderState;
        this.poseStack = poseStack;
        this.packedLight = packedLight;
        this.packedOverlay = packedOverlay;
        this.renderColor = renderColor;
        this.willRender = willRender;
    }

    public GeoRenderer<?, ?, R> renderer() {
        return renderer;
    }

    public R renderState() {
        return renderState;
    }

    public PoseStack poseStack() {
        return poseStack;
    }

    /** The main camera's state ({@link CameraRenderState#current()}), made when first asked for. */
    public CameraRenderState cameraState() {
        if (cameraState == null) cameraState = CameraRenderState.current();
        return cameraState;
    }

    public int packedLight() {
        return packedLight;
    }

    public int packedOverlay() {
        return packedOverlay;
    }

    public int renderColor() {
        return renderColor;
    }

    public boolean willRender() {
        return willRender;
    }

    public <D> @Nullable D getGeckolibData(DataTicket<D> dataTicket) {
        return renderState.getGeckolibData(dataTicket);
    }

    public <D> @Nullable D getOrDefaultGeckolibData(DataTicket<D> dataTicket, @Nullable D fallback) {
        return renderState.getOrDefaultGeckolibData(dataTicket, fallback);
    }
}
