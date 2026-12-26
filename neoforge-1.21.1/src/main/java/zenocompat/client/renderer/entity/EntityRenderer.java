package zenocompat.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.BufferSubmitNodeCollector;
import zenocompat.client.renderer.SubmitNodeCollector;
import zenocompat.client.renderer.entity.state.EntityRenderState;
import zenocompat.client.renderer.state.level.CameraRenderState;

/**
 * 26.1's entity renderer (create, extract, submit a render state) as a 1.21.1 renderer. 1.21.1's dispatcher asks for
 * the render offset first: the state is made and extracted there, then 1.21.1's {@link #render} submits it into a
 * {@link BufferSubmitNodeCollector} over the frame's buffers. Register it as any 1.21.1 entity renderer.
 *
 * <p>Differences from 26.1: the base {@link #submit} draws the leash and the name tag through 1.21.1's own
 * {@code render} (with NeoForge's 1.21.1 {@code RenderNameTagEvent}); {@link #submitNameDisplay} draws only when a
 * subclass calls it. The dispatcher draws the shadow with {@link #getShadowRadius(EntityRenderState)} of the last state
 * and the {@code shadowStrength} field ({@link #getShadowStrength} is not consulted). 26.1's score text below the name
 * and passenger offsets of minecarts are not extracted.
 */
public abstract class EntityRenderer<T extends Entity, S extends EntityRenderState> extends net.minecraft.client.renderer.entity.EntityRenderer<T> {
    public static final float NAMETAG_SCALE = 0.025F;

    private @Nullable T pendingEntity;
    private @Nullable S pending;
    private @Nullable T drawing;
    private float drawingYaw;
    private @Nullable MultiBufferSource drawingBuffers;
    private @Nullable T lastEntity;
    private @Nullable S last;

    protected EntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    // ------------------------------------------------------------------ 26.1 API

    public abstract S createRenderState();

    public final S createRenderState(T entity, float partialTicks) {
        S state = createRenderState();
        extractRenderState(entity, state, partialTicks);
        finalizeRenderState(entity, state);
        return state;
    }

    public void extractRenderState(T entity, S state, float partialTicks) {
        state.entityType = entity.getType();
        state.x = Mth.lerp(partialTicks, entity.xOld, entity.getX());
        state.y = Mth.lerp(partialTicks, entity.yOld, entity.getY());
        state.z = Mth.lerp(partialTicks, entity.zOld, entity.getZ());
        state.isInvisible = entity.isInvisible();
        state.partialTick = partialTicks;
        state.ageInTicks = entity.tickCount + partialTicks;
        state.boundingBoxWidth = entity.getBbWidth();
        state.boundingBoxHeight = entity.getBbHeight();
        state.eyeHeight = entity.getEyeHeight();
        state.passengerOffset = null;
        if (entityRenderDispatcher.camera != null) {
            state.distanceToCameraSq = entityRenderDispatcher.distanceToSqr(entity);
            boolean show = state.distanceToCameraSq < 4096.0 && shouldShowName(entity, state.distanceToCameraSq);
            state.nameTag = show ? getNameTag(entity) : null;
            state.nameTagAttachment = show ? entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTicks)) : null;
            state.scoreText = null;
        }
        state.isDiscrete = entity.isDiscrete();
        state.leashStates = null;
        state.displayFireAnimation = entity.displayFireAnimation();
        state.outlineColor = Minecraft.getInstance().shouldEntityAppearGlowing(entity) ? 0xFF000000 | entity.getTeamColor() : EntityRenderState.NO_OUTLINE;
        state.lightCoords = getPackedLightCoords(entity, partialTicks);
    }

    protected void finalizeRenderState(T entity, S state) {
        state.shadowRadius = Math.min(getShadowRadius(state), 32.0F);
    }

    /** Draws the leash and name tag of the entity being rendered (see the class comment). */
    public void submit(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        T entity = drawing;
        MultiBufferSource buffers = drawingBuffers;
        if (entity != null && buffers != null) super.render(entity, drawingYaw, state.partialTick, poseStack, buffers, state.lightCoords);
    }

    protected void submitNameDisplay(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        submitNameDisplay(state, poseStack, submitNodeCollector, camera, 0);
    }

    protected final <R extends EntityRenderState> void submitNameDisplay(R state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                                                          CameraRenderState camera, int offset) {
        if (state.nameTag != null) {
            submitNodeCollector.submitNameTag(poseStack, state.nameTagAttachment, offset, state.nameTag, !state.isDiscrete,
                    state.lightCoords, state.distanceToCameraSq, camera);
        }
    }

    protected boolean shouldShowName(T entity, double distanceToCameraSq) {
        return entity.shouldShowName() || entity.hasCustomName() && entity == entityRenderDispatcher.crosshairPickEntity;
    }

    protected @Nullable Component getNameTag(T entity) {
        return entity.getDisplayName();
    }

    protected AABB getBoundingBoxForCulling(T entity) {
        return entity.getBoundingBoxForCulling();
    }

    /** 26.1 answers {@code true}; here entities that 1.21.1 marks {@code noCulling} are not culled either. */
    protected boolean affectedByCulling(T entity) {
        return !entity.noCulling;
    }

    public Vec3 getRenderOffset(S state) {
        return state.passengerOffset != null ? state.passengerOffset : Vec3.ZERO;
    }

    protected float getShadowRadius(S state) {
        return shadowRadius;
    }

    protected float getShadowStrength(S state) {
        return shadowStrength;
    }

    // ------------------------------------------------------------------ 1.21.1 entry points

    @Override
    public boolean shouldRender(T entity, Frustum culler, double camX, double camY, double camZ) {
        if (!entity.shouldRender(camX, camY, camZ)) return false;
        if (!affectedByCulling(entity)) return true;
        AABB box = getBoundingBoxForCulling(entity).inflate(0.5);
        if (box.hasNaN() || box.getSize() == 0.0) {
            box = new AABB(entity.getX() - 2.0, entity.getY() - 2.0, entity.getZ() - 2.0, entity.getX() + 2.0, entity.getY() + 2.0, entity.getZ() + 2.0);
        }
        return culler.isVisible(box);
    }

    @Override
    public Vec3 getRenderOffset(T entity, float partialTicks) {
        pending = createRenderState(entity, partialTicks);
        pendingEntity = entity;
        return getRenderOffset(pending);
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        S state = pendingEntity == entity && pending != null ? pending : createRenderState(entity, partialTick);
        pending = null;
        pendingEntity = null;
        drawing = entity;
        drawingYaw = entityYaw;
        drawingBuffers = bufferSource;
        try {
            submit(state, poseStack, new BufferSubmitNodeCollector(bufferSource), CameraRenderState.current());
        } finally {
            drawing = null;
            drawingBuffers = null;
            lastEntity = entity;
            last = state;
        }
    }

    @Override
    protected boolean shouldShowName(T entity) {
        return shouldShowName(entity, entityRenderDispatcher.distanceToSqr(entity));
    }

    @Override
    protected float getShadowRadius(T entity) {
        S state = last;
        return lastEntity == entity && state != null ? getShadowRadius(state) : shadowRadius;
    }

    /** 26.1 renderers have no texture of their own; subclasses that draw a vanilla model may override this. */
    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return MissingTextureAtlasSprite.getLocation();
    }
}
