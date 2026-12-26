package zenocompat.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Base of container screens: 26.1's {@code extract*} and input hooks over 1.21.1's render calls. */
public abstract class ZContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected ZContainerScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
        this.inventoryLabelY = height - 94;
    }

    @Override
    public final void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        extractRenderState(GuiGraphicsExtractor.of(graphics), mouseX, mouseY, partialTick);
    }

    /** 26.1's whole-screen hook: by default the vanilla screen, then the hovered slot's tooltip. */
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.render(g.graphics(), mouseX, mouseY, partialTick);
        extractTooltip(g, mouseX, mouseY);
    }

    /** 26.1's tooltip hook: by default the hovered slot's tooltip. */
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        renderTooltip(g.graphics(), mouseX, mouseY);
    }

    @Override
    protected final void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        extractBackground(GuiGraphicsExtractor.of(graphics), mouseX, mouseY, partialTick);
    }

    /** 26.1's background hook. 1.21.1 dims the world before this is called, so the default draws nothing. */
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {}

    @Override
    protected final void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        extractLabels(GuiGraphicsExtractor.of(graphics), mouseX, mouseY);
    }

    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.renderLabels(g.graphics(), mouseX, mouseY);
    }

    @Override
    protected final boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return hasClickedOutside(mouseX, mouseY, left, top);
    }

    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, 0);
    }

    @Override
    public final boolean mouseClicked(double mouseX, double mouseY, int button) {
        return mouseClicked(MouseButtonEvent.now(mouseX, mouseY, button), false);
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean mouseReleased(double mouseX, double mouseY, int button) {
        return mouseReleased(MouseButtonEvent.now(mouseX, mouseY, button));
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return mouseDragged(MouseButtonEvent.now(mouseX, mouseY, button), dragX, dragY);
    }

    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return super.mouseDragged(event.x(), event.y(), event.button(), dragX, dragY);
    }

    @Override
    public final boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
    }

    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public final boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return keyReleased(new KeyEvent(keyCode, scanCode, modifiers));
    }

    public boolean keyReleased(KeyEvent event) {
        return super.keyReleased(event.key(), event.scancode(), event.modifiers());
    }
}
