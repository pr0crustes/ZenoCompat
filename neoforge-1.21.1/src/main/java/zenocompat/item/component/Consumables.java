package zenocompat.item.component;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.UseAnim;

/** 26.1's {@code Consumables}: the default food and drink builders. */
public final class Consumables {
    public static final Consumable DEFAULT_FOOD = defaultFood().build();
    public static final Consumable DEFAULT_DRINK = defaultDrink().build();

    private Consumables() {}

    public static Consumable.Builder defaultFood() {
        return Consumable.builder().consumeSeconds(1.6F).animation(UseAnim.EAT).sound(SoundEvents.GENERIC_EAT).hasConsumeParticles(true);
    }

    public static Consumable.Builder defaultDrink() {
        return Consumable.builder().consumeSeconds(1.6F).animation(UseAnim.DRINK).sound(SoundEvents.GENERIC_DRINK).hasConsumeParticles(false);
    }
}
