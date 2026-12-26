package zenocompat.client.renderer.state.level;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 26.1's camera render state, filled from 1.21.1's main camera. 26.1's fog data and camera entity state are not
 * carried; {@link #hudFov} stays 0.
 */
public class CameraRenderState {
    private static final CameraRenderState CURRENT = new CameraRenderState();

    public BlockPos blockPos = BlockPos.ZERO;
    public Vec3 pos = new Vec3(0.0, 0.0, 0.0);
    public float xRot;
    public float yRot;
    public boolean initialized;
    public boolean isPanoramicMode;
    public Quaternionf orientation = new Quaternionf();
    public Frustum cullFrustum = new Frustum(new Matrix4f(), new Matrix4f());
    public FogType fogType = FogType.NONE;
    public float hudFov;
    public float depthFar;
    public Matrix4f projectionMatrix = new Matrix4f();
    public Matrix4f viewRotationMatrix = new Matrix4f();

    /**
     * The state of the camera now: one shared instance, refilled on every call (rendering is single threaded, and
     * 26.1 also hands every renderer of a frame the same camera state).
     */
    public static CameraRenderState current() {
        Minecraft minecraft = Minecraft.getInstance();
        Camera camera = minecraft.gameRenderer.getMainCamera();
        CameraRenderState state = CURRENT;
        state.blockPos = camera.getBlockPosition();
        state.pos = camera.getPosition();
        state.xRot = camera.getXRot();
        state.yRot = camera.getYRot();
        state.initialized = camera.isInitialized();
        state.isPanoramicMode = minecraft.gameRenderer.isPanoramicMode();
        state.orientation.set(camera.rotation());
        state.viewRotationMatrix.rotation(camera.rotation().conjugate(new Quaternionf()));
        state.fogType = camera.getFluidInCamera();
        state.depthFar = minecraft.gameRenderer.getDepthFar();
        state.projectionMatrix.set(RenderSystem.getProjectionMatrix());
        Frustum frustum = minecraft.levelRenderer.getFrustum();
        if (frustum != null) state.cullFrustum = frustum;
        return state;
    }
}
