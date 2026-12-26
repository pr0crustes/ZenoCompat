/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.item.ResourceHandlerSlot
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.transaction.Transaction;

/**
 * A menu slot over one index of an item handler. Same copy-on-read scheme as NeoForge's {@code StackCopySlot}, whose
 * methods are final on 1.21.1 (26.1's slot lets subclasses override {@link #remove}).
 */
public class ResourceHandlerSlot extends Slot {
    private static final SimpleContainer EMPTY = new SimpleContainer(0);
    private @Nullable ItemStack cachedReturnedStack;
    private final ResourceHandler<ItemResource> handler;
    private final IndexModifier<ItemResource> modifier;

    public ResourceHandlerSlot(ResourceHandler<ItemResource> handler, IndexModifier<ItemResource> modifier, int index, int x, int y) {
        super(EMPTY, index, x, y);
        this.handler = handler;
        this.modifier = modifier;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && handler.isValid(getSlotIndex(), ItemResource.of(stack));
    }

    @Override
    public ItemStack getItem() {
        return cachedReturnedStack = getStackCopy();
    }

    @Override
    public void set(ItemStack stack) {
        setStackCopy(stack);
        cachedReturnedStack = stack;
    }

    @Override
    public void setChanged() {
        if (cachedReturnedStack != null) set(cachedReturnedStack);
    }

    @Override
    public ItemStack remove(int amount) {
        ItemStack stack = getStackCopy().copy();
        ItemStack removed = stack.split(amount);
        set(stack);
        cachedReturnedStack = null;
        return removed;
    }

    protected ItemStack getStackCopy() {
        return handler.getResource(getSlotIndex()).toStack(handler.getAmountAsInt(getSlotIndex()));
    }

    protected void setStackCopy(ItemStack stack) {
        modifier.set(getSlotIndex(), ItemResource.of(stack), stack.getCount());
    }

    @Override
    public void onQuickCraft(ItemStack oldStack, ItemStack newStack) {}

    @Override
    public int getMaxStackSize() {
        return handler.getCapacityAsInt(getSlotIndex(), ItemResource.EMPTY);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return handler.getCapacityAsInt(getSlotIndex(), ItemResource.of(stack));
    }

    @Override
    public boolean mayPickup(Player player) {
        ItemResource resource = handler.getResource(getSlotIndex());
        if (resource.isEmpty()) return false;
        try (Transaction tx = Transaction.openRoot()) {
            return handler.extract(getSlotIndex(), resource, 1, tx) == 1;
        }
    }

    public ResourceHandler<ItemResource> getResourceHandler() {
        return handler;
    }

    @Override
    public boolean isSameInventory(Slot other) {
        return other instanceof ResourceHandlerSlot slot && slot.handler == handler;
    }
}
