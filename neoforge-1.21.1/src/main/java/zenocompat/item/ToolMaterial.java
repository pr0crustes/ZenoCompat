package zenocompat.item;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;

/**
 * 26.1's {@code ToolMaterial}, which is also a 1.21.1 {@link Tier} (so it goes into 1.21.1's tool item constructors).
 * 26.1's {@code properties.sword/pickaxe/axe/shovel/hoe(material, damage, speed)} are the static methods here: the
 * durability, repair items, enchantability, the tool component and the attack attributes. The tag of the vanilla
 * materials' repair items (26.1's {@code ItemTags.*_TOOL_MATERIALS}) are the common ingot and gem tags.
 */
public record ToolMaterial(TagKey<Block> incorrectBlocksForDrops, int durability, float speed, float attackDamageBonus, int enchantmentValue,
                           TagKey<Item> repairItems) implements Tier {
    public static final TagKey<Item> WOODEN_TOOL_MATERIALS = ItemTags.PLANKS;
    public static final TagKey<Item> STONE_TOOL_MATERIALS = ItemTags.STONE_TOOL_MATERIALS;
    public static final TagKey<Item> IRON_TOOL_MATERIALS = Tags.Items.INGOTS_IRON;
    public static final TagKey<Item> GOLD_TOOL_MATERIALS = Tags.Items.INGOTS_GOLD;
    public static final TagKey<Item> DIAMOND_TOOL_MATERIALS = Tags.Items.GEMS_DIAMOND;
    public static final TagKey<Item> NETHERITE_TOOL_MATERIALS = Tags.Items.INGOTS_NETHERITE;

    public static final ToolMaterial WOOD = new ToolMaterial(BlockTags.INCORRECT_FOR_WOODEN_TOOL, 59, 2.0F, 0.0F, 15, WOODEN_TOOL_MATERIALS);
    public static final ToolMaterial STONE = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 131, 4.0F, 1.0F, 5, STONE_TOOL_MATERIALS);
    public static final ToolMaterial IRON = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 250, 6.0F, 2.0F, 14, IRON_TOOL_MATERIALS);
    public static final ToolMaterial DIAMOND = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1561, 8.0F, 3.0F, 10, DIAMOND_TOOL_MATERIALS);
    public static final ToolMaterial GOLD = new ToolMaterial(BlockTags.INCORRECT_FOR_GOLD_TOOL, 32, 12.0F, 0.0F, 22, GOLD_TOOL_MATERIALS);
    public static final ToolMaterial NETHERITE = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2031, 9.0F, 4.0F, 15, NETHERITE_TOOL_MATERIALS);

    // ---- 1.21.1 Tier

    @Override
    public int getUses() {
        return durability;
    }

    @Override
    public float getSpeed() {
        return speed;
    }

    @Override
    public float getAttackDamageBonus() {
        return attackDamageBonus;
    }

    @Override
    public TagKey<Block> getIncorrectBlocksForDrops() {
        return incorrectBlocksForDrops;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(repairItems);
    }

    // ---- 26.1 Item.Properties tool methods

    public static Item.Properties pickaxe(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return material.applyToolProperties(properties, BlockTags.MINEABLE_WITH_PICKAXE, attackDamage, attackSpeed);
    }

    public static Item.Properties axe(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return material.applyToolProperties(properties, BlockTags.MINEABLE_WITH_AXE, attackDamage, attackSpeed);
    }

    public static Item.Properties shovel(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return material.applyToolProperties(properties, BlockTags.MINEABLE_WITH_SHOVEL, attackDamage, attackSpeed);
    }

    public static Item.Properties hoe(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return material.applyToolProperties(properties, BlockTags.MINEABLE_WITH_HOE, attackDamage, attackSpeed);
    }

    public static Item.Properties sword(Item.Properties properties, ToolMaterial material, float attackDamage, float attackSpeed) {
        return material.applySwordProperties(properties, attackDamage, attackSpeed);
    }

    private Item.Properties applyCommonProperties(Item.Properties properties) {
        properties.durability(durability);
        ItemProps.withRepairable(properties, repairItems);
        return ItemProps.withEnchantable(properties, enchantmentValue);
    }

    public Item.Properties applyToolProperties(Item.Properties properties, TagKey<Block> minesEfficiently, float attackDamage, float attackSpeed) {
        ItemProps.withWeapon(properties, new zenocompat.item.component.Weapon(2));   // 26.1: a tool wears by 2 a hit
        return applyCommonProperties(properties)
                .component(DataComponents.TOOL, new Tool(List.of(Tool.Rule.deniesDrops(incorrectBlocksForDrops), Tool.Rule.minesAndDrops(minesEfficiently, speed)), 1.0F, 1))
                .attributes(attributes(attackDamage, attackSpeed));
    }

    public Item.Properties applySwordProperties(Item.Properties properties, float attackDamage, float attackSpeed) {
        ItemProps.withWeapon(properties, new zenocompat.item.component.Weapon(1));   // 26.1: a sword wears by 1 a hit
        ItemProps.withoutCreativeBlockBreaking(properties);   // 26.1's Tool.canDestroyBlocksInCreative = false (ZItem.canAttackBlock)
        return applyCommonProperties(properties)
                // 26.1's SWORD_INSTANTLY_MINES tag (bamboo) as a block list: 1.21.1 has no such tag
                .component(DataComponents.TOOL, new Tool(List.of(Tool.Rule.minesAndDrops(List.of(Blocks.COBWEB), 15.0F),
                        Tool.Rule.overrideSpeed(List.of(Blocks.BAMBOO, Blocks.BAMBOO_SAPLING), Float.MAX_VALUE),
                        Tool.Rule.overrideSpeed(BlockTags.SWORD_EFFICIENT, 1.5F)), 1.0F, 2))
                .attributes(attributes(attackDamage, attackSpeed));
    }

    private ItemAttributeModifiers attributes(float attackDamage, float attackSpeed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage + attackDamageBonus,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }
}
