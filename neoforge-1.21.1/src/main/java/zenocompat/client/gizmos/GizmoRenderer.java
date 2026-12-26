package zenocompat.client.gizmos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;
import zenocompat.ZenoCompat;

/**
 * Collects 26.1-style gizmos on 1.21.1 and draws them: those added during a client tick until the next tick, those
 * added during a frame in that frame. They are drawn after the level (the {@code AFTER_LEVEL} stage), the normal ones
 * depth-tested, then the {@linkplain GizmoProperties#setAlwaysOnTop always-on-top} ones over everything. Lines use
 * {@code glLineWidth}, which drivers may clamp to 1 pixel; points are small camera-facing squares.
 */
@EventBusSubscriber(modid = ZenoCompat.MODID, value = Dist.CLIENT)
public final class GizmoRenderer {
    private static final SimpleGizmoCollector PER_TICK = new SimpleGizmoCollector();
    private static final SimpleGizmoCollector PER_FRAME = new SimpleGizmoCollector();
    private static List<SimpleGizmoCollector.GizmoInstance> latestTick = List.of();
    private static Gizmos.@Nullable TemporaryCollection tickCollection;
    private static Gizmos.@Nullable TemporaryCollection frameCollection;

    private GizmoRenderer() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTickStart(ClientTickEvent.Pre event) {
        tickCollection = Gizmos.withCollector(PER_TICK);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTickEnd(ClientTickEvent.Post event) {
        if (tickCollection != null) tickCollection.close();
        tickCollection = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level.tickRateManager().runsNormally()) latestTick = PER_TICK.drainGizmos();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFrameStart(RenderFrameEvent.Pre event) {
        frameCollection = Gizmos.withCollector(PER_FRAME);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFrameEnd(RenderFrameEvent.Post event) {
        if (frameCollection != null) frameCollection.close();
        frameCollection = null;
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        List<SimpleGizmoCollector.GizmoInstance> frame = PER_FRAME.drainGizmos();
        if (latestTick.isEmpty() && frame.isEmpty()) return;
        Primitives normal = new Primitives();
        Primitives onTop = new Primitives();
        long now = Util.getMillis();
        emit(latestTick, normal, onTop, now);
        emit(frame, normal, onTop, now);
        Camera camera = event.getCamera();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            normal.draw(camera, event.getModelViewMatrix(), false);
            onTop.draw(camera, event.getModelViewMatrix(), true);
        } finally {
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.lineWidth(1.0F);
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static void emit(Collection<SimpleGizmoCollector.GizmoInstance> gizmos, Primitives normal, Primitives onTop, long now) {
        for (SimpleGizmoCollector.GizmoInstance instance : gizmos) {
            instance.gizmo().emit(instance.isAlwaysOnTop() ? onTop : normal, instance.getAlphaMultiplier(now));
        }
    }

    private record Line(Vec3 start, Vec3 end, int color) {}

    private record Quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {}

    private record Fan(Vec3[] points, int color) {}

    private record Text(Vec3 pos, String text, TextGizmo.Style style) {}

    private record Point(Vec3 pos, int color, float size) {}

    /** The primitives of one pass, drawn relative to the camera. */
    private static final class Primitives implements GizmoPrimitives {
        private final Map<Float, List<Line>> lines = new TreeMap<>();
        private final List<Quad> quads = new ArrayList<>();
        private final List<Fan> fans = new ArrayList<>();
        private final List<Text> texts = new ArrayList<>();
        private final List<Point> points = new ArrayList<>();

        @Override
        public void addPoint(Vec3 pos, int color, float size) {
            points.add(new Point(pos, color, size));
        }

        @Override
        public void addLine(Vec3 start, Vec3 end, int color, float width) {
            lines.computeIfAbsent(width, w -> new ArrayList<>()).add(new Line(start, end, color));
        }

        @Override
        public void addTriangleFan(Vec3[] points, int color) {
            fans.add(new Fan(points, color));
        }

        @Override
        public void addQuad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
            quads.add(new Quad(a, b, c, d, color));
        }

        @Override
        public void addText(Vec3 pos, String text, TextGizmo.Style style) {
            texts.add(new Text(pos, text, style));
        }

        void draw(Camera camera, Matrix4f view, boolean onTop) {
            Vec3 cam = camera.getPosition();
            setup(onTop);
            drawSurfaces(cam, camera);
            setup(onTop);
            drawLines(cam, view);
            drawTexts(cam, camera, onTop);
        }

        /** Blended, unculled, no depth writes; depth-tested unless on top. Text render types change this state. */
        private static void setup(boolean onTop) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            if (onTop) RenderSystem.disableDepthTest();
            else RenderSystem.enableDepthTest();
        }

        private void drawSurfaces(Vec3 cam, Camera camera) {
            if (quads.isEmpty() && fans.isEmpty() && points.isEmpty()) return;
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            for (Quad q : quads) {
                vertex(buffer, cam, q.a, q.color);
                vertex(buffer, cam, q.b, q.color);
                vertex(buffer, cam, q.c, q.color);
                vertex(buffer, cam, q.a, q.color);
                vertex(buffer, cam, q.c, q.color);
                vertex(buffer, cam, q.d, q.color);
            }
            for (Fan fan : fans) {
                for (int i = 1; i + 1 < fan.points.length; i++) {
                    vertex(buffer, cam, fan.points[0], fan.color);
                    vertex(buffer, cam, fan.points[i], fan.color);
                    vertex(buffer, cam, fan.points[i + 1], fan.color);
                }
            }
            Vector3f left = camera.getLeftVector(), up = camera.getUpVector();
            for (Point p : points) {
                float h = p.size * 0.01F;
                Vec3 l = new Vec3(left.x * h, left.y * h, left.z * h), u = new Vec3(up.x * h, up.y * h, up.z * h);
                Vec3 a = p.pos.add(l).add(u), b = p.pos.subtract(l).add(u), c = p.pos.subtract(l).subtract(u), d = p.pos.add(l).subtract(u);
                vertex(buffer, cam, a, p.color);
                vertex(buffer, cam, b, p.color);
                vertex(buffer, cam, c, p.color);
                vertex(buffer, cam, a, p.color);
                vertex(buffer, cam, c, p.color);
                vertex(buffer, cam, d, p.color);
            }
            upload(buffer);
        }

        private static void vertex(BufferBuilder buffer, Vec3 cam, Vec3 p, int color) {
            buffer.addVertex((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).setColor(color);
        }

        /** Lines in camera space, cut where they pass behind the near plane (as 26.1 does). */
        private void drawLines(Vec3 cam, Matrix4f view) {
            if (lines.isEmpty()) return;
            RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
            Vector4f start = new Vector4f(), end = new Vector4f(), startView = new Vector4f(), endView = new Vector4f();
            for (Map.Entry<Float, List<Line>> group : lines.entrySet()) {
                RenderSystem.lineWidth(group.getKey());
                BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
                for (Line line : group.getValue()) {
                    start.set((float) (line.start.x - cam.x), (float) (line.start.y - cam.y), (float) (line.start.z - cam.z), 1.0F);
                    end.set((float) (line.end.x - cam.x), (float) (line.end.y - cam.y), (float) (line.end.z - cam.z), 1.0F);
                    start.mul(view, startView);
                    end.mul(view, endView);
                    boolean startBehind = startView.z > -0.05F, endBehind = endView.z > -0.05F;
                    if (startBehind && endBehind) continue;
                    if (startBehind || endBehind) {
                        float denom = endView.z - startView.z;
                        if (Math.abs(denom) < 1.0E-9F) continue;
                        float t = Math.clamp((-0.05F - startView.z) / denom, 0.0F, 1.0F);
                        Vector4f cut = start.lerp(end, t, new Vector4f());
                        if (startBehind) start.set(cut);
                        else end.set(cut);
                    }
                    Vector3f normal = new Vector3f(end.x - start.x, end.y - start.y, end.z - start.z);
                    if (normal.lengthSquared() < 1.0E-12F) continue;
                    normal.normalize();
                    buffer.addVertex(start.x, start.y, start.z).setColor(line.color).setNormal(normal.x, normal.y, normal.z);
                    buffer.addVertex(end.x, end.y, end.z).setColor(line.color).setNormal(normal.x, normal.y, normal.z);
                }
                upload(buffer);
            }
        }

        private void drawTexts(Vec3 cam, Camera camera, boolean onTop) {
            if (texts.isEmpty() || !camera.isInitialized()) return;
            Minecraft minecraft = Minecraft.getInstance();
            Font font = minecraft.font;
            MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
            PoseStack pose = new PoseStack();
            for (Text text : texts) {
                pose.pushPose();
                pose.translate((float) (text.pos.x - cam.x), (float) (text.pos.y - cam.y), (float) (text.pos.z - cam.z));
                pose.mulPose(camera.rotation());
                float scale = text.style.scale() / 16.0F;
                pose.scale(scale, -scale, scale);
                float x = text.style.adjustLeft().isEmpty() ? -font.width(text.text) / 2.0F : (float) -text.style.adjustLeft().getAsDouble() / text.style.scale();
                font.drawInBatch(text.text, x, 0.0F, text.style.color(), false, pose.last().pose(), buffers,
                        onTop ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
                pose.popPose();
            }
            buffers.endBatch();
        }

        private static void upload(BufferBuilder buffer) {
            MeshData mesh = buffer.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        }
    }
}
