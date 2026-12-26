package zenocompat.item.consume_effects;

import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 26.1's {@code ApplyStatusEffectsConsumeEffect}: gives the effects with a probability. */
public record ApplyStatusEffectsConsumeEffect(List<MobEffectInstance> effects, float probability) implements ConsumeEffect {
    public ApplyStatusEffectsConsumeEffect(MobEffectInstance effect, float probability) {
        this(List.of(effect), probability);
    }

    public ApplyStatusEffectsConsumeEffect(MobEffectInstance effect) {
        this(effect, 1.0F);
    }

    public ApplyStatusEffectsConsumeEffect(List<MobEffectInstance> effects) {
        this(effects, 1.0F);
    }

    @Override
    public boolean apply(Level level, ItemStack stack, LivingEntity user) {
        if (user.getRandom().nextFloat() >= probability) return false;
        boolean applied = false;
        for (MobEffectInstance effect : effects) applied |= user.addEffect(new MobEffectInstance(effect));
        return applied;
    }
}
