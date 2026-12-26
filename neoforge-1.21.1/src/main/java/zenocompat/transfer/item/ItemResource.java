/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.item.ItemResource
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.item;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.resource.RegisteredResource;

/** An item with its components, without a count. Immutable; backed by a one-item stack that is never handed out. */
public final class ItemResource implements RegisteredResource<Item> {
    public static final ItemResource EMPTY = new ItemResource(ItemStack.EMPTY);
    public static final Codec<ItemResource> CODEC = ItemStack.SINGLE_ITEM_CODEC.xmap(ItemResource::of, ItemResource::toStack);
    public static final Codec<ItemResource> OPTIONAL_CODEC = ItemStack.OPTIONAL_CODEC.xmap(ItemResource::of, ItemResource::toStack);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemResource> STREAM_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.map(ItemResource::of, ItemResource::toStack);

    private final ItemStack stack;

    private ItemResource(ItemStack stack) {
        this.stack = stack;
    }

    public static ItemResource of(ItemStack stack) {
        return stack.isEmpty() ? EMPTY : new ItemResource(stack.copyWithCount(1));
    }

    public static ItemResource of(ItemLike item) {
        return of(new ItemStack(item));
    }

    public static ItemResource of(ItemLike item, DataComponentPatch patch) {
        return of(new ItemStack(item.asItem().builtInRegistryHolder(), 1, patch));
    }

    public static ItemResource of(Holder<Item> holder) {
        return of(new ItemStack(holder));
    }

    @Override
    public Item value() {
        return stack.getItem();
    }

    public Item getItem() {
        return stack.getItem();
    }

    @Override
    public Holder<Item> typeHolder() {
        return stack.getItemHolder();
    }

    @Override
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    public boolean matches(ItemStack other) {
        return isEmpty() ? other.isEmpty() : ItemStack.isSameItemSameComponents(stack, other);
    }

    public boolean is(ItemLike item) {
        return stack.is(item.asItem());
    }

    @Override
    public boolean is(TagKey<Item> tag) {
        return stack.is(tag);
    }

    public boolean isComponentsPatchEmpty() {
        return stack.getComponentsPatch().isEmpty();
    }

    public <D> ItemResource with(DataComponentType<D> type, @Nullable D data) {
        ItemStack copy = stack.copy();
        copy.set(type, data);
        return of(copy);
    }

    public ItemResource without(DataComponentType<?> type) {
        ItemStack copy = stack.copy();
        copy.remove(type);
        return of(copy);
    }

    public <D> @Nullable D get(DataComponentType<D> type) {
        return stack.get(type);
    }

    public <D> D getOrDefault(DataComponentType<? extends D> type, D defaultValue) {
        return stack.getOrDefault(type, defaultValue);
    }

    public boolean has(DataComponentType<?> type) {
        return stack.has(type);
    }

    public DataComponentMap getComponents() {
        return stack.getComponents();
    }

    public DataComponentPatch getComponentsPatch() {
        return stack.getComponentsPatch();
    }

    public ItemStack toStack(int count) {
        return isEmpty() || count <= 0 ? ItemStack.EMPTY : stack.copyWithCount(count);
    }

    public ItemStack toStack() {
        return toStack(1);
    }

    public int getMaxStackSize() {
        return stack.getMaxStackSize();
    }

    public Component getHoverName() {
        return stack.getHoverName();
    }

    @Override
    public boolean equals(Object obj) {
        return obj == this || obj instanceof ItemResource other && ItemStack.isSameItemSameComponents(stack, other.stack);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(stack);
    }

    @Override
    public String toString() {
        return "ItemResource[" + stack + "]";
    }
}
