/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.fluid.FluidResource
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.fluid;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import zenocompat.transfer.resource.RegisteredResource;

/** A fluid with its components, without an amount. Immutable. */
public final class FluidResource implements RegisteredResource<Fluid> {
    public static final FluidResource EMPTY = new FluidResource(FluidStack.EMPTY);
    public static final Codec<FluidResource> CODEC = FluidStack.fixedAmountCodec(FluidType.BUCKET_VOLUME).xmap(FluidResource::of, r -> r.toStack(FluidType.BUCKET_VOLUME));
    public static final Codec<FluidResource> OPTIONAL_CODEC = FluidStack.OPTIONAL_CODEC.xmap(FluidResource::of, r -> r.toStack(FluidType.BUCKET_VOLUME));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidResource> STREAM_CODEC =
            FluidStack.OPTIONAL_STREAM_CODEC.map(FluidResource::of, r -> r.toStack(1));

    private final FluidStack stack;

    private FluidResource(FluidStack stack) {
        this.stack = stack;
    }

    public static FluidResource of(FluidStack stack) {
        return stack.isEmpty() ? EMPTY : new FluidResource(stack.copyWithAmount(1));
    }

    public static FluidResource of(Fluid fluid) {
        return of(new FluidStack(fluid, 1));
    }

    public static FluidResource of(Holder<Fluid> fluid) {
        return of(new FluidStack(fluid, 1));
    }

    @Override
    public Fluid value() {
        return stack.getFluid();
    }

    public Fluid getFluid() {
        return stack.getFluid();
    }

    @Override
    public Holder<Fluid> typeHolder() {
        return stack.getFluidHolder();
    }

    public FluidType getFluidType() {
        return stack.getFluidType();
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    public DataComponentMap getComponents() {
        return stack.getComponents();
    }

    public <D> @org.jetbrains.annotations.Nullable D get(net.minecraft.core.component.DataComponentType<D> type) {
        return stack.get(type);
    }

    public <D> D getOrDefault(net.minecraft.core.component.DataComponentType<? extends D> type, D defaultValue) {
        return stack.getOrDefault(type, defaultValue);
    }

    public boolean has(net.minecraft.core.component.DataComponentType<?> type) {
        return stack.has(type);
    }

    public DataComponentPatch getComponentsPatch() {
        return stack.getComponentsPatch();
    }

    public boolean isComponentsPatchEmpty() {
        return stack.getComponentsPatch().isEmpty();
    }

    public FluidStack toStack(int amount) {
        return isEmpty() || amount <= 0 ? FluidStack.EMPTY : stack.copyWithAmount(amount);
    }

    public boolean is(FluidType type) {
        return stack.is(type);
    }

    public boolean is(Fluid fluid) {
        return stack.is(fluid);
    }

    @Override
    public boolean is(TagKey<Fluid> tag) {
        return stack.is(tag);
    }

    public boolean matches(FluidStack other) {
        return isEmpty() ? other.isEmpty() : FluidStack.isSameFluidSameComponents(stack, other);
    }

    public Component getHoverName() {
        return stack.getHoverName();
    }

    @Override
    public boolean equals(Object obj) {
        return obj == this || obj instanceof FluidResource other && FluidStack.isSameFluidSameComponents(stack, other.stack);
    }

    @Override
    public int hashCode() {
        return FluidStack.hashFluidAndComponents(stack);
    }

    @Override
    public String toString() {
        return "FluidResource[" + stack.getFluidHolder().getRegisteredName() + "]";
    }
}
