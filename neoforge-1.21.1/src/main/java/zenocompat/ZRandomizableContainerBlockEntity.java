package zenocompat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/** Base of loot container block entities: 26.1's value IO hooks and loot table helpers over 1.21.1's tag versions. */
public abstract class ZRandomizableContainerBlockEntity extends RandomizableContainerBlockEntity {
    protected ZRandomizableContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected final void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadAdditional(TagValueIO.input(tag, registries));
    }

    @Override
    protected final void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveAdditional(TagValueIO.output(tag, registries));
    }

    protected void loadAdditional(ValueInput input) {}

    protected void saveAdditional(ValueOutput output) {}

    /** 26.1's {@code tryLoadLootTable(input)}. */
    protected boolean tryLoadLootTable(ValueInput input) {
        return tryLoadLootTable(TagValueIO.tagOf(input));
    }

    /** 26.1's {@code trySaveLootTable(output)}. */
    protected boolean trySaveLootTable(ValueOutput output) {
        return trySaveLootTable(TagValueIO.tagOf(output));
    }

    /**
     * 26.1's {@code preRemoveSideEffects}: the block is being replaced by another one ({@link ZEntityBlock} calls it
     * before 1.21.1 removes the block entity). The default drops a container's items.
     */
    public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (this instanceof net.minecraft.world.Container container && level != null) net.minecraft.world.Containers.dropContents(level, pos, container);
    }
}
