package zenocompat.client.color;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.MapCodec;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import zenocompat.ZenoCompat;

/**
 * 26.1's {@code RegisterColorHandlersEvent.ItemTintSources} on the mod buses: a mod registers the codec of its own
 * tint source type (a type id used in item definitions). Posted to every mod while 1.21.1's
 * {@link RegisterColorHandlersEvent.Item} runs, before the item tint lists the port tool wrote are applied (see
 * {@link ItemTintSource}).
 */
public final class ItemTintSourcesEvent extends Event implements IModBusEvent {
    private ItemTintSourcesEvent() {}

    public void register(ResourceLocation id, MapCodec<? extends ItemTintSource> codec) {
        ItemTintSources.register(id, codec);
    }

    /** Posts the event, then gives every listed item its color. */
    @SuppressWarnings("removal")
    @EventBusSubscriber(modid = ZenoCompat.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Poster {
        private Poster() {}

        @SubscribeEvent
        public static void onItemColors(RegisterColorHandlersEvent.Item event) {
            ModLoader.postEvent(new ItemTintSourcesEvent());
            for (var mod : ModList.get().getMods()) {
                Path file = mod.getOwningFile().getFile().findResource("assets", mod.getModId(), "zenocompat", "item_tints.json");
                if (!Files.isRegularFile(file)) continue;
                try (Reader reader = Files.newBufferedReader(file)) {
                    apply(event, mod.getModId(), JsonParser.parseReader(reader).getAsJsonObject());
                } catch (Exception e) {
                    ZenoCompat.LOGGER.error("Cannot read the item tints of {}", mod.getModId(), e);
                }
            }
        }

        private static void apply(RegisterColorHandlersEvent.Item event, String modId, JsonObject tints) {
            for (Map.Entry<String, JsonElement> entry : tints.entrySet()) {
                ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
                Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                if (item == null) continue;
                List<ItemTintSource> sources = new ArrayList<>();
                for (JsonElement json : entry.getValue().getAsJsonArray()) {
                    var result = ItemTintSources.parse(json);
                    ItemTintSource source = result.result().orElse(null);
                    if (source == null) ZenoCompat.LOGGER.warn("Item {}: {}", id, result.error().map(e -> e.message()).orElse("bad tint source"));
                    sources.add(source);
                }
                event.register(color(sources), item);
            }
        }

        /** The 1.21.1 item color of a list of tint sources: tint index {@code i} is source {@code i}; others are white. */
        static ItemColor color(List<ItemTintSource> sources) {
            List<ItemTintSource> list = java.util.Collections.unmodifiableList(new ArrayList<>(sources));
            return (stack, tintIndex) -> {
                if (tintIndex < 0 || tintIndex >= list.size() || list.get(tintIndex) == null) return -1;
                return list.get(tintIndex).calculate(stack, net.minecraft.client.Minecraft.getInstance().level, null);
            };
        }
    }
}
