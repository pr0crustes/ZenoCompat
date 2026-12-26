package zenocompat.client;

import net.minecraft.client.gui.screens.Screen;

/** 26.1's mouse click event: position, button and the modifier keys held (as {@link InputWithModifiers}). */
public record MouseButtonEvent(double x, double y, int button, int modifiers) implements InputWithModifiers {
    /** An event without modifiers. */
    public MouseButtonEvent(double x, double y, int button) {
        this(x, y, button, 0);
    }

    /** An event with the modifier keys held right now. */
    public static MouseButtonEvent now(double x, double y, int button) {
        int modifiers = (Screen.hasShiftDown() ? 1 : 0) | (Screen.hasControlDown() ? 2 : 0) | (Screen.hasAltDown() ? 4 : 0);
        return new MouseButtonEvent(x, y, button, modifiers);
    }

    @Override
    public int input() {
        return button;
    }
}
