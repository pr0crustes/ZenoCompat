package zenocompat.client;

import com.mojang.blaze3d.audio.Channel;
import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import zenocompat.ZenoCompat;

/**
 * 26.1's {@code SoundManager.updateCategoryVolume(source, gain)}: a gain per sound source on top of the options'
 * volume, kept until set again, applied to the sounds playing and the ones that start later. 1.21.1's
 * {@code updateSourceVolume} only recomputes a non-master source from the options, so the gain is applied here: to
 * the playing channels (reached through the engine's channel map) when it is set, and again each client tick while a
 * gain differs from 1 (this also covers sounds that started since, and an options change that reset the volumes).
 * A sound that starts is audible at full volume for at most one tick. The master gain goes through vanilla (it sets
 * the listener gain; zero stops everything).
 */
@EventBusSubscriber(modid = ZenoCompat.MODID, value = Dist.CLIENT)
public final class SoundGains {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<SoundSource, Float> GAINS = new EnumMap<>(SoundSource.class);
    private static Field engineField;
    private static Field channelsField;
    private static boolean failed;

    private SoundGains() {}

    /** The gain set for {@code source} (1 when none). */
    public static float get(SoundSource source) {
        synchronized (GAINS) {
            return GAINS.getOrDefault(source, 1.0F);
        }
    }

    /** 26.1's {@code manager.updateCategoryVolume(source, gain)}. */
    public static void update(SoundManager manager, SoundSource source, float gain) {
        float clamped = Mth.clamp(gain, 0.0F, 1.0F);
        synchronized (GAINS) {
            if (clamped == 1.0F) GAINS.remove(source);
            else GAINS.put(source, clamped);
        }
        if (source == SoundSource.MASTER) {
            manager.updateSourceVolume(source, Minecraft.getInstance().options.getSoundSourceVolume(source) * clamped);
        } else {
            refresh(manager, source);
        }
    }

    /** The volume the engine plays {@code instance} at: its own, by the options' volume of its source and the gain. */
    public static float volumeOf(SoundInstance instance) {
        SoundSource source = instance.getSource();
        float options = source == SoundSource.MASTER ? 1.0F : Minecraft.getInstance().options.getSoundSourceVolume(source);
        return Mth.clamp(instance.getVolume() * options * get(source), 0.0F, 1.0F);
    }

    @SuppressWarnings("unchecked")
    private static void refresh(SoundManager manager, SoundSource source) {
        if (failed) return;
        try {
            if (engineField == null) {
                engineField = ObfuscationReflectionHelper.findField(SoundManager.class, "soundEngine");
                channelsField = ObfuscationReflectionHelper.findField(SoundEngine.class, "instanceToChannel");
            }
            var channels = (Map<SoundInstance, ChannelAccess.ChannelHandle>) channelsField.get(engineField.get(manager));
            for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> entry : channels.entrySet()) {
                SoundInstance instance = entry.getKey();
                if (instance.getSource() != source) continue;
                float volume = volumeOf(instance);
                entry.getValue().execute((Channel channel) -> channel.setVolume(volume));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            LOGGER.warn("Per-source sound gains are not applied: the sound engine could not be reached", e);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        SoundSource[] active;
        synchronized (GAINS) {
            if (GAINS.isEmpty()) return;
            active = GAINS.keySet().toArray(new SoundSource[0]);
        }
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        for (SoundSource source : active) {
            if (source != SoundSource.MASTER) refresh(manager, source);
        }
    }
}
