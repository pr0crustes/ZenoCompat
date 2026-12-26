/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.TransferPreconditions
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer;

import zenocompat.transfer.resource.Resource;

public final class TransferPreconditions {
    private TransferPreconditions() {}

    public static void checkNonNegative(long amount) {
        if (amount < 0) throw new IllegalArgumentException("Amount may not be negative: " + amount);
    }

    public static void checkNonEmpty(Resource resource) {
        if (resource.isEmpty()) throw new IllegalArgumentException("Resource may not be empty");
    }

    public static void checkNonEmptyNonNegative(Resource resource, long amount) {
        checkNonEmpty(resource);
        checkNonNegative(amount);
    }
}
