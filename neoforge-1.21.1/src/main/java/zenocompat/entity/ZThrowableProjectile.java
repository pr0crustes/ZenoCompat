package zenocompat.entity;

import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/** Base of thrown projectiles on 1.21.1: 26.1's {@code hurtServer} and value IO saving. */
public abstract class ZThrowableProjectile extends ThrowableProjectile {
    protected ZThrowableProjectile(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    protected ZThrowableProjectile(EntityType<? extends ThrowableProjectile> type, double x, double y, double z, Level level) {
        super(type, x, y, z, level);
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
