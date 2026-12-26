package zenocompat.item.equipment;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * 26.1's {@code ArmorMaterial} (1.21.1 implementation). {@link #toVanilla} makes the 1.21.1 material an
 * {@link ArmorItem} needs; 26.1's vanilla repair tags ({@code ItemTags.REPAIRS_*_ARMOR}, which 1.21.1 lacks) are the
 * constants below and repair with the vanilla item.
 */
public record ArmorMaterial(int durability, Map<ArmorType, Integer> defense, int enchantmentValue, Holder<SoundEvent> equipSound,
                            float toughness, float knockbackResistance, TagKey<Item> repairIngredient, ResourceKey<EquipmentAsset> assetId) {
    public static final TagKey<Item> REPAIRS_LEATHER_ARMOR = tag("repairs_leather_armor");
    public static final TagKey<Item> REPAIRS_CHAIN_ARMOR = tag("repairs_chain_armor");
    public static final TagKey<Item> REPAIRS_COPPER_ARMOR = tag("repairs_copper_armor");
    public static final TagKey<Item> REPAIRS_IRON_ARMOR = tag("repairs_iron_armor");
    public static final TagKey<Item> REPAIRS_GOLD_ARMOR = tag("repairs_gold_armor");
    public static final TagKey<Item> REPAIRS_DIAMOND_ARMOR = tag("repairs_diamond_armor");
    public static final TagKey<Item> REPAIRS_TURTLE_HELMET = tag("repairs_turtle_helmet");
    public static final TagKey<Item> REPAIRS_NETHERITE_ARMOR = tag("repairs_netherite_armor");
    public static final TagKey<Item> REPAIRS_WOLF_ARMOR = tag("repairs_wolf_armor");

    private static final Map<TagKey<Item>, Item> VANILLA_REPAIRS = Map.of(
            REPAIRS_LEATHER_ARMOR, Items.LEATHER, REPAIRS_CHAIN_ARMOR, Items.IRON_INGOT, REPAIRS_COPPER_ARMOR, Items.COPPER_INGOT,
            REPAIRS_IRON_ARMOR, Items.IRON_INGOT, REPAIRS_GOLD_ARMOR, Items.GOLD_INGOT, REPAIRS_DIAMOND_ARMOR, Items.DIAMOND,
            REPAIRS_TURTLE_HELMET, Items.TURTLE_SCUTE, REPAIRS_NETHERITE_ARMOR, Items.NETHERITE_INGOT, REPAIRS_WOLF_ARMOR, Items.ARMADILLO_SCUTE);

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace(name));
    }

    public ItemAttributeModifiers createAttributes(ArmorType type) {
        int defense = this.defense.getOrDefault(type, 0);
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder();
        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(type.getSlot());
        ResourceLocation modifierId = ResourceLocation.withDefaultNamespace("armor." + type.getName());
        modifiers.add(Attributes.ARMOR, new AttributeModifier(modifierId, defense, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        modifiers.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(modifierId, toughness, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        if (knockbackResistance > 0.0F) {
            modifiers.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(modifierId, knockbackResistance, AttributeModifier.Operation.ADD_VALUE), slotGroup);
        }
        return modifiers.build();
    }

    /** The 1.21.1 material: same defense, toughness, sound and repair; one layer named after the asset. */
    public Holder<net.minecraft.world.item.ArmorMaterial> toVanilla() {
        Map<ArmorItem.Type, Integer> vanillaDefense = new EnumMap<>(ArmorItem.Type.class);
        defense.forEach((type, value) -> vanillaDefense.put(type.toVanilla(), value));
        TagKey<Item> repair = repairIngredient;
        return Holder.direct(new net.minecraft.world.item.ArmorMaterial(vanillaDefense, enchantmentValue, equipSound, () -> repairIngredient(repair),
                List.of(new net.minecraft.world.item.ArmorMaterial.Layer(assetId.location())), toughness, knockbackResistance));
    }

    /** A 26.1 repair tag as a 1.21.1 ingredient: the vanilla repair tags become their item. */
    public static Ingredient repairIngredient(TagKey<Item> tag) {
        Item vanilla = VANILLA_REPAIRS.get(tag);
        return vanilla != null ? Ingredient.of(vanilla) : Ingredient.of(tag);
    }
}
