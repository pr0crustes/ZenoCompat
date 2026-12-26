package zenocompat.geckolib.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.Color;
import zenocompat.client.renderer.entity.state.EntityRenderState;
import zenocompat.client.renderer.entity.state.LivingEntityRenderState;
import zenocompat.geckolib.renderer.base.BoneSnapshots;
import zenocompat.geckolib.renderer.base.GeoRenderState;
import zenocompat.geckolib.renderer.base.GeoRenderer;
import zenocompat.geckolib.renderer.base.RenderPassInfo;
import zenocompat.geckolib.renderer.layer.GeoRenderLayer;

/**
 * GeckoLib 5's entity renderer (render state type {@code R}) over GeckoLib 4's {@code GeoEntityRenderer}. Register it
 * as any 1.21.1 entity renderer.
 *
 * <p>Each time 1.21.1 draws the entity, {@link #render} makes the frame's state ({@link #createRenderState(Entity, Void)}),
 * fills it ({@link #extractRenderState}, which ends with {@link #addRenderData} and the layers' {@code addRenderData}),
 * then lets GeckoLib 4 draw. GeckoLib 4's hooks call the GeckoLib 5 ones with that state:
 *
 * <ul>
 *   <li>{@code getRenderType(T, texture, buffers, partialTick)} calls {@link #getRenderType(EntityRenderState, ResourceLocation)};</li>
 *   <li>{@code getRenderColor(T, partialTick, light)} calls {@link #getRenderColor(Entity, Void, float)};</li>
 *   <li>{@code applyRotations(T, ...)} calls {@link #applyRotations(RenderPassInfo, PoseStack, float)};</li>
 *   <li>{@code getDeathMaxRotation(T)} calls {@link #getDeathMaxRotation(GeoRenderState)};</li>
 *   <li>the model's texture and model paths ({@link zenocompat.geckolib.model.DefaultedEntityGeoModel}) read
 *   {@link #currentRenderState()}.</li>
 * </ul>
 *
 * <p>Differences from GeckoLib 5:
 * <ul>
 *   <li>Extraction happens while 1.21.1 draws, not in a separate extraction pass; GeckoLib 5's built-in data tickets
 *   ({@code DataTickets.ENTITY_BODY_YAW}...) are not put on the state: GeckoLib 4 reads the entity.</li>
 *   <li>The model is GeckoLib 4's ({@code software.bernie.geckolib.model.GeoModel}); animations, bones and the name tag
 *   are GeckoLib 4's. GeckoLib 5's {@code preRenderPass}, {@code scaleModelForRender(RenderPassInfo...)},
 *   {@code adjustRenderPose}, {@code postRenderPass} and render events are not called; override GeckoLib 4's
 *   {@code preRender}/{@code actuallyRender} in a patch for those.</li>
 *   <li>{@link #getRenderLayers()} lists GeckoLib 4's layers. Living states get no head item or worn skull.</li>
 *   <li>Body yaw of living entities comes from GeckoLib 4 (it turns with the vehicle like 26.1's {@code solveBodyRot}).
 *   Other entities turn by {@link #calculateYRot}, as in GeckoLib 5 (GeckoLib 4 alone does not turn them).</li>
 * </ul>
 *
 * @param <T> the entity
 * @param <R> the render state
 */
