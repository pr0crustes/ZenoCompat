package zenocompat.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/**
 * Base of the addon's monsters on 1.21.1: 26.1's server-side hooks (with the {@link ServerLevel} passed in), value IO
 * saving and {@link #isLookingAtMe} over 1.21.1's.
 */
public abstract class ZMonster extends Monster {
    protected ZMonster(EntityType<? extends Monster> type, Level level) {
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

    // ---- 26.1 LivingEntity.isLookingAtMe

    /** True when {@code target} looks at this entity: within the cone at one of the heights, with a clear line. */
    public boolean isLookingAtMe(LivingEntity target, double coneSize, boolean adjustForDistance, boolean seeThroughTransparentBlocks, double... gazeHeights) {
        return isLookingAt(this, target, coneSize, adjustForDistance, seeThroughTransparentBlocks, gazeHeights);
    }

    /** {@link #isLookingAtMe} for any entity {@code self}. */
    public static boolean isLookingAt(Entity self, LivingEntity target, double coneSize, boolean adjustForDistance, boolean seeThroughTransparentBlocks, double... gazeHeights) {
        Vec3 look = target.getViewVector(1.0F).normalize();
        for (double gazeHeight : gazeHeights) {
            Vec3 dir = new Vec3(self.getX() - target.getX(), gazeHeight - target.getEyeY(), self.getZ() - target.getZ());
            double dist = dir.length();
            if (look.dot(dir.normalize()) <= 1.0 - coneSize / (adjustForDistance ? dist : 1.0)) continue;
            // 26.1's LivingEntity.hasLineOfSight: the same level and within 128 blocks
            if (target.level() != self.level()) continue;
            Vec3 from = new Vec3(target.getX(), target.getEyeY(), target.getZ());
            Vec3 to = new Vec3(self.getX(), gazeHeight, self.getZ());
            if (to.distanceTo(from) > 128.0) continue;
            ClipContext.Block shape = seeThroughTransparentBlocks ? ClipContext.Block.VISUAL : ClipContext.Block.COLLIDER;
            if (self.level().clip(new ClipContext(from, to, shape, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }
}
