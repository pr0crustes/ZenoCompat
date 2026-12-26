package zenocompat.client.resources.model.sprite;

import net.minecraft.resources.ResourceLocation;

/**
 * 26.1's sprite reference (a sprite of the block atlas). Not 1.21.1's {@code net.minecraft.client.resources.model.Material},
 * which also names the atlas: {@link #toVanilla} gives that one.
 */
public record Material(ResourceLocation sprite, boolean forceTranslucent) {
    public Material(ResourceLocation sprite) {
        this(sprite, false);
    }

    public Material withForceTranslucent(boolean forceTranslucent) {
        return new Material(sprite, forceTranslucent);
    }

    /** The 1.21.1 material of this sprite on the block atlas. */
    @SuppressWarnings("deprecation")
    public net.minecraft.client.resources.model.Material toVanilla() {
        return new net.minecraft.client.resources.model.Material(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS, sprite);
    }
}
