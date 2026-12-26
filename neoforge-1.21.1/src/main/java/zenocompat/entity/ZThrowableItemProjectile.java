package zenocompat.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/** Base of thrown item projectiles on 1.21.1: 26.1's constructors (with the item), {@code hurtServer} and value IO saving. */
public abstract class ZThrowableItemProjectile extends ThrowableItemProjectile {
    protected ZThrowableItemProjectile(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    protected ZThrowableItemProjectile(EntityType<? extends ThrowableItemProjectile> type, double x, double y, double z, Level level, ItemStack item) {
        super(type, x, y, z, level);
        setItem(item);
    }

    protected ZThrowableItemProjectile(EntityType<? extends ThrowableItemProjectile> type, LivingEntity owner, Level level, ItemStack item) {
        super(type, owner, level);
        setItem(item);
    }

    // ---- damage: 26.1 calls hurtServer on the server

    @Override
    public final boolean hurt(DamageSource source, float amount) {
        return level() instanceof ServerLevel server ? hurtServer(server, source, amount) : super.hurt(source, amount);
    }

    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    // ---- saving

    @Override
    public final void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        addAdditionalSaveData(TagValueIO.output(tag, level().registryAccess()));
    }

    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public final void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        readAdditionalSaveData(TagValueIO.input(tag, level().registryAccess()));
    }

    protected void readAdditionalSaveData(ValueInput input) {}
}
