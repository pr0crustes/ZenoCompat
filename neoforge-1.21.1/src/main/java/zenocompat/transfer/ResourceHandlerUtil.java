/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.ResourceHandlerUtil
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-19.
 */
package zenocompat.transfer;

import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.resource.Resource;
import zenocompat.transfer.resource.ResourceStack;
import zenocompat.transfer.transaction.Transaction;
import zenocompat.transfer.transaction.TransactionContext;

/** The helpers of 26.1's {@code ResourceHandlerUtil} that mods use (stacking insert, filtered extract). */
public final class ResourceHandlerUtil {
    private ResourceHandlerUtil() {}

    /** Inserts into filled indices first, then empty ones; a null transaction opens (and commits) a root one. */
    public static <T extends Resource> int insertStacking(@Nullable ResourceHandler<T> handler, T resource, int amount, @Nullable TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (handler == null || amount == 0) return 0;
        try (Transaction tx = Transaction.open(transaction)) {
            int inserted = 0;
            int size = handler.size();
            for (int index = 0; index < size; index++) {
                if (!handler.getResource(index).isEmpty()) {
                    inserted += handler.insert(index, resource, amount - inserted, tx);
                    if (inserted == amount) break;
                }
            }
            if (inserted < amount) {
                for (int index = 0; index < size; index++) {
                    if (handler.getResource(index).isEmpty()) {
                        inserted += handler.insert(index, resource, amount - inserted, tx);
                        if (inserted == amount) break;
                    }
                }
            }
            tx.commit();
            return inserted;
        }
    }

    /** Extracts the first non-empty resource that matches the filter; null when nothing came out. */
    @Nullable
    public static <T extends Resource> ResourceStack<T> extractFirst(@Nullable ResourceHandler<T> handler, Predicate<T> filter, int amount,
            @Nullable TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(amount);
        if (handler == null || amount == 0) return null;
        T resource = findExtractableResource(handler, filter, transaction);
        if (resource == null) return null;
        try (Transaction tx = Transaction.open(transaction)) {
            int extracted = handler.extract(resource, amount, tx);
            if (extracted > 0) {
                tx.commit();
                return new ResourceStack<>(resource, extracted);
            }
            return null;
        }
    }

    /** The first non-empty resource that matches the filter and can be extracted (checked in a rolled back transaction). */
    @Nullable
    public static <T extends Resource> T findExtractableResource(ResourceHandler<T> handler, Predicate<T> filter, @Nullable TransactionContext transaction) {
        try (Transaction temp = Transaction.open(transaction)) {
            int size = handler.size();
            for (int index = 0; index < size; index++) {
                T resource = handler.getResource(index);
                if (!resource.isEmpty() && filter.test(resource) && handler.extract(index, resource, handler.getAmountAsInt(index), temp) > 0) return resource;
            }
            return null;
        }
    }
}
