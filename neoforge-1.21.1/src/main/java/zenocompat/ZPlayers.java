package zenocompat;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Player calls whose names changed after 1.21.1. */
public final class ZPlayers {
    private ZPlayers() {}

    /** The message above the hotbar (26.1: {@code Player.sendOverlayMessage}). */
    public static void overlay(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    /** True when breaking a block should not drop it (26.1: {@code Player.preventsBlockDrops}). */
    public static boolean preventsBlockDrops(Player player) {
        return player.getAbilities().instabuild;
    }
}
