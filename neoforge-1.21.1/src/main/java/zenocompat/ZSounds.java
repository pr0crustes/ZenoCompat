package zenocompat;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/** 26.1 keeps more sound events as holders than 1.21.1: {@code SoundEvents.X.value()} works on either. */
public final class ZSounds {
    private ZSounds() {}

    public static SoundEvent value(SoundEvent sound) {
        return sound;
    }

    public static SoundEvent value(Holder<SoundEvent> sound) {
        return sound.value();
    }
}