public class GeoEntityRenderer<T extends Entity & GeoAnimatable, R extends EntityRenderState>
        extends software.bernie.geckolib.renderer.GeoEntityRenderer<T> implements GeoRenderer<T, Void, R> {
    private final List<GeoRenderLayer<T, Void, R>> layers = new ArrayList<>();
    private @Nullable T currentEntity;
    private @Nullable R currentState;
    private @Nullable MultiBufferSource currentBuffers;
    private float currentYaw;
    /** The light the dispatcher gave for the pass being drawn, or -1. */
    private int drawLight = -1;
    private @Nullable BoneSnapshots bones;

    /** A renderer with the default model for the entity type's id ({@code geo/entity/<path>.geo.json} and so on). */
    public GeoEntityRenderer(EntityRendererProvider.Context context, EntityType<? extends T> entityType) {
        super(context, entityType);
    }

    public GeoEntityRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
    }

    // ------------------------------------------------------------------ GeckoLib 5 API

    public GeoEntityRenderer<T, R> withRenderLayer(Function<? super GeoEntityRenderer<T, R>, GeoRenderLayer<T, Void, R>> renderLayer) {
        return withRenderLayer(renderLayer.apply(this));
    }

    public GeoEntityRenderer<T, R> withRenderLayer(GeoRenderLayer<T, Void, R> renderLayer) {
        layers.add(renderLayer);
        addRenderLayer(renderLayer.geckolibLayer());
        return this;
    }

    @Override
    public GeoEntityRenderer<T, R> withScale(float scale) {
        return withScale(scale, scale);
    }

    @Override
    public GeoEntityRenderer<T, R> withScale(float scaleWidth, float scaleHeight) {
        super.withScale(scaleWidth, scaleHeight);
        return this;
    }

    /** A blank state: a {@link LivingEntityRenderState} for living entities, else an {@link EntityRenderState}. */
    @SuppressWarnings("unchecked")
    public R createRenderState(T animatable, @Nullable Void relatedObject) {
        return (R) (animatable instanceof LivingEntity ? new LivingEntityRenderState() : new EntityRenderState());
    }

    /** Creates and fills the state of the frame. */
    public final R createRenderState(T entity, float partialTick) {
        R state = createRenderState(entity, (Void) null);
        extractRenderState(entity, state, partialTick);
        return state;
    }

    /** Fills the state: 26.1's entity fields, the living fields, then {@link #addRenderData} and the layers' data. */
    public void extractRenderState(T entity, R state, float partialTick) {
        state.entityType = entity.getType();
        state.x = Mth.lerp(partialTick, entity.xOld, entity.getX());
        state.y = Mth.lerp(partialTick, entity.yOld, entity.getY());
        state.z = Mth.lerp(partialTick, entity.zOld, entity.getZ());
        state.isInvisible = entity.isInvisible();
        state.partialTick = partialTick;
        state.ageInTicks = entity.tickCount + partialTick;
        state.boundingBoxWidth = entity.getBbWidth();
        state.boundingBoxHeight = entity.getBbHeight();
        state.eyeHeight = entity.getEyeHeight();
        if (entityRenderDispatcher.camera != null) state.distanceToCameraSq = entityRenderDispatcher.distanceToSqr(entity);
        state.isDiscrete = entity.isDiscrete();
        state.displayFireAnimation = entity.displayFireAnimation();
        state.outlineColor = Minecraft.getInstance().shouldEntityAppearGlowing(entity) ? 0xFF000000 | entity.getTeamColor() : EntityRenderState.NO_OUTLINE;
        state.lightCoords = drawLight >= 0 && currentEntity == entity ? drawLight : getPackedLightCoords(entity, partialTick);
        state.shadowRadius = Math.min(shadowRadius, 32.0F);
        if (state instanceof LivingEntityRenderState living && entity instanceof LivingEntity livingEntity) {
            extractLivingEntityRenderState(livingEntity, living, partialTick);
        }
        addRenderData(entity, null, state, partialTick);
        for (GeoRenderLayer<T, Void, R> layer : layers) layer.addRenderData(entity, null, state, partialTick);
    }

    /** 26.1's living entity fields (without the head item and worn skull). */
    protected void extractLivingEntityRenderState(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
        float headYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        state.bodyRot = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        state.yRot = Mth.wrapDegrees(headYaw - state.bodyRot);
        state.xRot = entity.getViewXRot(partialTick);
        state.isUpsideDown = LivingEntityRenderer.isEntityUpsideDown(entity);
        if (state.isUpsideDown) {
            state.xRot *= -1;
            state.yRot *= -1;
        }
        boolean walking = !entity.isPassenger() && entity.isAlive();
        state.walkAnimationPos = walking ? entity.walkAnimation.position(partialTick) : 0;
        state.walkAnimationSpeed = walking ? entity.walkAnimation.speed(partialTick) : 0;
        state.wornHeadAnimationPos = entity.getVehicle() instanceof LivingEntity vehicle ? vehicle.walkAnimation.position(partialTick) : state.walkAnimationPos;
        state.scale = entity.getScale();
        state.ageScale = entity.getAgeScale();
        state.pose = entity.getPose();
        state.bedOrientation = entity.getBedOrientation();
        if (state.bedOrientation != null) state.eyeHeight = entity.getEyeHeight(Pose.STANDING);
        state.isFullyFrozen = entity.isFullyFrozen();
        state.isBaby = entity.isBaby();
        state.isInWater = entity.isInWater();
        state.isAutoSpinAttack = entity.isAutoSpinAttack();
        state.hasRedOverlay = entity.hurtTime > 0 || entity.deathTime > 0;
        state.deathTime = entity.deathTime > 0 ? entity.deathTime + partialTick : 0;
        Player player = Minecraft.getInstance().player;
        state.isInvisibleToPlayer = state.isInvisible && player != null && entity.isInvisibleTo(player);
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, R renderState, float partialTick) {}

    /** GeckoLib 5's per-pass bone adjustments: after the animations, before the first bone is drawn. */
    public void adjustModelBonesForRender(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots) {}

    /** GeckoLib 5's overlay hook; GeckoLib 4's by default. */
    public int getPackedOverlay(T animatable, @Nullable Void relatedObject, float u, float partialTick) {
        return super.getPackedOverlay(animatable, u, partialTick);
    }

    /** 26.1's culling box hook. */
    protected AABB getBoundingBoxForCulling(T entity) {
        return entity.getBoundingBoxForCulling();
    }

    /** By default GeckoLib 4's choice: cutout without culling, translucent when invisible to the player, outline when glowing. */
    @Override
    public @Nullable RenderType getRenderType(R renderState, ResourceLocation texture) {
        T entity = currentEntity;
        if (entity == null) return RenderType.entityCutoutNoCull(texture);
        return super.getRenderType(entity, texture, currentBuffers, renderState.partialTick);
    }

    /** By default opaque white, faded when invisible but seen by a spectator. */
    @Override
    public int getRenderColor(T animatable, @Nullable Void relatedObject, float partialTick) {
        R state = currentState;
        return super.getRenderColor(animatable, partialTick, state != null ? state.lightCoords : 0xF000F0).argbInt();
    }

    /**
     * Turns the model to the entity's yaw, and for living entities applies death, spin attack, sleep and upside-down
     * poses. {@code poseStack} is already scaled by {@code nativeScale}.
     */
    protected void applyRotations(RenderPassInfo<R> renderPassInfo, PoseStack poseStack, float nativeScale) {
        R state = renderPassInfo.renderState();
        T entity = currentEntity;
        if (entity == null) return;
        float yaw = entity instanceof LivingEntity ? currentYaw : calculateYRot(entity, 0, state.partialTick);
        super.applyRotations(entity, poseStack, state.ageInTicks, yaw, state.partialTick, nativeScale);
    }

    /** The yaw of an entity that is not living (or a passenger's, relative to its vehicle), as GeckoLib 5 turns it. */
    protected float calculateYRot(T animatable, float yHeadRot, float partialTick) {
        if (!(animatable.getVehicle() instanceof LivingEntity vehicle)) {
            return animatable instanceof LivingEntity living ? Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot) : animatable.getVisualRotationYInDegrees();
        }
        float vehicleRotation = Mth.rotLerp(partialTick, vehicle.yBodyRotO, vehicle.yBodyRot);
        float clamped = Mth.clamp(Mth.wrapDegrees(-vehicleRotation), -85, 85);
        vehicleRotation = yHeadRot - vehicleRotation;
        if (Math.abs(clamped) > 50) vehicleRotation += clamped * 0.2f;
        return vehicleRotation;
    }

    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 90f;
    }

    @Override
    public @Nullable R currentRenderState() {
        return currentState;
    }

    // ------------------------------------------------------------------ GeckoLib 4 entry points

    @Override
    public int getPackedOverlay(T animatable, float u, float partialTick) {
        return getPackedOverlay(animatable, (Void) null, u, partialTick);
    }

    @Override
    public boolean shouldRender(T entity, Frustum culler, double camX, double camY, double camZ) {
        if (!entity.shouldRender(camX, camY, camZ)) return false;
        if (entity.noCulling) return true;
        AABB box = getBoundingBoxForCulling(entity).inflate(0.5);
        if (box.hasNaN() || box.getSize() == 0.0) {
            box = new AABB(entity.getX() - 2.0, entity.getY() - 2.0, entity.getZ() - 2.0, entity.getX() + 2.0, entity.getY() + 2.0, entity.getZ() + 2.0);
        }
        if (culler.isVisible(box)) return true;
        // vanilla's rule for leashed entities
        if (entity instanceof net.minecraft.world.entity.Leashable leashed && leashed.getLeashHolder() != null) {
            return culler.isVisible(leashed.getLeashHolder().getBoundingBoxForCulling());
        }
        return false;
    }

    @Override
    public void renderRecursively(PoseStack poseStack, T animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        R state = currentState;
        if (bones == null && state != null && currentEntity == animatable) {
            bones = new BoneSnapshots(getGeoModel());
            adjustModelBonesForRender(new RenderPassInfo<>(this, state, poseStack, packedLight, packedOverlay, colour, true), bones);
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        T previousEntity = currentEntity;
        R previousState = currentState;
        MultiBufferSource previousBuffers = currentBuffers;
        int previousLight = drawLight;
        BoneSnapshots previousBones = bones;
        currentEntity = entity;
        drawLight = packedLight;
        bones = null;
        currentState = createRenderState(entity, partialTick);
        currentBuffers = bufferSource;
        try {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, currentState.lightCoords);
        } finally {
            if (bones != null) bones.restore();
            bones = previousBones;
            drawLight = previousLight;
            currentEntity = previousEntity;
            currentState = previousState;
            currentBuffers = previousBuffers;
        }
    }

    @Override
    public @Nullable RenderType getRenderType(T animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return getRenderType(stateOf(animatable, partialTick), texture);
    }

    @Override
    public Color getRenderColor(T animatable, float partialTick, int packedLight) {
        return new Color(getRenderColor(animatable, (Void) null, partialTick));
    }

    @Override
    protected void applyRotations(T animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        currentYaw = rotationYaw;
        R state = stateOf(animatable, partialTick);
        int overlay = getPackedOverlay(animatable, 0, partialTick);
        applyRotations(new RenderPassInfo<>(this, state, poseStack, state.lightCoords, overlay,
                getRenderColor(animatable, (Void) null, partialTick), true), poseStack, nativeScale);
    }

    @Override
    protected float getDeathMaxRotation(T animatable) {
        return getDeathMaxRotation(stateOf(animatable, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
    }

    private R stateOf(T animatable, float partialTick) {
        R state = currentState;
        if (state != null && currentEntity == animatable) return state;
        T previous = currentEntity;
        currentEntity = animatable;
        try {
            return createRenderState(animatable, partialTick);
        } finally {
            currentEntity = previous;
        }
    }
}
