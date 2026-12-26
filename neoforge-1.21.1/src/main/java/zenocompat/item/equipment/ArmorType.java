package zenocompat.item.equipment;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;

/** 26.1's {@code ArmorType} (1.21.1 implementation, over {@link ArmorItem.Type}). */
public enum ArmorType implements StringRepresentable {
    HELMET(EquipmentSlot.HEAD, 11, "helmet"),
    CHESTPLATE(EquipmentSlot.CHEST, 16, "chestplate"),
    LEGGINGS(EquipmentSlot.LEGS, 15, "leggings"),
    BOOTS(EquipmentSlot.FEET, 13, "boots"),
    BODY(EquipmentSlot.BODY, 16, "body");

    public static final Codec<ArmorType> CODEC = StringRepresentable.fromValues(ArmorType::values);
    private final EquipmentSlot slot;
    private final String name;
    private final int unitDurability;

    ArmorType(EquipmentSlot slot, int unitDurability, String name) {
        this.slot = slot;
        this.name = name;
        this.unitDurability = unitDurability;
    }

    public int getDurability(int multiplier) {
        return unitDurability * multiplier;
    }

    public EquipmentSlot getSlot() {
        return slot;
    }

    public String getName() {
        return name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The 1.21.1 armor type of the same slot. */
    public ArmorItem.Type toVanilla() {
        return ArmorItem.Type.valueOf(name());
    }

    /** The armor type worn in {@code slot}, or null for hands. */
    public static ArmorType bySlot(EquipmentSlot slot) {
        for (ArmorType type : values()) if (type.slot == slot) return type;
        return null;
    }
}
