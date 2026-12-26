package zenocompat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Base of blocks with a block entity: 26.1-shaped use and neighbour hooks over 1.21.1's. */
public abstract class ZEntityBlock extends BaseEntityBlock {
    protected ZEntityBlock(Properties properties) {
        super(properties);
    }

    /** 26.1's default: the block model is drawn. 1.21.1's {@code BaseEntityBlock} defaults to {@code INVISIBLE}. */
    @Override
    protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return net.minecraft.world.level.block.RenderShape.MODEL;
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
            switch (level.getBlockEntity(pos)) {
                case ZBlockEntity be -> be.preRemoveSideEffects(pos, state);
                case ZBaseContainerBlockEntity be -> be.preRemoveSideEffects(pos, state);
                case ZRandomizableContainerBlockEntity be -> be.preRemoveSideEffects(pos, state);
                case net.minecraft.world.Container container -> net.minecraft.world.Containers.dropContents(level, pos, container);
                case null, default -> {}
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && BlockFlags.runsAffectNeighborsAfterRemoval(pos, movedByPiston)) affectNeighborsAfterRemoval(state, server, pos, movedByPiston);
    }

    /** 26.1's {@code affectNeighborsAfterRemoval}: the block was replaced by another block (1.21.1 {@code onRemove}). */
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {}
}
