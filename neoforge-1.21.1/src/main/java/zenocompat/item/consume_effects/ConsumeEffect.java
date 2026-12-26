package zenocompat.item.consume_effects;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 26.1's {@code ConsumeEffect}: something a consumable does when it is used up (on the server). */
public interface ConsumeEffect {
    boolean apply(Level level, ItemStack stack, LivingEntity user);
}
