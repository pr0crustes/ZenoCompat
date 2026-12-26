package zenocompat.client.color;

import java.util.List;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import zenocompat.ZenoCompat;

/**
 * 26.1's {@code RegisterColorHandlersEvent.BlockTintSources} on the mod buses: posted to every mod while 1.21.1's
 * {@link RegisterColorHandlersEvent.Block} runs. Each registered list becomes one {@link BlockColor}.
 */
public final class BlockTintSourcesEvent extends Event implements IModBusEvent {
    private final RegisterColorHandlersEvent.Block event;

    private BlockTintSourcesEvent(RegisterColorHandlersEvent.Block event) {
        this.event = event;
    }

    public BlockColors getBlockColors() {
        return event.getBlockColors();
    }

    public void register(List<BlockTintSource> tintSources, Block... blocks) {
        event.register(color(tintSources), blocks);
    }

    /** The 1.21.1 block color of a list of tint sources: tint index {@code i} is source {@code i}; others are white. */
    public static BlockColor color(List<BlockTintSource> tintSources) {
        List<BlockTintSource> sources = List.copyOf(tintSources);
        return (state, level, pos, tintIndex) -> {
            if (tintIndex < 0 || tintIndex >= sources.size()) return -1;
            BlockTintSource source = sources.get(tintIndex);
            return level != null && pos != null ? source.colorInWorld(state, level, pos) : source.color(state);
        };
    }

    /** Posts the event; NeoForge 21.1 still wants the mod bus named here. */
    @SuppressWarnings("removal")
    @EventBusSubscriber(modid = ZenoCompat.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Poster {
        private Poster() {}

        @SubscribeEvent
        public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
            ModLoader.postEvent(new BlockTintSourcesEvent(event));
        }
    }
}
