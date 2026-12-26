package zenocompat.client.renderer.blockentity.state;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.CrashReportCategory;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.feature.ModelFeatureRenderer;
import zenocompat.geckolib.constant.dataticket.DataTicket;
import zenocompat.geckolib.renderer.base.GeoRenderState;

/** 26.1's block entity render state. {@link #blockEntityType} starts {@code null} (1.21.1 has no test block type). */
public class BlockEntityRenderState implements GeoRenderState {
    private final Map<DataTicket<?>, Object> geckolibData = new HashMap<>();
    public BlockPos blockPos = BlockPos.ZERO;
    private BlockState blockState = Blocks.AIR.defaultBlockState();
    public @Nullable BlockEntityType<?> blockEntityType;
    public int lightCoords;
    public ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress;

    public static void extractBase(BlockEntity blockEntity, BlockEntityRenderState state,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        state.blockPos = blockEntity.getBlockPos();
        state.blockState = blockEntity.getBlockState();
        state.blockEntityType = blockEntity.getType();
        state.lightCoords = blockEntity.getLevel() != null ? LevelRenderer.getLightColor(blockEntity.getLevel(), blockEntity.getBlockPos()) : 0xF000F0;
        state.breakProgress = breakProgress;
    }

    @Override
    public Map<DataTicket<?>, Object> getDataMap() {
        return geckolibData;
    }

    public void fillCrashReportCategory(CrashReportCategory category) {
        category.setDetail("BlockEntityRenderState", getClass().getCanonicalName());
        category.setDetail("Position", blockPos);
        category.setDetail("Block state", blockState::toString);
    }
}
