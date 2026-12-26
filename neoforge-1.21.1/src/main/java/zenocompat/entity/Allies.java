package zenocompat.entity;

import net.minecraft.world.entity.Entity;

/**
 * 26.1's ally check. There {@code Entity.isAlliedTo(Entity)} is final and symmetric: an entity is allied to itself,
 * to what it considers an ally, and to what considers it one. On 1.21.1 each class overrides {@code isAlliedTo}
 * and only the asked entity's side is looked at.
 */
public final class Allies {
    private Allies() {}

    public static boolean isAlliedTo(Entity entity, Entity other) {
        return other != null && (entity == other || entity.isAlliedTo(other) || other.isAlliedTo(entity));
    }
}
