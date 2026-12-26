package zenocompat.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import zenocompat.BeaconBeamOwner;

/**
 * 26.1's beacon renderer for any block entity that is a {@link BeaconBeamOwner}: draws its beam sections with
 * 1.21.1's beam drawing (1.21.1's own renderer only takes beacons). The beam ends at 1.21.1's render height limit.
 */
public class BeaconRenderer<T extends BlockEntity & BeaconBeamOwner> implements net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> {
    public static final int MAX_RENDER_Y = net.minecraft.client.renderer.blockentity.BeaconRenderer.MAX_RENDER_Y;

    public BeaconRenderer() {}

    @Override
    public void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (blockEntity.getLevel() == null) return;
        long gameTime = blockEntity.getLevel().getGameTime();
        List<BeaconBeamOwner.Section> sections = blockEntity.getBeamSections();
        int start = 0;
        for (int i = 0; i < sections.size(); i++) {
            BeaconBeamOwner.Section section = sections.get(i);
            net.minecraft.client.renderer.blockentity.BeaconRenderer.renderBeaconBeam(poseStack, bufferSource,
                    net.minecraft.client.renderer.blockentity.BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F, gameTime, start,
                    i == sections.size() - 1 ? MAX_RENDER_Y : section.getHeight(), section.getColor(), 0.2F, 0.25F);
            start += section.getHeight();
        }
    }

    @Override
    public boolean shouldRenderOffScreen(T blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(T blockEntity) {
        return net.minecraft.world.phys.AABB.INFINITE;
    }
}
