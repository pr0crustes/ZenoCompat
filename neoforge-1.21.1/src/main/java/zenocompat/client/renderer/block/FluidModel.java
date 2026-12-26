package zenocompat.client.renderer.block;

import org.jspecify.annotations.Nullable;
import zenocompat.client.fluid.FluidTintSource;
import zenocompat.client.resources.model.sprite.Material;

/** Holder of 26.1's {@code FluidModel.Unbaked}: on 1.21.1 a fluid's look is a {@code IClientFluidTypeExtensions}. */
public final class FluidModel {
    private FluidModel() {}

    /**
     * The sprites and tint of a fluid. 26.1's custom fluid renderer is not carried; a translucent material does not
     * change the 1.21.1 render layer (that comes from the fluid's block, as on 1.21.1).
     */
    public record Unbaked(Material stillMaterial, Material flowingMaterial, @Nullable Material overlayMaterial,
                          @Nullable FluidTintSource fluidTintSource) {}
}
