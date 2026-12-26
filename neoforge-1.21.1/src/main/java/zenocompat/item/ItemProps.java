package zenocompat.item;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import zenocompat.item.component.Consumable;
import zenocompat.item.component.UseEffects;
import zenocompat.item.component.Weapon;
import zenocompat.item.equipment.ArmorMaterial;
import zenocompat.item.equipment.ArmorType;
import zenocompat.item.equipment.Equippable;
import zenocompat.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import zenocompat.item.consume_effects.ConsumeEffect;

/**
 * Item properties that 1.21.1's {@link Item.Properties} cannot hold (26.1 keeps them as components): enchantability,
 * the equippable component, armor, use effects and weapon. The rules turn the 26.1 calls into these methods, which
 * keep the values beside the properties object until the item is built from it; {@link zenocompat.ZItem} and
 * {@link zenocompat.ZArmorItem} read them in their constructors.
 */
public final class ItemProps {
    private static final Map<Item.Properties, Extras> EXTRAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Extras NONE = new Extras();

    private ItemProps() {}

    /** What was set for {@code properties} (never null). */
    public static Extras of(Item.Properties properties) {
        return EXTRAS.getOrDefault(properties, NONE);
    }

    private static Extras extras(Item.Properties properties) {
        return EXTRAS.computeIfAbsent(properties, p -> new Extras());
    }

    /** 26.1's {@code properties.enchantable(value)}. */
    public static Item.Properties withEnchantable(Item.Properties properties, int value) {
        extras(properties).enchantable = value;
        return properties;
    }

    /** 26.1's {@code properties.component(DataComponents.EQUIPPABLE, equippable)}. */
    public static Item.Properties withEquippable(Item.Properties properties, Equippable equippable) {
        extras(properties).equippable = equippable;
        return properties;
    }

    /** 26.1's {@code properties.equippable(slot)}. */
    public static Item.Properties withEquippable(Item.Properties properties, net.minecraft.world.entity.EquipmentSlot slot) {
        return withEquippable(properties, Equippable.builder(slot).build());
    }

    /** 26.1's {@code properties.equippableUnswappable(slot)}: worn by a block, not by using the item. */
    public static Item.Properties withEquippableUnswappable(Item.Properties properties, net.minecraft.world.entity.EquipmentSlot slot) {
        return withEquippable(properties, Equippable.builder(slot).setSwappable(false).build());
    }

    /** 26.1's {@code properties.component(DataComponents.USE_EFFECTS, effects)}: kept, no effect on 1.21.1. */
    public static Item.Properties withUseEffects(Item.Properties properties, UseEffects effects) {
        extras(properties).useEffects = effects;
        return properties;
    }

    /** 26.1's tool component with {@code canDestroyBlocksInCreative = false} (swords): {@link zenocompat.ZItem} refuses block breaking by a creative player. */
    public static Item.Properties withoutCreativeBlockBreaking(Item.Properties properties) {
        extras(properties).noCreativeBlockBreaking = true;
        return properties;
    }

    /** 26.1's {@code properties.component(DataComponents.WEAPON, weapon)}: {@link zenocompat.ZItem} wears the item by it on each hit. */
    public static Item.Properties withWeapon(Item.Properties properties, Weapon weapon) {
        extras(properties).weapon = weapon;
        return properties;
    }

    /** 26.1's {@code properties.humanoidArmor(material, type)}: durability, attributes, enchantability, equippable, repair. */
    public static Item.Properties withHumanoidArmor(Item.Properties properties, ArmorMaterial material, ArmorType type) {
        properties.durability(type.getDurability(material.durability())).attributes(material.createAttributes(type));
        withEnchantable(properties, material.enchantmentValue());
        withEquippable(properties, Equippable.builder(type.getSlot()).setEquipSound(material.equipSound()).setAsset(material.assetId()).build());
        extras(properties).armorMaterial = material;
        return properties;
    }

    /** 26.1's {@code properties.useItemDescriptionPrefix()}: a block item named as an item ({@link zenocompat.ZBlockItem}). */
    public static Item.Properties withItemDescriptionPrefix(Item.Properties properties) {
        extras(properties).itemDescriptionPrefix = true;
        return properties;
    }

