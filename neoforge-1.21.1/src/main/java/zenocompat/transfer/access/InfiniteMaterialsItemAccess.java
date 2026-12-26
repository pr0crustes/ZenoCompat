/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.access.InfiniteMaterialsItemAccess
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.access;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Creative use: the held item never changes. Extracting it always works; new items are accepted and, on root commit,
 * added to the inventory unless it already holds the same item and components.
 */
final class InfiniteMaterialsItemAccess implements ItemAccess {
    private final Player player;
    private final ItemResource resource;
    private final int amount;
    private final Added added = new Added();
    private List<ItemStack> pending = List.of();

    InfiniteMaterialsItemAccess(Player player, ItemResource resource, int amount) {
        this.player = player;
        this.resource = resource;
        this.amount = amount;
    }

    @Override
    public ItemResource getResource() {
        return resource;
    }

    @Override
    public int getAmount() {
        return amount;
    }

    @Override
    public int insert(ItemResource newResource, int count, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(newResource, count);
        if (count == 0) return 0;
        added.updateSnapshots(transaction);
        List<ItemStack> next = new ArrayList<>(pending);
        next.add(newResource.toStack());
        pending = List.copyOf(next);
        return count;
    }

    @Override
    public int extract(ItemResource oldResource, int count, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(oldResource, count);
        return oldResource.equals(resource) ? count : 0;
    }

    private final class Added extends SnapshotJournal<List<ItemStack>> {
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
            List<ItemStack> stacks = pending;
            pending = List.of();
            for (ItemStack stack : stacks) {
                if (!player.getInventory().contains(s -> ItemStack.isSameItemSameComponents(s, stack))) player.getInventory().add(stack);
            }
        }
    }
}
