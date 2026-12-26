package zenocompat.client.renderer.entity.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.CrashReportCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import zenocompat.geckolib.constant.dataticket.DataTicket;
import zenocompat.geckolib.renderer.base.GeoRenderState;

/**
 * 26.1's entity render state. On 1.21.1 the entity dispatcher still draws shadows and the base renderer draws leashes
 * and name tags, so {@link #shadowPieces} and {@link #leashStates} stay empty; NeoForge's render state data map of 26.1
 * is not carried.
 *
 * <p>It is a {@link GeoRenderState}, as GeckoLib 5 makes every 26.1 entity render state one (that interface and its
 * tickets do not reference GeckoLib).
 */
public class EntityRenderState implements GeoRenderState {
    public static final int NO_OUTLINE = 0;
    public @Nullable EntityType<?> entityType;
    public double x;
    public double y;
    public double z;
    public float ageInTicks;
    public float boundingBoxWidth;
    public float boundingBoxHeight;
    public float eyeHeight;
    public double distanceToCameraSq;
    public boolean isInvisible;
    public boolean isDiscrete;
    public boolean displayFireAnimation;
    public int lightCoords = 0xF000F0;
    public int outlineColor = NO_OUTLINE;
    public @Nullable Vec3 passengerOffset;
    public @Nullable Component nameTag;
    public @Nullable Component scoreText;
    public @Nullable Vec3 nameTagAttachment;
    public @Nullable List<LeashState> leashStates;
    public float shadowRadius;
    public final List<ShadowPiece> shadowPieces = new ArrayList<>();
    public float partialTick;
    private final Map<DataTicket<?>, Object> geckolibData = new HashMap<>();

    @Override
    public Map<DataTicket<?>, Object> getDataMap() {
        return geckolibData;
    }

    public boolean appearsGlowing() {
        return outlineColor != NO_OUTLINE;
    }

    public void fillCrashReportCategory(CrashReportCategory category) {
        category.setDetail("EntityRenderState", getClass().getCanonicalName());
        category.setDetail("Entity's Exact location", String.format(Locale.ROOT, "%.2f, %.2f, %.2f", x, y, z));
    }

    public static class LeashState {
        public Vec3 offset = Vec3.ZERO;
        public Vec3 start = Vec3.ZERO;
        public Vec3 end = Vec3.ZERO;
        public int startBlockLight = 0;
        public int endBlockLight = 0;
        public int startSkyLight = 15;
        public int endSkyLight = 15;
        public boolean slack = true;
    }

    public record ShadowPiece(float relativeX, float relativeY, float relativeZ, VoxelShape shapeBelow, float alpha) {}
}
