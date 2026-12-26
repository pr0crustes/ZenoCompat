package zenocompat.entity;

import net.minecraft.world.entity.ai.control.MoveControl;

/** 26.1 move control calls that 1.21.1 lacks. */
public final class Moves {
    private Moves() {}

    /** 26.1's {@code MoveControl.setWait()}: stop where the mob stands (a move at speed 0 on 1.21.1). */
    public static void setWait(MoveControl control) {
        control.setWantedPosition(control.getWantedX(), control.getWantedY(), control.getWantedZ(), 0.0);
    }
}
