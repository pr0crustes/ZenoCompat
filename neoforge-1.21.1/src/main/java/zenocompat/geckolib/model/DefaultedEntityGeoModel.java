package zenocompat.geckolib.model;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import zenocompat.client.renderer.entity.state.EntityRenderState;
import zenocompat.geckolib.renderer.base.GeoRenderState;
import zenocompat.geckolib.renderer.base.GeoRenderer;

/**
 * GeckoLib 5's entity model with the default asset paths ({@code geo/entity/<path>.geo.json},
 * {@code animations/entity/<path>.animation.json}, {@code textures/entity/<path>.png}), over GeckoLib 4's.
 *
 * <p>GeckoLib 5 picks the model and texture from the render state: override {@link #getTextureResource(GeoRenderState)}
 * or {@link #getModelResource(GeoRenderState)}. GeckoLib 4 asks with the animatable and the renderer; this class
 * answers with the renderer's current state ({@link GeoRenderer#currentRenderState()}), or an empty state when the
 * renderer is not one of the library's or no pass is running. The {@code withAlt...} builders return GeckoLib 4's type.
 */
public class DefaultedEntityGeoModel<T extends GeoAnimatable> extends software.bernie.geckolib.model.DefaultedEntityGeoModel<T> {
    public <E extends Entity & GeoAnimatable> DefaultedEntityGeoModel(EntityType<E> entityType) {
        this(BuiltInRegistries.ENTITY_TYPE.getKey(entityType));
    }

    public DefaultedEntityGeoModel(ResourceLocation assetSubpath) {
        super(assetSubpath);
    }

    /** The model file for the state; by default the defaulted path. */
    @SuppressWarnings("unchecked")
    public ResourceLocation getModelResource(GeoRenderState renderState) {
        return super.getModelResource((T) null);  // GeckoLib 4's defaulted path ignores the animatable
    }

    /** The texture for the state; by default the defaulted path. */
    @SuppressWarnings("unchecked")
    public ResourceLocation getTextureResource(GeoRenderState renderState) {
        return super.getTextureResource((T) null);
    }

    @Override
    public ResourceLocation getModelResource(T animatable, software.bernie.geckolib.renderer.@Nullable GeoRenderer<T> renderer) {
        return getModelResource(stateOf(renderer));
    }

    @Override
    public ResourceLocation getTextureResource(T animatable, software.bernie.geckolib.renderer.@Nullable GeoRenderer<T> renderer) {
        return getTextureResource(stateOf(renderer));
    }

    private static GeoRenderState stateOf(software.bernie.geckolib.renderer.@Nullable GeoRenderer<?> renderer) {
        GeoRenderState state = renderer instanceof GeoRenderer<?, ?, ?> geo ? geo.currentRenderState() : null;
        return state != null ? state : new EntityRenderState();
    }
}
