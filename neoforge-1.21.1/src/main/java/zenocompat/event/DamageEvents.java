package zenocompat.event;

import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** 26.1 {@code LivingDamageEvent} values that 1.21.1's event gives in another form. */
public final class DamageEvents {
    private DamageEvents() {}

    /**
     * 26.1's {@code LivingDamageEvent.Post.getInflictedDamage()}: the damage after armor, enchantments, effects and the
     * {@code Pre} event, before absorption took its share. 1.21.1's {@code getNewDamage()} is what is left after
     * absorption (the container subtracts the absorbed amount), so the absorption reduction is added back.
     */
    public static float inflictedDamage(LivingDamageEvent.Post event) {
        return event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION);
    }
}
