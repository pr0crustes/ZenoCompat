package zenocompat.item.component;

/**
 * 26.1's {@code Weapon} component (durability lost per hit, seconds a hit disables a shield). 1.21.1 decides both in
 * the item class: given in item properties it is kept ({@link zenocompat.item.ItemProps}) but has no effect.
 */
public record Weapon(int itemDamagePerAttack, float disableBlockingForSeconds) {
    public static final float AXE_DISABLES_BLOCKING_FOR_SECONDS = 5.0F;

    public Weapon(int itemDamagePerAttack) {
        this(itemDamagePerAttack, 0.0F);
    }
}
