package zenocompat.client.gizmos;

/** 26.1's gizmo: a debug shape that emits drawing primitives. */
public interface Gizmo {
    void emit(GizmoPrimitives primitives, float alphaMultiplier);
}
