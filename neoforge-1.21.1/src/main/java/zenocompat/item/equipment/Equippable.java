package zenocompat.item.equipment;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import zenocompat.ZArmorItem;

/**
 * 26.1's {@code Equippable} component (1.21.1 implementation). 1.21.1 has no such component: an item is worn through
 * its class ({@link Equipable}, {@link ArmorItem}, NeoForge's {@code getEquipmentSlot}). The rules turn
 * {@code stack.get(DataComponents.EQUIPPABLE)} into {@link #of(ItemStack)}, which derives it from the item, and the
 * component given in item properties into {@link zenocompat.item.ItemProps#withEquippable}, which {@link ZArmorItem}
 * reads.
 */
public record Equippable(EquipmentSlot slot, Holder<SoundEvent> equipSound, Optional<ResourceKey<EquipmentAsset>> assetId,
                         Optional<ResourceLocation> cameraOverlay, Optional<HolderSet<EntityType<?>>> allowedEntities, boolean dispensable,
                         boolean swappable, boolean damageOnHurt, boolean equipOnInteract, boolean canBeSheared, Holder<SoundEvent> shearingSound) {
    public static Builder builder(EquipmentSlot slot) {
        return new Builder(slot);
    }

    public boolean canBeEquippedBy(Holder<EntityType<?>> type) {
        return allowedEntities.isEmpty() || allowedEntities.get().contains(type);
    }

    /** What 26.1's {@code stack.get(DataComponents.EQUIPPABLE)} would give: from the item on 1.21.1; null when not worn. */
    public static @Nullable Equippable of(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof ZArmorItem armor) return armor.equippable();
        EquipmentSlot slot = stack.getEquipmentSlot();
        Equipable equipable = Equipable.get(stack);
        if (slot == null && equipable != null) slot = equipable.getEquipmentSlot();
        if (slot == null) return null;
        Builder builder = builder(slot);
        if (equipable != null) builder.setEquipSound(equipable.getEquipSound());
        if (stack.getItem() instanceof ArmorItem armor) {
            armor.getMaterial().unwrapKey().ifPresent(key -> builder.setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, key.location())));
        }
        return builder.build();
    }

    public static class Builder {
        private final EquipmentSlot slot;
        private Holder<SoundEvent> equipSound = SoundEvents.ARMOR_EQUIP_GENERIC;
        private Optional<ResourceKey<EquipmentAsset>> assetId = Optional.empty();
        private Optional<ResourceLocation> cameraOverlay = Optional.empty();
        private Optional<HolderSet<EntityType<?>>> allowedEntities = Optional.empty();
        private boolean dispensable = true;
        private boolean swappable = true;
        private boolean damageOnHurt = true;
        private boolean equipOnInteract;
        private boolean canBeSheared;
        private Holder<SoundEvent> shearingSound = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.SHEEP_SHEAR);

        private Builder(EquipmentSlot slot) {
            this.slot = slot;
        }

        public Builder setEquipSound(Holder<SoundEvent> equipSound) {
            this.equipSound = equipSound;
            return this;
        }

        public Builder setAsset(ResourceKey<EquipmentAsset> assetId) {
            this.assetId = Optional.of(assetId);
            return this;
        }

        public Builder setCameraOverlay(ResourceLocation cameraOverlay) {
            this.cameraOverlay = Optional.of(cameraOverlay);
            return this;
        }

        public Builder setAllowedEntities(HolderSet<EntityType<?>> allowedEntities) {
            this.allowedEntities = Optional.of(allowedEntities);
            return this;
        }

        public Builder setDispensable(boolean dispensable) {
            this.dispensable = dispensable;
            return this;
        }

        public Builder setSwappable(boolean swappable) {
            this.swappable = swappable;
            return this;
        }

        public Builder setDamageOnHurt(boolean damageOnHurt) {
            this.damageOnHurt = damageOnHurt;
            return this;
        }

        public Builder setEquipOnInteract(boolean equipOnInteract) {
            this.equipOnInteract = equipOnInteract;
            return this;
        }

        public Builder setCanBeSheared(boolean canBeSheared) {
            this.canBeSheared = canBeSheared;
            return this;
        }

        public Builder setShearingSound(Holder<SoundEvent> shearingSound) {
            this.shearingSound = shearingSound;
            return this;
        }

        public Equippable build() {
            return new Equippable(slot, equipSound, assetId, cameraOverlay, allowedEntities, dispensable, swappable, damageOnHurt,
                    equipOnInteract, canBeSheared, shearingSound);
        }
    }
}
