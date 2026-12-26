package zenocompat;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.UseAnim;
import zenocompat.item.ItemProps;
import zenocompat.item.component.Consumable;

/**
 * Base of items: 26.1-shaped tooltip, use, attack and release hooks over 1.21.1's, and the enchantability given in
 * the properties ({@link ItemProps}).
 */
public class ZItem extends Item {
    private final int enchantable;
    private final ItemProps.Extras extras;

    public ZItem(Properties properties) {
        super(properties);
        this.extras = ItemProps.of(properties);
        this.enchantable = extras.enchantable();
    }

    /** The use effects given in the properties (26.1's USE_EFFECTS component), or null for the defaults. */
    public final @org.jetbrains.annotations.Nullable zenocompat.item.component.UseEffects useEffects() {
        return extras.useEffects();
    }

    @Override
    public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state, Level level, net.minecraft.core.BlockPos pos, Player player) {
        return extras.noCreativeBlockBreaking() && player.getAbilities().instabuild ? false : super.canAttackBlock(state, level, pos, player);
    }

    @Override
    public final void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        appendHoverText(stack, context, TooltipDisplay.DEFAULT, lines::add, flag);
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {}

    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemResults.holder(useItem(level, player, hand), player.getItemInHand(hand));
    }

    /** 26.1's {@code Item.use}: starts using a consumable that is not food (food starts by itself). */
    public InteractionResult useItem(Level level, Player player, InteractionHand hand) {
        Consumable consumable = extras.consumable();
        ItemStack stack = player.getItemInHand(hand);
        if (consumable != null && stack.getFoodProperties(player) == null) {
            if (consumable.consumeTicks() <= 0) {
                consumable.onConsume(level, player, stack);
                return InteractionResult.CONSUME;
            }
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        return super.use(level, player, hand).getResult();
    }

    // ---- 26.1's consumable component (ItemProps.withConsumable / withFood)

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        Consumable consumable = extras.consumable();
        if (consumable != null && stack.getFoodProperties(entity) == null) return consumable.onConsume(level, entity, stack);
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        Consumable consumable = extras.consumable();
        return consumable != null ? consumable.consumeTicks() : super.getUseDuration(stack, entity);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        Consumable consumable = extras.consumable();
        return consumable != null ? consumable.animation() : super.getUseAnimation(stack);
    }

    @Override
    public SoundEvent getEatingSound() {
        Consumable consumable = extras.consumable();
        return consumable != null ? consumable.sound() : super.getEatingSound();
    }

    @Override
    public SoundEvent getDrinkingSound() {
        Consumable consumable = extras.consumable();
        return consumable != null ? consumable.sound() : super.getDrinkingSound();
    }

    /** 26.1's repairable component. */
    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack candidate) {
        return extras.hasRepair() ? extras.repairs(candidate) : super.isValidRepairItem(stack, candidate);
    }

    /**
     * 1.21.1 runs {@code postHurtEnemy} only after a true here; 26.1 always does. 26.1 also wears an item with the
     * {@code WEAPON} component by its damage per attack after a hit (tools 2, swords 1); 1.21.1 leaves that to the item.
     */
    @Override
    public final boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        hurtEnemyItem(stack, target, attacker);
        zenocompat.item.component.Weapon weapon = extras.weapon();
        if (weapon != null && weapon.itemDamagePerAttack() > 0)
            stack.hurtAndBreak(weapon.itemDamagePerAttack(), attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        return true;
    }

    /**
     * 26.1 disables a shield for the seconds of the {@code WEAPON} component's {@code disableBlockingForSeconds} when
     * that is above 0 (axes 5); 1.21.1 asks this hook, which only axes answer. {@link zenocompat.item.Shields} gives
     * the seconds themselves.
     */
    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return disableBlockingSeconds() > 0 || super.canDisableShield(stack, shield, entity, attacker);
    }

    /** The {@code WEAPON} component's seconds a hit with this item disables a shield (0 when it has none). */
    public final float disableBlockingSeconds() {
        zenocompat.item.component.Weapon weapon = extras.weapon();
        return weapon == null ? 0.0F : weapon.disableBlockingForSeconds();
    }

    /** 26.1's {@code Item.hurtEnemy} (returns nothing). */
    public void hurtEnemyItem(ItemStack stack, LivingEntity target, LivingEntity attacker) {}

    @Override
    public final void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        releaseUsingItem(stack, level, entity, remainingTime);
    }

    /** 26.1's {@code Item.releaseUsing}; its result (apply the after-use components) has no meaning on 1.21.1. */
    public boolean releaseUsingItem(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        return false;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantable > 0 ? enchantable : super.getEnchantmentValue();
    }

    /** 26.1: enchantable properties make an item enchantable without durability (one per stack). */
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return enchantable > 0 ? stack.getMaxStackSize() == 1 : super.isEnchantable(stack);
    }

    @Override
    public final void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level instanceof ServerLevel server) inventoryTick(stack, server, entity, ItemHooks.equipmentSlot(entity, stack));
    }

    /** 26.1's {@code Item.inventoryTick}: server only, with the equipment slot holding the stack (null elsewhere). */
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {}
}
