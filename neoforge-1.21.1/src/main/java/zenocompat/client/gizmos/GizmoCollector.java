package zenocompat.client.gizmos;

/** 26.1's receiver of gizmos. */
public interface GizmoCollector {
    GizmoProperties IGNORED = new GizmoProperties() {
        @Override
        public GizmoProperties setAlwaysOnTop() {
            return this;
        }

        @Override
        public GizmoProperties persistForMillis(int milliseconds) {
            return this;
        }

        @Override
        public GizmoProperties fadeOut() {
            return this;
        }
    };
    GizmoCollector NOOP = gizmo -> IGNORED;

    GizmoProperties add(Gizmo gizmo);
}
