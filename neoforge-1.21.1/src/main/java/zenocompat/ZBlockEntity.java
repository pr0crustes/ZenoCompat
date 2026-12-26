package zenocompat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import zenocompat.storage.DataComponentGetter;
import zenocompat.storage.TagValueIO;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;

/**
 * Base of every block entity of a ported mod. On 26.1 it adds nothing; on 1.21.1 it turns the tag-based hooks into the
 * {@link ValueInput} / {@link ValueOutput} / {@link DataComponentGetter} hooks the shared code overrides.
 */
public abstract class ZBlockEntity extends BlockEntity {
    protected ZBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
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

    @Override
    public final void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        handleUpdateTag(TagValueIO.input(tag, registries));
    }

    /** Client: the update tag arrived with the chunk. Default: load it like saved data. */
    public void handleUpdateTag(ValueInput input) {
        loadAdditional(input);
    }

    @Override
    public final void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        onDataPacket(connection, TagValueIO.input(packet.getTag(), registries));
    }

    /** Client: a block update packet arrived. Default: load it like saved data. */
    public void onDataPacket(Connection connection, ValueInput input) {
        loadAdditional(input);
    }

    @Override
    protected final void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        applyImplicitComponents((DataComponentGetter) input::get);
    }

    /** Components of the item the block was placed from. */
    protected void applyImplicitComponents(DataComponentGetter components) {}

    /**
     * 26.1's {@code preRemoveSideEffects}: the block is being replaced by another block (called from the 1.21.1
     * {@code onRemove} of {@link ZBlock} and {@link ZEntityBlock}). Like 26.1, a container drops its contents.
     */
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this instanceof net.minecraft.world.Container container && level != null) {
            net.minecraft.world.Containers.dropContents(level, pos, container);
        }
    }

    /**
     * 26.1's {@code parseCustomNameSafe(ValueInput, key)}: the name as 26.1 stores it (the component codec: a plain string
     * for literal text, a compound otherwise), or a 1.21.1 component JSON string; null when there is none.
     */
    @org.jetbrains.annotations.Nullable
    public static net.minecraft.network.chat.Component parseCustomNameSafe(ValueInput input, String key) {
        String text = input.getString(key).orElse(null);
        if (text != null && !text.isEmpty() && "{[\"".indexOf(text.charAt(0)) >= 0) {
            try {
                net.minecraft.network.chat.Component json = net.minecraft.network.chat.Component.Serializer.fromJson(text, input.lookup());
                if (json != null) return json;
            } catch (RuntimeException notJson) {
                // a literal name that only starts like JSON
            }
        }
        return input.read(key, net.minecraft.network.chat.ComponentSerialization.CODEC).orElse(null);
    }
}
