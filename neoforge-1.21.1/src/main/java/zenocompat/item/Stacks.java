package zenocompat.item;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;
import zenocompat.ZArmorItem;
import zenocompat.ZItem;

/** 26.1 item stack methods that 1.21.1 lacks. */
public final class Stacks {
    private Stacks() {}

    /** {@code stack.nextDamageWillBreak()}: one more point of damage and the item breaks. */
    public static boolean nextDamageWillBreak(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    /** {@code stack.hurtWithoutBreaking(amount, player)}: wears the item down, but leaves it at one point of durability. */
    public static void hurtWithoutBreaking(ItemStack stack, int amount, Player player) {
        if (!stack.isDamageableItem() || player.hasInfiniteMaterials()) return;
        stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + amount));
    }

    /** 26.1's {@code ItemAttributeModifiers.compute(attribute, base, slot)}: only the modifiers of that attribute (1.21.1's sums them all). */
    public static double computeAttribute(ItemAttributeModifiers modifiers, Holder<Attribute> attribute, double base, EquipmentSlot slot) {
        double value = base;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.slot().test(slot) && entry.attribute().equals(attribute)) {
                double amount = entry.modifier().amount();
                value += switch (entry.modifier().operation()) {
                    case ADD_VALUE -> amount;
                    case ADD_MULTIPLIED_BASE -> amount * base;
                    case ADD_MULTIPLIED_TOTAL -> amount * value;
                };
            }
        }
        return value;
    }

    /** 26.1's {@code item.releaseUsing(stack, level, entity, remaining)} (returns whether it did something); void on 1.21.1. */
    public static boolean releaseUsing(ItemStack stack, net.minecraft.world.level.Level level, LivingEntity entity, int remainingTime) {
        if (stack.getItem() instanceof ZItem item) return item.releaseUsingItem(stack, level, entity, remainingTime);
        if (stack.getItem() instanceof ZArmorItem item) return item.releaseUsingItem(stack, level, entity, remainingTime);
        stack.getItem().releaseUsing(stack, level, entity, remainingTime);
        return false;
    }

    /** 26.1's {@code item.inventoryTick(stack, level, owner, slot)}: server side, with the slot holding the stack. */
    public static void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (stack.getItem() instanceof ZItem item) item.inventoryTick(stack, level, owner, slot);
        else if (stack.getItem() instanceof ZArmorItem item) item.inventoryTick(stack, level, owner, slot);
        else stack.getItem().inventoryTick(stack, level, owner, slot == null ? 0 : slot.getIndex(), slot == EquipmentSlot.MAINHAND);
    }
}
