package zenocompat.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/** Base of pathfinding mobs on 1.21.1: 26.1's server-side hooks (with the {@link ServerLevel} passed in) and value IO saving. */
public abstract class ZPathfinderMob extends PathfinderMob {
    protected ZPathfinderMob(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    // ---- damage: 26.1 calls hurtServer on the server and hurtClient on the client

    @Override
    public final boolean hurt(DamageSource source, float amount) {
        return level() instanceof ServerLevel server ? hurtServer(server, source, amount) : super.hurt(source, amount);
    }

    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    @Override
    public final boolean doHurtTarget(Entity target) {
        return level() instanceof ServerLevel server ? doHurtTarget(server, target) : super.doHurtTarget(target);
    }

    public boolean doHurtTarget(ServerLevel level, Entity target) {
        return super.doHurtTarget(target);
    }

    @Override
    public final boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return causeFallDamage((double) fallDistance, multiplier, source);
    }

    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return super.causeFallDamage((float) fallDistance, multiplier, source);
    }

    // ---- AI

    @Override
    protected final void customServerAiStep() {
        if (level() instanceof ServerLevel server) customServerAiStep(server);
    }

    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep();
    }

    // ---- saving

    @Override
    public final void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        addAdditionalSaveData(TagValueIO.output(tag, registries()));
    }

    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public final void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        readAdditionalSaveData(TagValueIO.input(tag, registries()));
    }

    protected void readAdditionalSaveData(ValueInput input) {}

    private HolderLookup.Provider registries() {
        return level().registryAccess();
    }
}
