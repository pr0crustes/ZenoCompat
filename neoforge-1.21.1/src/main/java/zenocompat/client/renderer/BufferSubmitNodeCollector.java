package zenocompat.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.feature.ModelFeatureRenderer;
import zenocompat.client.renderer.state.level.CameraRenderState;

/** The {@link SubmitNodeCollector} of 1.21.1: every submit is drawn at once into a {@link MultiBufferSource}. */
public final class BufferSubmitNodeCollector implements SubmitNodeCollector {
    private final MultiBufferSource buffers;

    public BufferSubmitNodeCollector(MultiBufferSource buffers) {
        this.buffers = buffers;
    }

    /** The buffer source the submits are written into. */
    public MultiBufferSource bufferSource() {
        return buffers;
    }

    /** The buffer source behind a collector made by this library. */
    public static MultiBufferSource bufferSource(SubmitNodeCollector collector) {
        if (collector instanceof BufferSubmitNodeCollector buffered) return buffered.buffers;
        throw new IllegalArgumentException("Not a ZenoCompat collector: " + collector);
    }

    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return this;
    }

    @Override
    public void submitNameTag(PoseStack poseStack, @Nullable Vec3 nameTagAttachment, int offset, Component name, boolean seeThrough,
                              int lightCoords, double distanceToCameraSq, CameraRenderState camera) {
        if (nameTagAttachment == null) return;
        Font font = Minecraft.getInstance().font;
        poseStack.pushPose();
        poseStack.translate(nameTagAttachment.x, nameTagAttachment.y + 0.5, nameTagAttachment.z);
        poseStack.mulPose(camera.orientation);
        poseStack.scale(0.025F, -0.025F, 0.025F);
        Matrix4f matrix = poseStack.last().pose();
        int background = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
        float x = -font.width(name) / 2.0F;
        font.drawInBatch(name, x, offset, 0x20FFFFFF, false, matrix, buffers,
                seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL, background, lightCoords);
        if (seeThrough) font.drawInBatch(name, x, offset, -1, false, matrix, buffers, Font.DisplayMode.NORMAL, 0, lightCoords);
        poseStack.popPose();
    }

    @Override
    public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence string, boolean dropShadow,
                           Font.DisplayMode displayMode, int lightCoords, int color, int backgroundColor, int outlineColor) {
        Minecraft.getInstance().font.drawInBatch(string, x, y, color, dropShadow, poseStack.last().pose(), buffers, displayMode,
                backgroundColor, lightCoords);
    }

    @Override
    public void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int lightCoords, int overlayCoords,
                                @Nullable TextureAtlasSprite sprite, boolean sheeted, boolean hasFoil, int tintedColor,
                                ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay, int outlineColor) {
        VertexConsumer buffer = hasFoil ? ItemRenderer.getFoilBuffer(buffers, renderType, !sheeted, true) : buffers.getBuffer(renderType);
        if (sprite != null) buffer = sprite.wrap(buffer);
        modelPart.render(poseStack, buffer, lightCoords, overlayCoords, tintedColor);
    }

    @Override
    public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, CustomGeometryRenderer customGeometryRenderer) {
        customGeometryRenderer.render(poseStack.last(), buffers.getBuffer(renderType));
    }
}
