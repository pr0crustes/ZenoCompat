package zenocompat;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import zenocompat.caps.ZCaps;
import zenocompat.worldgen.ZFeatures;

/**
 * ZenoCompat for Minecraft 1.21.1 / NeoForge 21.1: the 26.1-shaped APIs (Transfer API, value IO, item templates, the
 * GUI extractor, block, item, menu, screen and entity hook shapes) that let mods written for 26.1 build for 1.21.1
 * through the port tool (tools/port). It adds no content of its own, apart from the worldgen feature types 26.1 has and 1.21.1 lacks (zenocompat.worldgen).
 */
@Mod(ZenoCompat.MODID)
public final class ZenoCompat {
    public static final String MODID = "zenocompat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ZenoCompat(IEventBus modBus) {
        ZCaps.init(modBus);
        ZFeatures.init(modBus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
