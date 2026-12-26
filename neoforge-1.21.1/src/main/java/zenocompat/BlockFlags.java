package zenocompat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Carries the {@code setBlock} flags to the removal hooks. 26.1's {@code LevelChunk.setBlockState} runs
 * {@code preRemoveSideEffects} only without {@link #SKIP_BLOCK_ENTITY_SIDEEFFECTS} and
 * {@code affectNeighborsAfterRemoval} only with {@code UPDATE_NEIGHBORS} (or a piston move), but 1.21.1's
 * {@code onRemove} gets no flags. The port rules send a mod's {@code level.setBlock(pos, state, flags)} through
 * {@link #setBlock}, which records the flags for that position around the 1.21.1 call; the removal hooks of
 * {@link ZBlock}, {@link ZEntityBlock} and {@link ZHorizontalDirectionalBlock} read them. A removal nobody
 * recorded (a vanilla call, {@code removeBlock}, {@code destroyBlock}, {@code setBlockAndUpdate}) has
 * {@code UPDATE_ALL}, which is what those calls use.
 */
public final class BlockFlags {
    /** 26.1's {@code Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS}. */
    public static final int SKIP_BLOCK_ENTITY_SIDEEFFECTS = 256;
    private static final int UPDATE_NEIGHBORS = 1;
    private static final int UPDATE_ALL = 3;

    private record Pending(long pos, int flags) {}

    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();

    private BlockFlags() {}

    /** {@code level.setBlock(pos, state, flags)}, with the flags visible to the removal hooks while it runs. */
    public static boolean setBlock(LevelWriter level, BlockPos pos, BlockState state, int flags) {
        Pending previous = PENDING.get();
        PENDING.set(new Pending(pos.asLong(), flags));
        try {
            discardContents(level, pos, state, flags);
            return level.setBlock(pos, state, flags);
        } finally {
            restore(previous);
        }
    }

    /** {@code level.setBlock(pos, state, flags, recursionLeft)}, see {@link #setBlock(LevelWriter, BlockPos, BlockState, int)}. */
    public static boolean setBlock(LevelWriter level, BlockPos pos, BlockState state, int flags, int recursionLeft) {
        Pending previous = PENDING.get();
        PENDING.set(new Pending(pos.asLong(), flags));
        try {
            discardContents(level, pos, state, flags);
            return level.setBlock(pos, state, flags, recursionLeft);
        } finally {
            restore(previous);
        }
    }

    /**
     * Vanilla's 1.21.1 containers drop their contents from {@code onRemove} whatever the flags say; 26.1 drops nothing
     * with {@link #SKIP_BLOCK_ENTITY_SIDEEFFECTS}. The contents go with the block entity, so they are cleared first.
     */
    private static void discardContents(LevelWriter level, BlockPos pos, BlockState state, int flags) {
        if ((flags & SKIP_BLOCK_ENTITY_SIDEEFFECTS) == 0 || !(level instanceof BlockGetter blocks)) return;
        BlockState old = blocks.getBlockState(pos);
        if (old.hasBlockEntity() && !old.is(state.getBlock())) Clearable.tryClear(blocks.getBlockEntity(pos));
    }

    private static void restore(Pending previous) {
        if (previous == null) PENDING.remove();
        else PENDING.set(previous);
    }

    /** The flags of the {@code setBlock} that is removing the block at {@code pos}; {@code UPDATE_ALL} when none was recorded. */
    public static int flagsAt(BlockPos pos) {
        Pending pending = PENDING.get();
        return pending != null && pending.pos == pos.asLong() ? pending.flags : UPDATE_ALL;
    }

    /** Whether 26.1 would call {@code preRemoveSideEffects} for the removal at {@code pos}. */
    public static boolean runsPreRemoveSideEffects(BlockPos pos) {
        return (flagsAt(pos) & SKIP_BLOCK_ENTITY_SIDEEFFECTS) == 0;
    }

    /** Whether 26.1 would call {@code affectNeighborsAfterRemoval} for the removal at {@code pos}. */
    public static boolean runsAffectNeighborsAfterRemoval(BlockPos pos, boolean movedByPiston) {
        return (flagsAt(pos) & UPDATE_NEIGHBORS) != 0 || movedByPiston;
    }
}
