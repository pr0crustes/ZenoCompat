/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.resource.RegisteredResource
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.resource;

import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.TagKey;

/** A resource that is an instance of a registered type (an item, a fluid), with or without components. */
public interface RegisteredResource<T> extends Resource {
    T value();

    Holder<T> typeHolder();

    default boolean is(Predicate<Holder<T>> predicate) {
        return predicate.test(typeHolder());
    }

    default boolean is(TagKey<T> tag) {
        return typeHolder().is(tag);
    }

    default boolean is(Holder<T> type) {
        return typeHolder().is(type);
    }

    default boolean is(HolderSet<T> types) {
        return types.contains(typeHolder());
    }
}
