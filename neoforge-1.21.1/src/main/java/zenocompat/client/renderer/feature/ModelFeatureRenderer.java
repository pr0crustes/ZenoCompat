package zenocompat.client.renderer.feature;

import com.mojang.blaze3d.vertex.PoseStack;

/** Holder of 26.1's {@code ModelFeatureRenderer.CrumblingOverlay}; the feature renderer itself has no 1.21.1 counterpart. */
public final class ModelFeatureRenderer {
    private ModelFeatureRenderer() {}

    /**
     * A block's breaking progress. 1.21.1 never hands one to a block entity renderer: it draws the crumbling overlay by
     * rendering the block entity a second time into a crumbling buffer, so renderers receive {@code null}.
     */
    public record CrumblingOverlay(int progress, PoseStack.Pose cameraPose) {}
}
