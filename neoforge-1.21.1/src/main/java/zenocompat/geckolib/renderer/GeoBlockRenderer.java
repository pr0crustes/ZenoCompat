package zenocompat.geckolib.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.Color;
import zenocompat.client.renderer.blockentity.state.BlockEntityRenderState;
import zenocompat.geckolib.renderer.base.BoneSnapshots;
import zenocompat.geckolib.renderer.base.GeoRenderer;
import zenocompat.geckolib.renderer.base.RenderPassInfo;
import zenocompat.geckolib.renderer.layer.GeoRenderLayer;

/**
 * GeckoLib 5's block entity renderer (render state type {@code R}) over GeckoLib 4's {@code GeoBlockRenderer}; it works
 * as {@link GeoEntityRenderer} does. {@code tryRotateByBlockstate} runs where GeckoLib 4 turns the block by its facing,
 * and {@code adjustModelBonesForRender} after the animations, before the first bone is drawn.
 */
public class GeoBlockRenderer<T extends BlockEntity & GeoAnimatable, R extends BlockEntityRenderState>
        extends software.bernie.geckolib.renderer.GeoBlockRenderer<T> implements GeoRenderer<T, Void, R> {
    private final List<GeoRenderLayer<T, Void, R>> layers = new ArrayList<>();
    private @Nullable R currentState;
    private @Nullable MultiBufferSource currentBuffers;
    private @Nullable Direction currentFacing;
    private @Nullable BoneSnapshots bones;

    public GeoBlockRenderer(BlockEntityRendererProvider.Context context, GeoModel<T> model) {
        super(model);
    }

    public GeoBlockRenderer(BlockEntityRendererProvider.Context context, BlockEntityType<? extends T> type) {
        super(type);
    }

    // ------------------------------------------------------------------ GeckoLib 5 API

    public GeoBlockRenderer<T, R> withRenderLayer(Function<? super GeoBlockRenderer<T, R>, GeoRenderLayer<T, Void, R>> renderLayer) {
        return withRenderLayer(renderLayer.apply(this));
    }

    public GeoBlockRenderer<T, R> withRenderLayer(GeoRenderLayer<T, Void, R> renderLayer) {
        layers.add(renderLayer);
        addRenderLayer(renderLayer.geckolibLayer());
        return this;
    }

    @SuppressWarnings("unchecked")
    public R createRenderState() {
        return (R) new BlockEntityRenderState();
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, R renderState, float partialTick) {}

    @Override
    public @Nullable RenderType getRenderType(R renderState, ResourceLocation texture) {
        return super.getRenderType(getAnimatable(), texture, currentBuffers, 0);
    }

    @Override
    public int getRenderColor(T animatable, @Nullable Void relatedObject, float partialTick) {
        R state = currentState;
        return super.getRenderColor(animatable, partialTick, state != null ? state.lightCoords : 0xF000F0).argbInt();
    }

    /** By default GeckoLib 4's turn by the block's facing. */
    protected void tryRotateByBlockstate(RenderPassInfo<R> renderPassInfo, PoseStack poseStack) {
        if (currentFacing != null) super.rotateBlock(currentFacing, poseStack);
    }

    public void adjustModelBonesForRender(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots) {}

    @Override
    public @Nullable R currentRenderState() {
        return currentState;
    }

    // ------------------------------------------------------------------ GeckoLib 4 entry points

    @Override
    public void render(T entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        R state = createRenderState();
        BlockEntityRenderState.extractBase(entity, state, null);
        state.lightCoords = packedLight;
        currentState = state;
        currentBuffers = bufferSource;
        this.animatable = entity;
        try {
            addRenderData(entity, null, state, partialTick);
            for (GeoRenderLayer<T, Void, R> layer : layers) layer.addRenderData(entity, null, state, partialTick);
            super.render(entity, partialTick, poseStack, bufferSource, state.lightCoords, packedOverlay);
        } finally {
            if (bones != null) bones.restore();
            bones = null;
            currentState = null;
            currentBuffers = null;
        }
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        R state = currentState;
        return state != null ? getRenderType(state, texture) : super.getRenderType(animatable, texture, bufferSource, partialTick);
    }

    @Override
    public Color getRenderColor(T animatable, float partialTick, int packedLight) {
        return new Color(getRenderColor(animatable, (Void) null, partialTick));
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack poseStack) {
        R state = currentState;
        if (state == null) {
            super.rotateBlock(facing, poseStack);
            return;
        }
        currentFacing = facing;
        tryRotateByBlockstate(new RenderPassInfo<>(this, state, poseStack, state.lightCoords, 0, -1, true), poseStack);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, T animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        R state = currentState;
        if (bones == null && state != null) {
            bones = new BoneSnapshots(getGeoModel());
            adjustModelBonesForRender(new RenderPassInfo<>(this, state, poseStack, packedLight, packedOverlay, colour, true), bones);
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
