package zenocompat.item.component;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import zenocompat.item.consume_effects.ConsumeEffect;

/**
 * 26.1's {@code Consumable} component: how long an item takes to use up, its animation and sound, and what it does
 * then. On 1.21.1 it is kept beside the item's properties ({@link zenocompat.item.ItemProps}); {@link zenocompat.ZItem}
 * uses it for items that are not food, and food takes its time and status effects into its {@code FoodProperties}.
 */
public record Consumable(float consumeSeconds, UseAnim animation, SoundEvent sound, boolean hasConsumeParticles, List<ConsumeEffect> onConsumeEffects) {
    public static final float DEFAULT_CONSUME_SECONDS = 1.6F;

    public static Builder builder() {
        return new Builder();
    }

    public int consumeTicks() {
        return (int) (consumeSeconds * 20.0F);
    }

    /** Uses up one item: sound, stats, the consume effects (server), the game event (1.21.1 draws the particles of eating and drinking itself). */
    public ItemStack onConsume(Level level, LivingEntity user, ItemStack stack) {
        user.playSound(sound, animation == UseAnim.DRINK ? 0.5F : 1.0F, 1.0F);
        if (user instanceof ServerPlayer player) {
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
        }
        if (!level.isClientSide()) onConsumeEffects.forEach(effect -> effect.apply(level, stack, user));
        user.gameEvent(animation == UseAnim.DRINK ? GameEvent.DRINK : GameEvent.EAT);
        stack.consume(1, user);
        return stack;
    }

    public static class Builder {
        private float consumeSeconds = DEFAULT_CONSUME_SECONDS;
        private UseAnim animation = UseAnim.EAT;
        private SoundEvent sound = SoundEvents.GENERIC_EAT;
        private boolean hasConsumeParticles = true;
        private final List<ConsumeEffect> onConsumeEffects = new ArrayList<>();

        public Builder consumeSeconds(float consumeSeconds) {
            this.consumeSeconds = consumeSeconds;
            return this;
        }

        public Builder animation(UseAnim animation) {
            this.animation = animation;
            return this;
        }

        public Builder sound(SoundEvent sound) {
            this.sound = sound;
            return this;
        }

        public Builder sound(Holder<SoundEvent> sound) {
            return sound(sound.value());
        }

        public Builder hasConsumeParticles(boolean hasConsumeParticles) {
            this.hasConsumeParticles = hasConsumeParticles;
            return this;
        }

        public Builder onConsume(ConsumeEffect effect) {
            onConsumeEffects.add(effect);
            return this;
        }

        public Consumable build() {
            return new Consumable(consumeSeconds, animation, sound, hasConsumeParticles, List.copyOf(onConsumeEffects));
        }
    }
}
