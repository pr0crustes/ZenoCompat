/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.transaction.TransactionContext
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.transaction;

/** An open transaction as seen by the operations that take part in it. */
public sealed interface TransactionContext permits Transaction {
    /** 0 for a root transaction, +1 for every nested level. */
    int depth();
}
