package zenocompat.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/** Base of powered projectiles on 1.21.1: 26.1's {@code hurtServer} and value IO saving. */
public abstract class ZAbstractHurtingProjectile extends AbstractHurtingProjectile {
    protected ZAbstractHurtingProjectile(EntityType<? extends AbstractHurtingProjectile> type, Level level) {
        super(type, level);
    }

    protected ZAbstractHurtingProjectile(EntityType<? extends AbstractHurtingProjectile> type, double x, double y, double z, Vec3 direction, Level level) {
        super(type, x, y, z, direction, level);
    }

    protected ZAbstractHurtingProjectile(EntityType<? extends AbstractHurtingProjectile> type, LivingEntity owner, Vec3 direction, Level level) {
        super(type, owner, direction, level);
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
