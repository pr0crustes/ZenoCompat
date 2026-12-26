package zenocompat.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.BufferSubmitNodeCollector;
import zenocompat.client.renderer.SubmitNodeCollector;
import zenocompat.client.renderer.blockentity.state.BlockEntityRenderState;
import zenocompat.client.renderer.feature.ModelFeatureRenderer;
import zenocompat.client.renderer.state.level.CameraRenderState;

/**
 * 26.1's block entity renderer (create, extract, submit a render state) as a 1.21.1 renderer: 1.21.1's
 * {@link #render} makes a new state, extracts it and submits it into a {@link BufferSubmitNodeCollector} over the
 * frame's buffers, all in the same call. Register it as any 1.21.1 block entity renderer.
 *
 * <p>Differences from 26.1: extraction and submission happen together, per frame and per block entity, while 1.21.1
 * draws (26.1 extracts every state first); {@code breakProgress} is always {@code null} (1.21.1 draws the crumbling
 * overlay by rendering again into a crumbling buffer, which the collector writes into like any other); the light of
 * the state is the one {@link BlockEntityRenderState#extractBase} computes, as on 26.1.
 */
public interface BlockEntityRenderer<T extends BlockEntity, S extends BlockEntityRenderState>
        extends net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> {
    S createRenderState();

    default void extractRenderState(T blockEntity, S state, float partialTicks, Vec3 cameraPosition,
                                    ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(blockEntity, state, breakProgress);
    }

    void submit(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera);

    default boolean shouldRenderOffScreen() {
        return false;
    }

    @Override
    default boolean shouldRenderOffScreen(T blockEntity) {
        return shouldRenderOffScreen();
    }

    @Override
    default void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                        int packedOverlay) {
        CameraRenderState camera = CameraRenderState.current();
        S state = createRenderState();
        extractRenderState(blockEntity, state, partialTick, camera.pos, null);
        submit(state, poseStack, new BufferSubmitNodeCollector(bufferSource), camera);
    }
}
