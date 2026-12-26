/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.resource.ResourceStack
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.resource;

/** A resource with an amount. */
public record ResourceStack<T extends Resource>(T resource, int amount) {
    public boolean isEmpty() {
        return amount <= 0 || resource.isEmpty();
    }
}
