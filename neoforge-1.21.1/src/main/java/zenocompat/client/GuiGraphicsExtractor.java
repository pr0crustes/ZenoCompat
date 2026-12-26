package zenocompat.client;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import zenocompat.ZColors;
import zenocompat.client.renderer.RenderPipelines;

/** The part of 26.1's {@code GuiGraphicsExtractor} the mods use, drawn with 1.21.1's {@link GuiGraphics}. */
public final class GuiGraphicsExtractor {
    private final GuiGraphics graphics;
    private final Pose pose = new Pose();

    private GuiGraphicsExtractor(GuiGraphics graphics) {
        this.graphics = graphics;
    }

    public static GuiGraphicsExtractor of(GuiGraphics graphics) {
        return new GuiGraphicsExtractor(graphics);
    }

    public GuiGraphics graphics() {
        return graphics;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y2, color);
    }

    public void text(Font font, Component text, int x, int y, int color, boolean shadow) {
        graphics.drawString(font, text, x, y, color, shadow);
    }

    public void text(Font font, String text, int x, int y, int color, boolean shadow) {
        graphics.drawString(font, text, x, y, color, shadow);
    }

    public void text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        graphics.drawString(font, text, x, y, color, shadow);
    }

    /** The scaled width of the window, as 26.1's {@code guiWidth}. */
    public int guiWidth() {
        return graphics.guiWidth();
    }

    public int guiHeight() {
        return graphics.guiHeight();
    }

    public void text(Font font, Component text, int x, int y, int color) {
        text(font, text, x, y, color, true);
    }

    public void text(Font font, String text, int x, int y, int color) {
        text(font, text, x, y, color, true);
    }

    public void text(Font font, FormattedCharSequence text, int x, int y, int color) {
        text(font, text, x, y, color, true);
    }

    public void centeredText(Font font, String text, int x, int y, int color) {
        graphics.drawCenteredString(font, text, x, y, color);
    }

    public void centeredText(Font font, Component text, int x, int y, int color) {
        graphics.drawCenteredString(font, text, x, y, color);
    }

    public void centeredText(Font font, FormattedCharSequence text, int x, int y, int color) {
        graphics.drawCenteredString(font, text, x, y, color);
    }

    public void textWithWordWrap(Font font, FormattedText text, int x, int y, int width, int color) {
        textWithWordWrap(font, text, x, y, width, color, true);
    }

    public void textWithWordWrap(Font font, FormattedText text, int x, int y, int width, int color, boolean dropShadow) {
        for (FormattedCharSequence line : font.split(text, width)) {
            text(font, line, x, y, color, dropShadow);
            y += 9;
        }
    }

    /** An item icon. */
    public void item(ItemStack stack, int x, int y) {
        graphics.renderItem(stack, x, y);
    }

    /** A one pixel rectangle outline: {@code width} and {@code height} include the outline. */
    public void outline(int x, int y, int width, int height, int color) {
        graphics.renderOutline(x, y, width, height, color);
    }

    /** A textured quad, tinted by an ARGB color ({@code -1}: untinted). */
    public void blit(RenderPipelines.Pipeline pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height,
                     int textureWidth, int textureHeight, int color) {
        blit(pipeline, texture, x, y, u, v, width, height, width, height, textureWidth, textureHeight, color);
    }

    public void blit(RenderPipelines.Pipeline pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height,
                     int textureWidth, int textureHeight) {
        blit(pipeline, texture, x, y, u, v, width, height, width, height, textureWidth, textureHeight, -1);
    }

    /** {@code srcWidth} x {@code srcHeight} texels of the texture are stretched over {@code width} x {@code height} pixels. */
    public void blit(RenderPipelines.Pipeline pipeline, ResourceLocation texture, int x, int y, float u, float v, int width, int height,
                     int srcWidth, int srcHeight, int textureWidth, int textureHeight, int color) {
        boolean tinted = color != -1;
        if (tinted) {
            RenderSystem.enableBlend();
            graphics.setColor(ZColors.redFloat(color), ZColors.greenFloat(color), ZColors.blueFloat(color), ZColors.alphaFloat(color));
        }
        graphics.blit(texture, x, y, width, height, u, v, srcWidth, srcHeight, textureWidth, textureHeight);
        if (tinted) {
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }
    }

    public void enableScissor(int x0, int y0, int x1, int y1) {
        graphics.enableScissor(x0, y0, x1, y1);
    }

    public void disableScissor() {
        graphics.disableScissor();
    }

    public void fakeItem(ItemStack stack, int x, int y) {
        graphics.renderFakeItem(stack, x, y);
    }

    /** 1.21.1 draws it now; callers ask for it last, so it still ends up on top. */
    public void setTooltipForNextFrame(Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        graphics.renderTooltip(font, lines, image, x, y);
    }

    /** 26.1's one-line tooltip. */
    public void setTooltipForNextFrame(Font font, Component line, int x, int y) {
        graphics.renderTooltip(font, line, x, y);
    }

    /** 26.1's item tooltip. */
    public void setTooltipForNextFrame(Font font, ItemStack stack, int x, int y) {
        graphics.renderTooltip(font, stack, x, y);
    }

    public Pose pose() {
        return pose;
    }

    /** 26.1's 2D pose stack over 1.21.1's 3D one. */
    public final class Pose {
        public void pushMatrix() {
            graphics.pose().pushPose();
        }

        public void popMatrix() {
            graphics.pose().popPose();
        }

        public void translate(float x, float y) {
            graphics.pose().translate(x, y, 0);
        }

        public void scale(float x, float y) {
            graphics.pose().scale(x, y, 1);
        }
    }
}
