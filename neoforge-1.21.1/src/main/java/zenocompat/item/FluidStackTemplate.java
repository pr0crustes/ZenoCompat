/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: the net.neoforged.neoforge.transfer package
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18 to 2026-12-19.
 */
package zenocompat.item;

import com.mojang.serialization.Codec;
import net.neoforged.neoforge.fluids.FluidStack;

/** 26.1's {@code FluidStackTemplate} on 1.21.1: a fluid stack kept as a template and copied on {@link #create}. */
public record FluidStackTemplate(FluidStack stack) {
    public static final Codec<FluidStackTemplate> CODEC = FluidStack.CODEC.xmap(FluidStackTemplate::new, FluidStackTemplate::stack);

    public static FluidStackTemplate fromNonEmptyStack(FluidStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("empty stack");
        return new FluidStackTemplate(stack.copy());
    }

    public FluidStack create() {
        return stack.copy();
    }

    /** 26.1's template is a value: equal when fluid, amount and components are. (1.21.1's FluidStack compares by identity.) */
    @Override
    public boolean equals(Object other) {
        return other instanceof FluidStackTemplate that && FluidStack.matches(stack, that.stack);
    }

    @Override
    public int hashCode() {
        return 31 * FluidStack.hashFluidAndComponents(stack) + stack.getAmount();
    }
}
