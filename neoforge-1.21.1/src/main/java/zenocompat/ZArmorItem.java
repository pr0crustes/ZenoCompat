package zenocompat;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import zenocompat.item.ItemProps;
import zenocompat.item.equipment.ArmorType;
import zenocompat.item.equipment.EquipmentAsset;
import zenocompat.item.equipment.Equippable;

/**
 * Base of worn items. On 26.1 any item is armor when its properties carry {@code humanoidArmor(..)} or an equippable
 * component; on 1.21.1 the armor layer only draws {@link ArmorItem}s, so a mod's armor classes extend this one (a rule
 * in the mod's own {@code rules.py}). The material, slot and asset come from those properties ({@link ItemProps}):
 * the 26.1 material when given, otherwise the equippable's slot and sound with no defense of its own (attributes come
 * from the properties). The texture is the 26.1 equipment asset's: {@code textures/entity/equipment/humanoid/<asset>.png}
 * and {@code humanoid_leggings/<asset>.png} (the asset's layer texture is taken to have the asset's name).
 * It carries the same 26.1-shaped hooks as {@link ZItem}.
 */
public class ZArmorItem extends ArmorItem {
    private final Equippable equippable;
    private final int enchantable;

    public ZArmorItem(Properties properties) {
        super(material(properties), type(properties), properties);
        this.equippable = ItemProps.of(properties).equippable();
        this.enchantable = ItemProps.of(properties).enchantable();
    }

    private static Equippable equippableOf(Properties properties) {
        Equippable equippable = ItemProps.of(properties).equippable();
        if (equippable == null) throw new IllegalStateException("armor item without humanoidArmor(..) or an equippable component");
        return equippable;
    }

    private static Type type(Properties properties) {
        ArmorType type = ArmorType.bySlot(equippableOf(properties).slot());
        if (type == null) throw new IllegalStateException("armor item equipped in a hand slot");
        return type.toVanilla();
    }

    private static Holder<ArmorMaterial> material(Properties properties) {
        ItemProps.Extras extras = ItemProps.of(properties);
        if (extras.armorMaterial() != null) return extras.armorMaterial().toVanilla();
        Equippable equippable = equippableOf(properties);
        List<ArmorMaterial.Layer> layers = equippable.assetId().map(id -> List.of(new ArmorMaterial.Layer(id.location()))).orElse(List.of());
        return Holder.direct(new ArmorMaterial(java.util.Map.of(), extras.enchantable(), equippable.equipSound(), () -> Ingredient.EMPTY,
                layers, 0.0F, 0.0F));
    }

    /** What 26.1's {@code DataComponents.EQUIPPABLE} holds for this item. */
    public Equippable equippable() {
        return equippable;
    }

    @Override
    public @Nullable ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        if (equippable.assetId().isEmpty()) return null;
        ResourceKey<EquipmentAsset> asset = equippable.assetId().get();
        ResourceLocation id = asset.location();
        return id.withPath("textures/entity/equipment/" + (innerModel ? "humanoid_leggings/" : "humanoid/") + id.getPath() + ".png");
    }

    @Override
    public final void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        appendHoverText(stack, context, TooltipDisplay.DEFAULT, lines::add, flag);
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {}

    /** Equipping on use stays 1.21.1's unless a subclass has its own 26.1 {@code use} ({@link #useItem}). */
    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResult result = useItem(level, player, hand);
        return result == null ? super.use(level, player, hand) : ItemResults.holder(result, player.getItemInHand(hand));
    }

    /** 26.1's {@code Item.use}; null (the default) equips the piece like 1.21.1 armor. */
    public @Nullable InteractionResult useItem(Level level, Player player, InteractionHand hand) {
        return null;
    }

    @Override
    public final boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        hurtEnemyItem(stack, target, attacker);
        return true;
    }

    /** 26.1's {@code Item.hurtEnemy}. */
    public void hurtEnemyItem(ItemStack stack, LivingEntity target, LivingEntity attacker) {}

    @Override
    public final void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        releaseUsingItem(stack, level, entity, remainingTime);
    }

    /** 26.1's {@code Item.releaseUsing}. */
    public boolean releaseUsingItem(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        return false;
    }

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
