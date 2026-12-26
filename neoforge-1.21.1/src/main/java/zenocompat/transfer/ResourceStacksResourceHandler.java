/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.ResourceStacksResourceHandler
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer;

import com.mojang.serialization.Codec;
import net.minecraft.core.NonNullList;
import zenocompat.transfer.resource.Resource;
import zenocompat.transfer.resource.ResourceStack;

/** A stacks handler for resources that have no stack class of their own (gases). */
public abstract class ResourceStacksResourceHandler<R extends Resource> extends StacksResourceHandler<ResourceStack<R>, R> {
    public ResourceStacksResourceHandler(int size, R emptyResource, Codec<ResourceStack<R>> stackCodec) {
        super(size, new ResourceStack<>(emptyResource, 0), stackCodec);
    }

    public ResourceStacksResourceHandler(NonNullList<ResourceStack<R>> stacks, R emptyResource, Codec<ResourceStack<R>> stackCodec) {
        super(stacks, new ResourceStack<>(emptyResource, 0), stackCodec);
    }

    @Override
    public R getResourceFrom(ResourceStack<R> stack) {
        return stack.resource();
    }

    @Override
    public int getAmountFrom(ResourceStack<R> stack) {
        return stack.amount();
    }

    @Override
    protected ResourceStack<R> getStackFrom(R resource, int amount) {
        return resource.isEmpty() || amount <= 0 ? emptyStack : new ResourceStack<>(resource, amount);
    }

    @Override
    protected ResourceStack<R> copyOf(ResourceStack<R> stack) {
        return stack;
    }

    @Override
    public boolean matches(ResourceStack<R> stack, R resource) {
        return stack.resource().equals(resource);
    }
}
