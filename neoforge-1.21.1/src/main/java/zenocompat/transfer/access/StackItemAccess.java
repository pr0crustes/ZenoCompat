/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.access.StackItemAccess
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.access;

import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.world.item.ItemStack;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * An access over one stack. Inside a transaction it works on its own copy of the contents; the root commit writes
 * them back into the original stack (count and components, in place). A replaceable access may also end up holding
 * another item: {@link #result()} is then a new stack.
 */
public final class StackItemAccess implements ItemAccess {
    private final ItemStack stack;
    private final boolean replaceable;
    private ItemStack result;
    private ItemResource resource = ItemResource.EMPTY;
    private int amount;
    private final Journal journal = new Journal();

    public StackItemAccess(ItemStack stack, boolean replaceable) {
        this.stack = stack;
        this.replaceable = replaceable;
        this.result = stack;
    }

    /** The stack the access holds now: the original stack unless the item was replaced. */
    public ItemStack result() {
        return result;
    }

    private void load() {
        if (!journal.isInTransaction()) {
            resource = ItemResource.of(result);
            amount = result.getCount();
        }
    }

    @Override
    public ItemResource getResource() {
        return journal.isInTransaction() ? resource : ItemResource.of(result);
    }

    @Override
    public int getAmount() {
        return journal.isInTransaction() ? amount : result.getCount();
    }

    @Override
    public int insert(ItemResource newResource, int count, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(newResource, count);
        load();
        boolean empty = amount == 0 || resource.isEmpty();
        if (!empty && !resource.equals(newResource)) return 0;
        if (!replaceable && !newResource.is(stack.getItem())) return 0;
        int moved = Math.min(count, Math.max(newResource.getMaxStackSize(), empty ? 0 : amount) - (empty ? 0 : amount));
        if (moved <= 0) return 0;
        journal.updateSnapshots(transaction);
        resource = newResource;
        amount = (empty ? 0 : amount) + moved;
        return moved;
    }

    @Override
    public int extract(ItemResource oldResource, int count, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(oldResource, count);
        load();
        if (amount == 0 || !resource.equals(oldResource)) return 0;
        int moved = Math.min(count, amount);
        if (moved <= 0) return 0;
        journal.updateSnapshots(transaction);
        amount -= moved;
        if (amount == 0) resource = ItemResource.EMPTY;
        return moved;
    }

    private void writeBack() {
        if (amount == 0 || resource.isEmpty()) {
            stack.setCount(0);
            result = replaceable ? ItemStack.EMPTY : stack;
        } else if (resource.is(stack.getItem())) {
            stack.setCount(amount);
            if (stack.getComponents() instanceof PatchedDataComponentMap components) components.restorePatch(resource.getComponentsPatch());
            else stack.applyComponents(resource.getComponentsPatch());
            result = stack;
        } else {
            result = resource.toStack(amount);
        }
    }

    private record State(ItemResource resource, int amount) {}

    private final class Journal extends SnapshotJournal<State> {
        @Override
        protected State createSnapshot() {
            return new State(resource, amount);
        }

        @Override
        protected void revertToSnapshot(State snapshot) {
            resource = snapshot.resource();
            amount = snapshot.amount();
        }

        @Override
        protected void onRootCommit(State before) {
            writeBack();
        }
    }
}
