package zenocompat.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.feature.ModelFeatureRenderer;
import zenocompat.client.renderer.state.level.CameraRenderState;

/**
 * The part of 26.1's {@code OrderedSubmitNodeCollector} that 1.21.1 can draw: text, name tags, model parts and custom
 * geometry. 26.1 queues these submits and draws them later, sorted by render type; here they are written straight into
 * the frame's {@link net.minecraft.client.renderer.MultiBufferSource}, which batches by render type in the same way.
 * Submits that need 26.1-only types (block state model parts, baked item quads, particle groups, shadows, leashes,
 * moving blocks) are not offered.
 */
public interface OrderedSubmitNodeCollector {
    void submitNameTag(PoseStack poseStack, @Nullable Vec3 nameTagAttachment, int offset, Component name, boolean seeThrough,
                       int lightCoords, double distanceToCameraSq, CameraRenderState camera);

    /** {@code outlineColor} (26.1's entity outline for glowing entities) is ignored. */
    void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence string, boolean dropShadow,
                    Font.DisplayMode displayMode, int lightCoords, int color, int backgroundColor, int outlineColor);

    default void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int lightCoords, int overlayCoords,
                                 @Nullable TextureAtlasSprite sprite) {
        submitModelPart(modelPart, poseStack, renderType, lightCoords, overlayCoords, sprite, false, false, -1, null, 0);
    }

    default void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int lightCoords, int overlayCoords,
                                 @Nullable TextureAtlasSprite sprite, int tintedColor,
                                 ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        submitModelPart(modelPart, poseStack, renderType, lightCoords, overlayCoords, sprite, false, false, tintedColor, crumblingOverlay, 0);
    }

    default void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int lightCoords, int overlayCoords,
                                 @Nullable TextureAtlasSprite sprite, boolean sheeted, boolean hasFoil) {
        submitModelPart(modelPart, poseStack, renderType, lightCoords, overlayCoords, sprite, sheeted, hasFoil, -1, null, 0);
    }

    /**
     * {@code crumblingOverlay} and {@code outlineColor} are ignored: 1.21.1 draws the crumbling overlay by rendering the
     * block entity again into a crumbling buffer, and entity outlines through its own outline buffer source.
     */
    void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int lightCoords, int overlayCoords,
                         @Nullable TextureAtlasSprite sprite, boolean sheeted, boolean hasFoil, int tintedColor,
                         ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay, int outlineColor);

    void submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer customGeometryRenderer);
}
