/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.access.PlayerItemAccess
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.access;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.item.VanillaContainerWrapper;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * An index of a handler that belongs to a player (an inventory slot, the cursor). New items go there first, then into
 * the main inventory, and the rest is dropped at the player when the root transaction commits: inserts always
 * succeed.
 */
final class PlayerItemAccess implements ItemAccess {
    private final Player player;
    private final ResourceHandler<ItemResource> handler;
    private final int index;
    private final Overflow overflow = new Overflow();
    private List<ItemStack> pending = List.of();

    PlayerItemAccess(Player player, ResourceHandler<ItemResource> handler, int index) {
        this.player = player;
        this.handler = handler;
        this.index = index;
    }

    @Override
    public ItemResource getResource() {
        return handler.getResource(index);
    }

    @Override
    public int getAmount() {
        return handler.getAmountAsInt(index);
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int moved = handler.insert(index, resource, amount, transaction);
        ResourceHandler<ItemResource> inventory = VanillaContainerWrapper.of(player.getInventory());
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE && moved < amount; slot++) {
            if (!inventory.getResource(slot).isEmpty()) moved += inventory.insert(slot, resource, amount - moved, transaction);
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE && moved < amount; slot++) {
            moved += inventory.insert(slot, resource, amount - moved, transaction);
        }
        if (moved < amount) {
            overflow.updateSnapshots(transaction);
            List<ItemStack> next = new ArrayList<>(pending);
            next.add(resource.toStack(amount - moved));
            pending = List.copyOf(next);
        }
        return amount;
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        return handler.extract(index, resource, amount, transaction);
    }

    private final class Overflow extends SnapshotJournal<List<ItemStack>> {
        @Override
        protected List<ItemStack> createSnapshot() {
            return pending;
        }

        @Override
        protected void revertToSnapshot(List<ItemStack> snapshot) {
            pending = snapshot;
        }

        @Override
        protected void onRootCommit(List<ItemStack> before) {
            List<ItemStack> drops = pending;
            pending = List.of();
            for (ItemStack stack : drops) {
                // Leftovers that can no longer fit (a stack may be bigger than its max size) are split by the inventory.
                player.getInventory().placeItemBackInInventory(stack);
            }
        }
    }
}
