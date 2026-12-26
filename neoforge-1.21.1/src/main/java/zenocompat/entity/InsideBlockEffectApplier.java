package zenocompat.entity;

import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;

/**
 * 26.1's {@code InsideBlockEffectApplier}. 1.21.1's {@code entityInside} has no applier: the rules give the ported
 * method body {@link #immediate} for the entity, which runs each effect at once instead of collecting them for the end
 * of the movement step.
 */
public interface InsideBlockEffectApplier {
    InsideBlockEffectApplier NOOP = new InsideBlockEffectApplier() {
        @Override
        public void apply(InsideBlockEffectType type) {}

        @Override
        public void runBefore(InsideBlockEffectType type, Consumer<Entity> effect) {}

        @Override
        public void runAfter(InsideBlockEffectType type, Consumer<Entity> effect) {}
    };

    void apply(InsideBlockEffectType type);

    void runBefore(InsideBlockEffectType type, Consumer<Entity> effect);

    void runAfter(InsideBlockEffectType type, Consumer<Entity> effect);

    /**
     * Runs every effect on {@code entity} right away (before-effects, the type's effect, after-effects in call order).
     * 26.1 collects the types of a movement step and applies each once; here a type is applied at most once per entity
     * per game tick, however many blocks ask for it (before- and after-effects always run).
     */
    static InsideBlockEffectApplier immediate(Entity entity) {
        return new InsideBlockEffectApplier() {
            @Override
            public void apply(InsideBlockEffectType type) {
                if (entity.isAlive() && AppliedThisTick.claim(entity, type)) type.effect().accept(entity);
            }

            @Override
            public void runBefore(InsideBlockEffectType type, Consumer<Entity> effect) {
                if (entity.isAlive()) effect.accept(entity);
            }

            @Override
            public void runAfter(InsideBlockEffectType type, Consumer<Entity> effect) {
                if (entity.isAlive()) effect.accept(entity);
            }
        };
    }

    /** Which types were applied to an entity in the current game tick. */
    final class AppliedThisTick {
        private static final java.util.Map<Entity, long[]> TICKS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

        private AppliedThisTick() {}

        /** True the first time {@code type} is claimed for {@code entity} in its level's current game tick. */
        static boolean claim(Entity entity, InsideBlockEffectType type) {
            long now = entity.level().getGameTime();
            long[] last = TICKS.computeIfAbsent(entity, e -> {
                long[] initial = new long[InsideBlockEffectType.values().length];
                java.util.Arrays.fill(initial, Long.MIN_VALUE);
                return initial;
            });
            if (last[type.ordinal()] == now) return false;
            last[type.ordinal()] = now;
            return true;
        }
    }
}
