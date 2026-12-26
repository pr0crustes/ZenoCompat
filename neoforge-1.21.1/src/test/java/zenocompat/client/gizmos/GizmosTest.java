package zenocompat.client.gizmos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import zenocompat.client.KeyEvent;

/** Gizmos emit the primitives of their 26.1 counterparts, and are only accepted inside a collection. */
class GizmosTest {
    /** Counts what gizmos emit. */
    private static final class Recorder implements GizmoPrimitives {
        final List<Integer> lineColors = new ArrayList<>();
        final List<Integer> quadColors = new ArrayList<>();
        int fans;
        int texts;

        @Override
        public void addPoint(Vec3 pos, int color, float size) {}

        @Override
        public void addLine(Vec3 start, Vec3 end, int color, float width) {
            lineColors.add(color);
        }

        @Override
        public void addTriangleFan(Vec3[] points, int color) {
            fans++;
        }

        @Override
        public void addQuad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
            quadColors.add(color);
        }

        @Override
        public void addText(Vec3 pos, String text, TextGizmo.Style style) {
            texts++;
        }
    }

    @Test
    void cuboidHasSixFacesAndTwelveEdges() {
        Recorder recorder = new Recorder();
        new CuboidGizmo(new AABB(BlockPos.ZERO), GizmoStyle.strokeAndFill(0xFF102030, 2.0F, 0x80405060), false).emit(recorder, 1.0F);
        assertEquals(6, recorder.quadColors.size());
        assertEquals(12, recorder.lineColors.size());
        assertTrue(recorder.quadColors.stream().allMatch(c -> c == 0x80405060));
    }

    @Test
    void fadeScalesAlphaOnly() {
        Recorder recorder = new Recorder();
        new RectGizmo(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO, GizmoStyle.fill(0x80FF0000)).emit(recorder, 0.5F);
        assertEquals(List.of(0x40FF0000), recorder.quadColors);
        assertTrue(recorder.lineColors.isEmpty());
    }

    @Test
    void styleKinds() {
        assertTrue(GizmoStyle.stroke(0xFFFFFFFF).hasStroke());
        assertTrue(!GizmoStyle.stroke(0xFFFFFFFF).hasFill());
        assertTrue(GizmoStyle.fill(0x10FFFFFF).hasFill());
        assertTrue(!GizmoStyle.fill(0x10FFFFFF).hasStroke());
    }

    @Test
    void collectsOnlyInsideACollection() {
        assertThrows(IllegalStateException.class, () -> Gizmos.line(Vec3.ZERO, new Vec3(1, 0, 0), -1));
        SimpleGizmoCollector collector = new SimpleGizmoCollector();
        try (Gizmos.TemporaryCollection ignored = Gizmos.withCollector(collector)) {
            Gizmos.cuboid(BlockPos.ZERO, GizmoStyle.stroke(-1)).setAlwaysOnTop();
            Gizmos.arrow(Vec3.ZERO, new Vec3(0, 2, 0), -1);
            Gizmos.rect(Vec3.ZERO, new Vec3(1, 1, 1), Direction.UP, GizmoStyle.fill(0x40FFFFFF));
            Gizmos.circle(Vec3.ZERO, 2.0F, GizmoStyle.fill(0x40FFFFFF));
            Gizmos.billboardText("x", Vec3.ZERO, TextGizmo.Style.whiteAndCentered());
        }
        assertThrows(IllegalStateException.class, () -> Gizmos.point(Vec3.ZERO, -1, 1.0F));
        List<SimpleGizmoCollector.GizmoInstance> drained = collector.drainGizmos();
        assertEquals(5, drained.size());
        assertTrue(drained.get(0).isAlwaysOnTop());
        Recorder recorder = new Recorder();
        drained.forEach(g -> g.gizmo().emit(recorder, 1.0F));
        assertEquals(12 + 5, recorder.lineColors.size());
        assertEquals(1, recorder.fans);
        assertEquals(1, recorder.texts);
        assertTrue(collector.drainGizmos().isEmpty());
    }

    @Test
    void keyEventReadsModifiers() {
        KeyEvent shiftEnter = new KeyEvent(257, 28, 1);
        assertTrue(shiftEnter.isConfirmation());
        assertTrue(shiftEnter.hasShiftDown());
        assertEquals(3, new KeyEvent(51, 0, 0).getDigit());
    }
}
