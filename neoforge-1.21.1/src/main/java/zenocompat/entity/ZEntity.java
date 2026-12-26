package zenocompat.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/** Base of plain entities on 1.21.1: 26.1's {@code hurtServer} and value IO saving. */
public abstract class ZEntity extends Entity {
    protected ZEntity(EntityType<?> type, Level level) {
        super(type, level);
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
        addAdditionalSaveData(TagValueIO.output(tag, level().registryAccess()));
    }

    protected abstract void addAdditionalSaveData(ValueOutput output);

    @Override
    public final void readAdditionalSaveData(CompoundTag tag) {
        readAdditionalSaveData(TagValueIO.input(tag, level().registryAccess()));
    }

    protected abstract void readAdditionalSaveData(ValueInput input);
}
