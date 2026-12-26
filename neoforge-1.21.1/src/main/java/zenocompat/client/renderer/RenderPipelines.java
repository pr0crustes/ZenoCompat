package zenocompat.client.renderer;

/**
 * 26.1's {@code RenderPipelines}, reduced to the names a GUI draw call passes: 1.21.1 has no render pipelines, so a
 * constant only says which kind of draw {@link zenocompat.client.GuiGraphicsExtractor#blit} should make.
 */
public final class RenderPipelines {
    /** A textured GUI quad, tinted by an ARGB color. */
    public static final Pipeline GUI_TEXTURED = new Pipeline("gui_textured");

    private RenderPipelines() {}

    /** Stands for a 26.1 render pipeline. */
    public record Pipeline(String name) {}
}
