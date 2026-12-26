package zenocompat;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** 26.1's level-wide {@code sendParticles} with {@code overrideLimiter} set: 1.21.1 has the long-distance flag only per player. */
public final class ZParticles {
    private ZParticles() {}

    /** Sends to every player of the level with the long-distance flag (512 blocks instead of 32); the count of players reached. */
    public static <T extends ParticleOptions> int sendFar(ServerLevel level, T options, double x, double y, double z, int count,
                                                          double dx, double dy, double dz, double speed) {
        int reached = 0;
        for (ServerPlayer player : level.players())
            if (level.sendParticles(player, options, true, x, y, z, count, dx, dy, dz, speed)) reached++;
        return reached;
    }
}
