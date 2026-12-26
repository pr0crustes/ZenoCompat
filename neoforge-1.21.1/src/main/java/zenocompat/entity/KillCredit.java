package zenocompat.entity;

import java.lang.reflect.Field;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 26.1's {@code LivingEntity.setLastHurtByPlayer(player, timeToRemember)}. 1.21.1's one-argument method remembers the
 * player for {@code tickCount} ticks (its timer counts down from the entity's age); this sets the timer to
 * {@code timeToRemember}, so the kill credit lasts the requested time.
 */
public final class KillCredit {
    private static final Field TIME = field();

    private KillCredit() {}

    private static Field field() {
        try {
            Field field = LivingEntity.class.getDeclaredField("lastHurtByPlayerTime");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** Remembers {@code player} as the last player to hurt {@code entity} for {@code timeToRemember} ticks. */
    public static void remember(LivingEntity entity, Player player, int timeToRemember) {
        entity.setLastHurtByPlayer(player);
        try {
            TIME.setInt(entity, timeToRemember);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
