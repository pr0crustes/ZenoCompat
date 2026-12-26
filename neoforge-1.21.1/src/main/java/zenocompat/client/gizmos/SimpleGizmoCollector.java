package zenocompat.client.gizmos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.util.Mth;

/** 26.1's list collector: gizmos stay until drained, or until they expire when they persist. */
public class SimpleGizmoCollector implements GizmoCollector {
    private final List<GizmoInstance> gizmos = new ArrayList<>();
    private final List<GizmoInstance> temporaryGizmos = new ArrayList<>();

    @Override
    public GizmoProperties add(Gizmo gizmo) {
        GizmoInstance instance = new GizmoInstance(gizmo);
        gizmos.add(instance);
        return instance;
    }

    /** Everything collected; gizmos that persist stay until they expire. */
    public List<GizmoInstance> drainGizmos() {
        List<GizmoInstance> result = new ArrayList<>(gizmos);
        result.addAll(temporaryGizmos);
        long now = Util.getMillis();
        gizmos.removeIf(gizmo -> gizmo.getExpireTimeMillis() < now);
        temporaryGizmos.clear();
        return result;
    }

    public List<GizmoInstance> getGizmos() {
        return gizmos;
    }

    public void addTemporaryGizmos(Collection<GizmoInstance> gizmos) {
        temporaryGizmos.addAll(gizmos);
    }

    public static class GizmoInstance implements GizmoProperties {
        private final Gizmo gizmo;
        private boolean alwaysOnTop;
        private long startTimeMillis;
        private long expireTimeMillis;
        private boolean shouldFadeOut;

        private GizmoInstance(Gizmo gizmo) {
            this.gizmo = gizmo;
        }

        @Override
        public GizmoProperties setAlwaysOnTop() {
            alwaysOnTop = true;
            return this;
        }

        @Override
        public GizmoProperties persistForMillis(int milliseconds) {
            startTimeMillis = Util.getMillis();
            expireTimeMillis = startTimeMillis + milliseconds;
            return this;
        }

        @Override
        public GizmoProperties fadeOut() {
            shouldFadeOut = true;
            return this;
        }

        public float getAlphaMultiplier(long currentMillis) {
            if (!shouldFadeOut) return 1.0F;
            long duration = expireTimeMillis - startTimeMillis;
            return duration <= 0 ? 0.0F : 1.0F - Mth.clamp((float) (currentMillis - startTimeMillis) / duration, 0.0F, 1.0F);
        }

        public boolean isAlwaysOnTop() {
            return alwaysOnTop;
        }

        public long getExpireTimeMillis() {
            return expireTimeMillis;
        }

        public Gizmo gizmo() {
            return gizmo;
        }
    }
}
