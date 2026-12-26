package zenocompat.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * 26.1's {@code SubmitNodeCollector}: what a render state's {@code submit} hands its drawing to. On 1.21.1 it is
 * {@link BufferSubmitNodeCollector}, over the frame's buffer source.
 */
public interface SubmitNodeCollector extends OrderedSubmitNodeCollector {
    /** 26.1 draws higher orders later. 1.21.1 has no ordering of its own, so every order is this collector. */
    OrderedSubmitNodeCollector order(int order);

    interface CustomGeometryRenderer {
        void render(PoseStack.Pose pose, VertexConsumer buffer);
    }
}
