package zenocompat.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import zenocompat.ZItem;
import zenocompat.item.component.Weapon;

/**
 * Shield disabling as 26.1 does it. There, a blocked melee hit disables the shield for the attacker's
 * {@code getSecondsToDisableBlocking()} (the {@code WEAPON} component of the item in its hand) times the shield's
 * {@code disable_cooldown_scale}. 1.21.1 disables a shield for a fixed 100 ticks when the attacker's item says it can
 * ({@code canDisableShield}), which {@link ZItem} answers from the component; a shield with another scale applies it
 * to {@link #secondsToDisableBlocking(LivingEntity)} itself.
 */
public final class Shields {
    private Shields() {}

    /** 26.1's {@code LivingEntity.getSecondsToDisableBlocking()}: 0 when the attacker's item cannot disable a shield. */
    public static float secondsToDisableBlocking(LivingEntity attacker) {
        ItemStack held = attacker.getMainHandItem();
        if (held.getItem() instanceof ZItem item) return item.disableBlockingSeconds();
        return attacker.canDisableShield() ? Weapon.AXE_DISABLES_BLOCKING_FOR_SECONDS : 0.0F;
    }

    /** The cooldown 26.1 gives a shield: the attacker's seconds in ticks times the shield's scale (0 when it is not disabled). */
    public static int disableTicks(LivingEntity attacker, float cooldownScale) {
        float seconds = secondsToDisableBlocking(attacker) * cooldownScale;
        return seconds > 0.0F ? Math.round(seconds * 20.0F) : 0;
    }
}
