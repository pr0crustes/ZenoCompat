package zenocompat.client;

/**
 * 26.1's key event: 1.21.1's {@code keyPressed(keyCode, scanCode, modifiers)} arguments as one value. Screens and
 * widgets of 1.21.1 take the three numbers: pass {@code key()}, {@code scancode()} and {@code modifiers()}.
 */
public record KeyEvent(int key, int scancode, int modifiers) implements InputWithModifiers {
    @Override
    public int input() {
        return key;
    }
}
