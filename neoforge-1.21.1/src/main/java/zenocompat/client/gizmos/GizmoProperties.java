package zenocompat.client.gizmos;

/** 26.1's handle on an added gizmo. */
public interface GizmoProperties {
    GizmoProperties setAlwaysOnTop();

    GizmoProperties persistForMillis(int milliseconds);

    GizmoProperties fadeOut();
}
