/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.access.HandlerItemAccess
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.access;

import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.TransactionContext;

/** An index of an item handler; unless strict, new items that do not fit there go anywhere in the handler. */
record HandlerItemAccess(ResourceHandler<ItemResource> handler, int index, boolean strict) implements ItemAccess {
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
        if (!strict && moved < amount) moved += handler.insert(resource, amount - moved, transaction);
        return moved;
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        return handler.extract(index, resource, amount, transaction);
    }
}
