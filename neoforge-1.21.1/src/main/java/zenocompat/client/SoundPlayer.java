package zenocompat.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;

/**
 * 26.1's {@code SoundManager.play} gives a {@link PlayResult}; 1.21.1's returns nothing. The result is read back from
 * the sound engine: an instance it kept (the engine registers it on the spot when a channel was available) started.
 * The port tool rewrites {@code getSoundManager().play(..)} to {@link #play}.
 */
public final class SoundPlayer {
    private SoundPlayer() {}

    /** 26.1's {@code SoundEngine.PlayResult}. */
    public enum PlayResult {
        STARTED,
        STARTED_SILENTLY,
        NOT_STARTED
    }

    public static PlayResult play(SoundManager manager, SoundInstance instance) {
        manager.play(instance);
        if (!manager.isActive(instance)) return PlayResult.NOT_STARTED;
        return volume(instance) == 0.0F ? PlayResult.STARTED_SILENTLY : PlayResult.STARTED;
    }

    /** The volume the engine plays the instance at: its own, scaled by its category and the master volume. */
    private static float volume(SoundInstance instance) {
        var options = Minecraft.getInstance().options;
        float volume = Math.max(0.0F, Math.min(1.0F, instance.getVolume()));
        SoundSource source = instance.getSource();
        if (source != SoundSource.MASTER) volume *= options.getSoundSourceVolume(source);
        return volume * options.getSoundSourceVolume(SoundSource.MASTER);
    }
}
