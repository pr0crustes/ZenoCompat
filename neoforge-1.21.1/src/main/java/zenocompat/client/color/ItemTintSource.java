package zenocompat.client.color;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 26.1's tint of one tint index of an item. 1.21.1 has no item model definitions, so the port tool writes each item's
 * tint list (the {@code tints} of its definition) to {@code assets/<mod id>/zenocompat/item_tints.json}; at 1.21.1's
 * item color event every listed item gets one {@code ItemColor} whose tint index {@code i} is source {@code i}. Types
 * are registered through {@link ItemTintSourcesEvent}.
 */
public interface ItemTintSource {
    int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner);

    MapCodec<? extends ItemTintSource> type();
}
