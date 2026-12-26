package zenocompat.item.component;

/**
 * 26.1's {@code UseEffects} component. 1.21.1 has none of it (a player using an item always walks at 20% and cannot
 * sprint): given in item properties it is kept ({@link zenocompat.item.ItemProps}) but has no effect.
 */
public record UseEffects(boolean canSprint, boolean interactVibrations, float speedMultiplier) {
    public static final UseEffects DEFAULT = new UseEffects(false, true, 0.2F);
}
