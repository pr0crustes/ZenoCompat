package zenocompat.client.renderer.rendertype;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * 26.1's {@code RenderTypes}: the vanilla render types, on 1.21.1 the static factories of {@link RenderType}. 26.1
 * renamed the no-cull entity types ({@code entityCutout} is 1.21.1's {@code entityCutoutNoCull}, {@code entityCutoutCull}
 * is 1.21.1's {@code entityCutout}); the mapping follows the pipelines, not the names. Types 1.21.1 lacks are left out.
 */
public final class RenderTypes {
    private RenderTypes() {}

    public static RenderType translucentMovingBlock() {
        return RenderType.translucentMovingBlock();
    }

    public static RenderType armorCutoutNoCull(ResourceLocation texture) {
        return RenderType.armorCutoutNoCull(texture);
    }

    public static RenderType createArmorDecalCutoutNoCull(ResourceLocation texture) {
        return RenderType.createArmorDecalCutoutNoCull(texture);
    }

    public static RenderType entitySolid(ResourceLocation texture) {
        return RenderType.entitySolid(texture);
    }

    /** Without the forward depth offset. */
    public static RenderType entitySolidZOffsetForward(ResourceLocation texture) {
        return RenderType.entitySolid(texture);
    }

    /** 1.21.1's culled {@code entityCutout}. */
    public static RenderType entityCutoutCull(ResourceLocation texture) {
        return RenderType.entityCutout(texture);
    }

    /** 1.21.1's {@code entityCutoutNoCull} (26.1 dropped the suffix). */
    public static RenderType entityCutout(ResourceLocation texture, boolean affectsOutline) {
        return RenderType.entityCutoutNoCull(texture, affectsOutline);
    }

    /** 1.21.1's {@code entityCutoutNoCull}. */
    public static RenderType entityCutout(ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }

    /** 1.21.1's {@code entityCutoutNoCullZOffset}. */
    public static RenderType entityCutoutZOffset(ResourceLocation texture, boolean affectsOutline) {
        return RenderType.entityCutoutNoCullZOffset(texture, affectsOutline);
    }

    /** 1.21.1's {@code entityCutoutNoCullZOffset}. */
    public static RenderType entityCutoutZOffset(ResourceLocation texture) {
        return RenderType.entityCutoutNoCullZOffset(texture);
    }

    public static RenderType entityTranslucentCullItemTarget(ResourceLocation texture) {
        return RenderType.itemEntityTranslucentCull(texture);
    }

    /** 1.21.1 draws cutout items with the culled entity cutout type. */
    public static RenderType itemCutout(ResourceLocation texture) {
        return RenderType.entityCutout(texture);
    }

    public static RenderType itemTranslucent(ResourceLocation texture) {
        return RenderType.itemEntityTranslucentCull(texture);
    }

    public static RenderType entityTranslucent(ResourceLocation texture, boolean affectsOutline) {
        return RenderType.entityTranslucent(texture, affectsOutline);
    }

    public static RenderType entityTranslucent(ResourceLocation texture) {
        return RenderType.entityTranslucent(texture);
    }

    public static RenderType entityTranslucentEmissive(ResourceLocation texture, boolean affectsOutline) {
        return RenderType.entityTranslucentEmissive(texture, affectsOutline);
    }

    public static RenderType entityTranslucentEmissive(ResourceLocation texture) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    /** 1.21.1 draws the end crystal beam with {@code entitySmoothCutout}. */
    public static RenderType endCrystalBeam(ResourceLocation texture) {
        return RenderType.entitySmoothCutout(texture);
    }

    public static RenderType beaconBeam(ResourceLocation texture, boolean translucent) {
        return RenderType.beaconBeam(texture, translucent);
    }

    public static RenderType entityShadow(ResourceLocation texture) {
        return RenderType.entityShadow(texture);
    }

    public static RenderType eyes(ResourceLocation texture) {
        return RenderType.eyes(texture);
    }

    public static RenderType breezeEyes(ResourceLocation texture) {
        return RenderType.breezeEyes(texture);
    }

    public static RenderType breezeWind(ResourceLocation texture, float uOffset, float vOffset) {
        return RenderType.breezeWind(texture, uOffset, vOffset);
    }

    public static RenderType energySwirl(ResourceLocation texture, float uOffset, float vOffset) {
        return RenderType.energySwirl(texture, uOffset, vOffset);
    }

    public static RenderType leash() {
        return RenderType.leash();
    }

    public static RenderType waterMask() {
        return RenderType.waterMask();
    }

    public static RenderType outline(ResourceLocation texture) {
        return RenderType.outline(texture);
    }

    public static RenderType armorEntityGlint() {
        return RenderType.armorEntityGlint();
    }

    public static RenderType glintTranslucent() {
        return RenderType.glintTranslucent();
    }

    public static RenderType glint() {
        return RenderType.glint();
    }

    public static RenderType entityGlint() {
        return RenderType.entityGlint();
    }

    public static RenderType crumbling(ResourceLocation texture) {
        return RenderType.crumbling(texture);
    }

    public static RenderType text(ResourceLocation texture) {
        return RenderType.text(texture);
    }

    public static RenderType textBackground() {
        return RenderType.textBackground();
    }

    public static RenderType textIntensity(ResourceLocation texture) {
        return RenderType.textIntensity(texture);
    }

    public static RenderType textPolygonOffset(ResourceLocation texture) {
        return RenderType.textPolygonOffset(texture);
    }

    public static RenderType textIntensityPolygonOffset(ResourceLocation texture) {
        return RenderType.textIntensityPolygonOffset(texture);
    }

    public static RenderType textSeeThrough(ResourceLocation texture) {
        return RenderType.textSeeThrough(texture);
    }

    public static RenderType textBackgroundSeeThrough() {
        return RenderType.textBackgroundSeeThrough();
    }

    public static RenderType textIntensitySeeThrough(ResourceLocation texture) {
        return RenderType.textIntensitySeeThrough(texture);
    }

    public static RenderType lightning() {
        return RenderType.lightning();
    }

    public static RenderType dragonRays() {
        return RenderType.dragonRays();
    }

    public static RenderType dragonRaysDepth() {
        return RenderType.dragonRaysDepth();
    }

    public static RenderType endPortal() {
        return RenderType.endPortal();
    }

    public static RenderType endGateway() {
        return RenderType.endGateway();
    }

    public static RenderType lines() {
        return RenderType.lines();
    }

    /** 1.21.1's {@code lines} (it blends already). */
    public static RenderType linesTranslucent() {
        return RenderType.lines();
    }

    public static RenderType debugFilledBox() {
        return RenderType.debugFilledBox();
    }

    public static RenderType debugQuads() {
        return RenderType.debugQuads();
    }
}
