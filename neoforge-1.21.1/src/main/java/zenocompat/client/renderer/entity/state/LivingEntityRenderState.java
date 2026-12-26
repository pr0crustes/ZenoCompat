package zenocompat.client.renderer.entity.state;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.item.ItemStackRenderState;

/**
 * 26.1's living entity render state. 1.21.1's living entity renderers take no state: this one is filled by the
 * library's renderers that extract living entities ({@code zenocompat.geckolib.renderer.GeoEntityRenderer}), or by a
 * subclass's own {@code extractRenderState}.
 */
public class LivingEntityRenderState extends EntityRenderState {
    public float bodyRot;
    public float yRot;
    public float xRot;
    public float deathTime;
    public float walkAnimationPos;
    public float walkAnimationSpeed;
    public float scale = 1.0F;
    public float ageScale = 1.0F;
    public float ticksSinceKineticHitFeedback;
    public boolean isUpsideDown;
    public boolean isFullyFrozen;
    public boolean isBaby;
    public boolean isInWater;
    public boolean isAutoSpinAttack;
    public boolean hasRedOverlay;
    public boolean isInvisibleToPlayer;
    public @Nullable Direction bedOrientation;
    public Pose pose = Pose.STANDING;
    public final ItemStackRenderState headItem = new ItemStackRenderState();
    public float wornHeadAnimationPos;
    public SkullBlock.@Nullable Type wornHeadType;
    public @Nullable ResolvableProfile wornHeadProfile;

    public boolean hasPose(Pose pose) {
        return this.pose == pose;
    }
}
