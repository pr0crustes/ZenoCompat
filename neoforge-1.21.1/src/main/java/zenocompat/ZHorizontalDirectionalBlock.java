package zenocompat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Base of facing blocks: the hooks of {@link ZBlock} on {@code HorizontalDirectionalBlock}. */
public abstract class ZHorizontalDirectionalBlock extends HorizontalDirectionalBlock {
    protected ZHorizontalDirectionalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected final ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                    InteractionHand hand, BlockHitResult hit) {
        return ItemResults.itemOn(useItemOnBlock(stack, state, level, pos, player, hand, hit));
    }

    /** 26.1's {@code useItemOn}. The default goes on to {@link #useWithoutItem}. */
    protected InteractionResult useItemOnBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                               InteractionHand hand, BlockHitResult hit) {
        return ItemResults.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected final void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, fromPos, movedByPiston);
        neighborChanged(state, level, pos, block, (Orientation) null, movedByPiston);
    }

    /** 26.1's {@code neighborChanged}. */
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {}

    @Override
    protected final void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && BlockFlags.runsPreRemoveSideEffects(pos)) {
            // 26.1 asks the block entity before the block goes (preRemoveSideEffects; containers drop their contents)
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ZBlockEntity own) own.preRemoveSideEffects(pos, state);
            else if (blockEntity instanceof net.minecraft.world.Container container) net.minecraft.world.Containers.dropContents(level, pos, container);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && BlockFlags.runsAffectNeighborsAfterRemoval(pos, movedByPiston)) affectNeighborsAfterRemoval(state, server, pos, movedByPiston);
    }

    /** 26.1's {@code affectNeighborsAfterRemoval}: the block was replaced by another block (1.21.1 {@code onRemove}). */
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {}
}
