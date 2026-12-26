package zenocompat.client;

/** 26.1's key or button input with its modifier bits (GLFW key codes and modifier flags). */
public interface InputWithModifiers {
    int NOT_DIGIT = -1;

    int input();

    int modifiers();

    default boolean isSelection() {
        return input() == 257 || input() == 32 || input() == 335;
    }

    default boolean isConfirmation() {
        return input() == 257 || input() == 335;
    }

    default boolean isEscape() {
        return input() == 256;
    }

    default boolean isLeft() {
        return input() == 263;
    }

    default boolean isRight() {
        return input() == 262;
    }

    default boolean isUp() {
        return input() == 265;
    }

    default boolean isDown() {
        return input() == 264;
    }

    default boolean isCycleFocus() {
        return input() == 258;
    }

    default int getDigit() {
        int value = input() - 48;
        return value >= 0 && value <= 9 ? value : NOT_DIGIT;
    }

    default boolean hasAltDown() {
        return (modifiers() & 4) != 0;
    }

    default boolean hasShiftDown() {
        return (modifiers() & 1) != 0;
    }

    default boolean hasControlDown() {
        return (modifiers() & 2) != 0;
    }
}
