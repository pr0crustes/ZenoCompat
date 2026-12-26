package zenocompat.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** 26.1's server-side effect tick on 1.21.1. */
public abstract class ZMobEffect extends MobEffect {
    protected ZMobEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public final boolean applyEffectTick(LivingEntity entity, int amplifier) {
        return !(entity.level() instanceof ServerLevel server) || applyEffectTick(server, entity, amplifier);
    }

    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        return true;
    }
}
