package zenocompat.item;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import zenocompat.ZItem;
import zenocompat.item.equipment.Equippable;

/**
 * An item that is worn but is not armor: 26.1 gives it an {@code equippable} component in its properties, 1.21.1
 * does it through {@link Equipable}. Using it swaps it with what the slot holds, like armor. The slot comes from the
 * properties ({@link ItemProps#withEquippable}); {@code ZReg.simpleItem} makes this class when they name one.
 */
public class ZEquippableItem extends ZItem implements Equipable {
    private final Equippable equippable;

    public ZEquippableItem(Properties properties) {
        super(properties);
        this.equippable = ItemProps.of(properties).equippable();
        if (equippable == null) throw new IllegalStateException("equippable item without an equippable component");
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return equippable.slot();
    }

    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return equippable.slot();
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return equippable.equipSound();
    }

    @Override
    public InteractionResult useItem(Level level, Player player, InteractionHand hand) {
        if (!equippable.swappable()) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        EquipmentSlot slot = equippable.slot();
        if (!player.canUseSlot(slot)) return InteractionResult.PASS;
        ItemStack worn = player.getItemBySlot(slot);
        if (EnchantmentHelper.has(worn, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) && !player.isCreative()
                || ItemStack.matches(held, worn)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) player.awardStat(Stats.ITEM_USED.get(this));
        ItemStack out = worn.isEmpty() ? held : worn.copyAndClear();
        ItemStack in = player.isCreative() ? held.copy() : held.copyAndClear();
        player.setItemSlot(slot, in);
        player.setItemInHand(hand, out);
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, LivingEntity entity) {
        return armorType == equippable.slot();
    }
}
