package zenocompat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Helpers of the 26.1-shaped item hooks in {@link ZItem} and {@link ZArmorItem}. */
final class ItemHooks {
    private ItemHooks() {}

    /** The equipment slot (hands, armor, body) holding this very stack, or null (26.1's inventoryTick argument). */
    static @Nullable EquipmentSlot equipmentSlot(Entity entity, ItemStack stack) {
        if (entity instanceof LivingEntity living) {
            for (EquipmentSlot slot : EquipmentSlot.values()) if (living.getItemBySlot(slot) == stack) return slot;
        }
        return null;
    }
}
