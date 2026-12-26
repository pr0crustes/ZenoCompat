package zenocompat.client.gizmos;

/** 26.1's gizmo style: stroke color and width, fill color (0 = none). */
public record GizmoStyle(int stroke, float strokeWidth, int fill) {
    private static final float DEFAULT_WIDTH = 2.5F;

    public static GizmoStyle stroke(int argb) {
        return new GizmoStyle(argb, DEFAULT_WIDTH, 0);
    }

    public static GizmoStyle stroke(int argb, float width) {
        return new GizmoStyle(argb, width, 0);
    }

    public static GizmoStyle fill(int argb) {
        return new GizmoStyle(0, 0.0F, argb);
    }

    public static GizmoStyle strokeAndFill(int stroke, float strokeWidth, int fill) {
        return new GizmoStyle(stroke, strokeWidth, fill);
    }

    public boolean hasFill() {
        return fill != 0;
    }

    public boolean hasStroke() {
        return stroke != 0 && strokeWidth > 0.0F;
    }

    public int multipliedStroke(float alphaMultiplier) {
        return Gizmos.multiplyAlpha(stroke, alphaMultiplier);
    }

    public int multipliedFill(float alphaMultiplier) {
        return Gizmos.multiplyAlpha(fill, alphaMultiplier);
    }
}
