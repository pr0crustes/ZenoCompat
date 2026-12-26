package zenocompat.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import java.lang.reflect.Method;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Helpers of 26.1's {@code GameRenderer} that 1.21.1's lacks. */
public final class GameRenderers {
    private GameRenderers() {}

    /**
     * 26.1's {@code projectPointToScreen}: a world position in normalized device coordinates ({@code x}, {@code y} in
     * -1..1 when on screen, {@code z} beyond -1..1 when outside the frustum depth). Like 26.1's camera it uses the
     * frame's field of view (the option with the sprint, speed and zoom modifier, the death and fluid effects and the
     * mods' field of view event) and the camera rotation, without view bobbing or hurt tilt.
     */
    public static Vec3 projectPointToScreen(GameRenderer renderer, Vec3 point) {
        Camera camera = renderer.getMainCamera();
        Matrix4f projection = renderer.getProjectionMatrix(fov(renderer, camera));
        Matrix4f viewRotation = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
        Matrix4f mvp = projection.mul(viewRotation, new Matrix4f());
        return new Vec3(mvp.transformProject(point.subtract(camera.getPosition()).toVector3f()));
    }

    private static Method getFov;

    /** The frame's field of view: the renderer's own computation (private on 1.21.1), the option's value if it cannot be reached. */
    private static double fov(GameRenderer renderer, Camera camera) {
        try {
            if (getFov == null) getFov = ObfuscationReflectionHelper.findMethod(GameRenderer.class, "getFov", Camera.class, float.class, boolean.class);
            return (double) getFov.invoke(renderer, camera, camera.getPartialTickTime(), true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Minecraft.getInstance().options.fov().get();
        }
    }
}
