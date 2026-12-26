package zenocompat.client.event;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jspecify.annotations.Nullable;
import zenocompat.ZenoCompat;
import zenocompat.client.fluid.FluidTintSource;
import zenocompat.client.renderer.block.FluidModel;

/**
 * NeoForge 26.1's {@code RegisterFluidModelsEvent} on the mod buses: posted to every mod while 1.21.1's
 * {@link RegisterClientExtensionsEvent} runs (26.1 fires it during model loading). Each model becomes the
 * {@link IClientFluidTypeExtensions} of the fluid's {@link FluidType}, so one model per fluid type: the source and
 * flowing fluids of a type share it.
 */
public final class RegisterFluidModelsEvent extends Event implements IModBusEvent {
    private final RegisterClientExtensionsEvent event;

    private RegisterFluidModelsEvent(RegisterClientExtensionsEvent event) {
        this.event = event;
    }

    public void register(FluidModel.Unbaked model, Supplier<? extends Fluid> fluid) {
        register(model, fluid.get());
    }

    public void register(FluidModel.Unbaked model, Fluid fluid) {
        event.registerFluidType(extensions(model, fluid), fluid.getFluidType());
    }

    public void register(FluidModel.Unbaked model, Supplier<? extends Fluid> stillFluid, Supplier<? extends Fluid> flowingFluid) {
        register(model, stillFluid.get(), flowingFluid.get());
    }

    /** The flowing fluid normally shares the still fluid's type; a type of its own gets the model too. */
    public void register(FluidModel.Unbaked model, Fluid stillFluid, Fluid flowingFluid) {
        register(model, stillFluid);
        if (flowingFluid.getFluidType() != stillFluid.getFluidType()) register(model, flowingFluid);
    }

    /** The 1.21.1 client extensions drawing a fluid with a 26.1 fluid model. */
    public static IClientFluidTypeExtensions extensions(FluidModel.Unbaked model, Fluid fluid) {
        ResourceLocation still = model.stillMaterial().sprite();
        ResourceLocation flowing = model.flowingMaterial().sprite();
        @Nullable ResourceLocation overlay = model.overlayMaterial() == null ? null : model.overlayMaterial().sprite();
        @Nullable FluidTintSource tint = model.fluidTintSource();
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flowing;
            }

            @Override
            public @Nullable ResourceLocation getOverlayTexture() {
                return overlay;
            }

            @Override
            public int getTintColor() {
                return tint == null ? -1 : tint.color(fluid.defaultFluidState());
            }

            @Override
            public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
                return tint == null ? -1 : tint.colorInWorld(state, state.createLegacyBlock(), getter, pos);
            }

            @Override
            public int getTintColor(FluidStack stack) {
                return tint == null ? -1 : tint.colorAsStack(stack);
            }
        };
    }

    /** Posts the event; NeoForge 21.1 still wants the mod bus named here. */
    @SuppressWarnings("removal")
    @EventBusSubscriber(modid = ZenoCompat.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Poster {
        private Poster() {}

        @SubscribeEvent
        public static void onClientExtensions(RegisterClientExtensionsEvent event) {
            ModLoader.postEvent(new RegisterFluidModelsEvent(event));
        }
    }
}