    /** 26.1's {@code properties.repairable(tag)}: {@link zenocompat.ZItem} repairs with the tag's items. */
    public static Item.Properties withRepairable(Item.Properties properties, TagKey<Item> items) {
        extras(properties).repairTag = items;
        return properties;
    }

    /** 26.1's {@code properties.repairable(item)}. */
    public static Item.Properties withRepairable(Item.Properties properties, ItemLike item) {
        extras(properties).repairItem = item;
        return properties;
    }

    /** 26.1's {@code properties.component(DataComponents.CONSUMABLE, consumable)}: {@link zenocompat.ZItem} uses it up. */
    public static Item.Properties withConsumable(Item.Properties properties, Consumable consumable) {
        extras(properties).consumable = consumable;
        return properties;
    }

    /** {@code properties.food(food)}, the same on both versions (the rule for the two-argument form catches it too). */
    public static Item.Properties withFood(Item.Properties properties, FoodProperties food) {
        return properties.food(food);
    }

    /**
     * 26.1's {@code properties.food(food, consumable)}: 1.21.1 food carries the eating time and the status effects
     * itself, so they move into the food; the animation and sound stay with the consumable.
     */
    public static Item.Properties withFood(Item.Properties properties, FoodProperties food, Consumable consumable) {
        List<FoodProperties.PossibleEffect> effects = new ArrayList<>(food.effects());
        for (ConsumeEffect effect : consumable.onConsumeEffects()) {
            if (effect instanceof ApplyStatusEffectsConsumeEffect apply) {
                apply.effects().forEach(e -> effects.add(new FoodProperties.PossibleEffect(() -> new net.minecraft.world.effect.MobEffectInstance(e),
                        apply.probability())));
            }
        }
        properties.food(new FoodProperties(food.nutrition(), food.saturation(), food.canAlwaysEat(), consumable.consumeSeconds(),
                food.usingConvertsTo(), List.copyOf(effects)));
        return withConsumable(properties, consumable);
    }

    /** 26.1's {@code properties.sword(material, damage, speed)}; the same for the other tool methods. */
    public static Item.Properties withSword(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return ToolMaterial.sword(properties, material, attackDamage, attackSpeed);
    }

    public static Item.Properties withPickaxe(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return ToolMaterial.pickaxe(properties, material, attackDamage, attackSpeed);
    }

    public static Item.Properties withAxe(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return ToolMaterial.axe(properties, material, attackDamage, attackSpeed);
    }

    public static Item.Properties withShovel(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return ToolMaterial.shovel(properties, material, attackDamage, attackSpeed);
    }

    public static Item.Properties withHoe(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return ToolMaterial.hoe(properties, material, attackDamage, attackSpeed);
    }

    public static final class Extras {
        private int enchantable;
        private @Nullable Equippable equippable;
        private @Nullable ArmorMaterial armorMaterial;
        private @Nullable UseEffects useEffects;
        private @Nullable Weapon weapon;
        private @Nullable Consumable consumable;
        private boolean itemDescriptionPrefix;
        private boolean noCreativeBlockBreaking;

        public boolean noCreativeBlockBreaking() {
            return noCreativeBlockBreaking;
        }

        public boolean itemDescriptionPrefix() {
            return itemDescriptionPrefix;
        }
        private @Nullable TagKey<Item> repairTag;
        private @Nullable ItemLike repairItem;

        public @Nullable Consumable consumable() {
            return consumable;
        }

        /** Whether {@code candidate} repairs the item (26.1's repairable component); false when none was set. */
        public boolean repairs(ItemStack candidate) {
            return repairTag != null && candidate.is(repairTag) || repairItem != null && candidate.is(repairItem.asItem());
        }

        public boolean hasRepair() {
            return repairTag != null || repairItem != null;
        }

        /** 0 when not enchantable through its properties. */
        public int enchantable() {
            return enchantable;
        }

        public @Nullable Equippable equippable() {
            return equippable;
        }

        public @Nullable ArmorMaterial armorMaterial() {
            return armorMaterial;
        }

        public @Nullable UseEffects useEffects() {
            return useEffects;
        }

        public @Nullable Weapon weapon() {
            return weapon;
        }
    }
}
