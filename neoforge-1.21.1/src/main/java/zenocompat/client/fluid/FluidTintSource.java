/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.client.fluid.FluidTintSource
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.client.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidStack;
import zenocompat.client.color.BlockTintSource;

/** NeoForge 26.1's fluid tint: in the world, as a stack (buckets, screens), and as the fluid's block. */
public interface FluidTintSource extends BlockTintSource {
    int color(FluidState state);

    default int colorInWorld(FluidState fluidState, BlockState blockState, BlockAndTintGetter level, BlockPos pos) {
        return color(fluidState);
    }

    default int colorAsStack(FluidStack stack) {
        return color(stack.getFluid().defaultFluidState());
    }

    @Override
    default int color(BlockState state) {
        return color(state.getFluidState());
    }

    @Override
    default int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return colorInWorld(state.getFluidState(), state, level, pos);
    }
}
