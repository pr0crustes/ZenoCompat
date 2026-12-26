package zenocompat.entity;

import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** 26.1's {@code InsideBlockEffectType}: the effects a block applies to an entity inside it, written with 1.21.1 calls. */
public enum InsideBlockEffectType {
    FREEZE(entity -> {
        entity.setIsInPowderSnow(true);
        if (entity.canFreeze()) {
            entity.setTicksFrozen(Math.min(entity.getTicksRequiredToFreeze(), entity.getTicksFrozen() + 1));
        }
    }),
    CLEAR_FREEZE(entity -> entity.setTicksFrozen(0)),
    FIRE_IGNITE(InsideBlockEffectType::fireIgnite),
    LAVA_IGNITE(entity -> {
        if (!entity.fireImmune()) entity.igniteForSeconds(15.0F);
    }),
    EXTINGUISH(Entity::clearFire);

    /** 26.1's {@code BaseFireBlock.fireIgnite} (1.21.1's fire block ignites in its own entityInside, with its damage). */
    public static void fireIgnite(Entity entity) {
        if (!entity.fireImmune()) {
            if (entity.getRemainingFireTicks() < 0) {
                entity.setRemainingFireTicks(entity.getRemainingFireTicks() + 1);
            } else if (entity instanceof ServerPlayer) {
                int addedFireTicks = entity.level().getRandom().nextInt(1, 3);
                entity.setRemainingFireTicks(entity.getRemainingFireTicks() + addedFireTicks);
            }

            if (entity.getRemainingFireTicks() >= 0) {
                entity.igniteForSeconds(8.0F);
            }
        }
    }

    private final Consumer<Entity> effect;

    InsideBlockEffectType(Consumer<Entity> effect) {
        this.effect = effect;
    }

    public Consumer<Entity> effect() {
        return effect;
    }
}
