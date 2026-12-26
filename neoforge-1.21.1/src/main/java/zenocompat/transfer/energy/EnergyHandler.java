/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.energy.EnergyHandler
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.energy;

import zenocompat.transfer.transaction.TransactionContext;

/** Transactional energy storage (FE). */
public interface EnergyHandler {
    long getAmountAsLong();

    default int getAmountAsInt() {
        return (int) Math.min(Integer.MAX_VALUE, getAmountAsLong());
    }

    long getCapacityAsLong();

    default int getCapacityAsInt() {
        return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong());
    }

    int insert(int amount, TransactionContext transaction);

    int extract(int amount, TransactionContext transaction);
}
