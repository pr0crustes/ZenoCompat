package zenocompat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;

/**
 * Small stand-ins that ported code reaches through a {@code zenocompat.} name, which no local variable can shadow
 * (a field called {@code net} breaks a rewrite that spells out {@code net.minecraft...}).
 */
public final class Worlds {
    /** The empty block getter and the origin: arguments of the block-state queries that 26.1 answers without a level. */
    public static final EmptyBlockGetter EMPTY = EmptyBlockGetter.INSTANCE;
    public static final BlockPos ORIGIN = BlockPos.ZERO;

    private Worlds() {}

    /** 26.1's {@code Entity.oldPosition()}: where the entity was at the start of the tick. */
    public static Vec3 oldPosition(Entity entity) {
        return new Vec3(entity.xo, entity.yo, entity.zo);
    }

    /**
     * 26.1's {@code getMaxLocalRawBrightness(pos)}: the brighter of the block light and the sky light minus the sky
     * darkening. On 26.1 the darkening comes from the sky light level attribute (15 unless a timeline or the dimension
     * lowers it), so a dimension with a fixed clock and no such attribute is never darkened. The converted dimension
     * type of a 26.1 fixed-time dimension carries a fixed time on 1.21.1, whose night value would darken the open
     * ground to a raw brightness of 4; a dimension with a fixed clock is read with no darkening here. Others (the
     * overworld) keep 1.21.1's own value, which follows the day, the rain and the thunder as on 26.1.
     */
    public static int maxLocalRawBrightness(LevelReader level, BlockPos pos) {
        return level.dimensionType().hasFixedTime() ? level.getMaxLocalRawBrightness(pos, 0) : level.getMaxLocalRawBrightness(pos);
    }
}
