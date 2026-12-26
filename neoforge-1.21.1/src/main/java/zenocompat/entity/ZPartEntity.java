package zenocompat.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.entity.PartEntity;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/** Base of entity parts on 1.21.1: 26.1's {@code hurtServer} and value IO saving (as {@link ZEntity}). */
public abstract class ZPartEntity<T extends Entity> extends PartEntity<T> {
    protected ZPartEntity(T parent) {
        super(parent);
    }

    @Override
    public final boolean hurt(DamageSource source, float amount) {
        return level() instanceof ServerLevel server ? hurtServer(server, source, amount) : super.hurt(source, amount);
    }

    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    @Override
    public final void addAdditionalSaveData(CompoundTag tag) {
        addAdditionalSaveData(TagValueIO.output(tag, level().registryAccess()));
    }

    protected abstract void addAdditionalSaveData(ValueOutput output);

    @Override
    public final void readAdditionalSaveData(CompoundTag tag) {
        readAdditionalSaveData(TagValueIO.input(tag, level().registryAccess()));
    }

    protected abstract void readAdditionalSaveData(ValueInput input);
}
