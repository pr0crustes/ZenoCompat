/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.access.ItemAccess
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.access;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.ItemCapability;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.TransferPreconditions;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.item.VanillaContainerWrapper;
import zenocompat.transfer.transaction.Transaction;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Where an item that is queried for a capability lives (a stack, a player's slot, a handler index), so that the
 * item's handler can change the item through it (a filled bucket replacing an empty one). 1.21.1 implementation of
 * the 26.1 interface.
 */
public interface ItemAccess {
    /** The item in a player's hand; for players with infinite materials, a copy that never runs out. */
    static ItemAccess forPlayerInteraction(Player player, InteractionHand hand) {
        if (player.hasInfiniteMaterials()) return forInfiniteMaterials(player, player.getItemInHand(hand));
        return forPlayerSlot(player, hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : Inventory.SLOT_OFFHAND);
    }

    /** Creative use: the contents never change; new items go to the inventory unless it already has them. */
    static ItemAccess forInfiniteMaterials(Player player, ItemStack contents) {
        if (!player.hasInfiniteMaterials()) throw new IllegalArgumentException("Player " + player + " does not have infinite materials");
        return new InfiniteMaterialsItemAccess(player, ItemResource.of(contents), contents.getCount());
    }

    /** The stack a player carries on the cursor of a menu. */
    static ItemAccess forPlayerCursor(Player player, AbstractContainerMenu menu) {
        SimpleContainer cursor = new SimpleContainer(1) {
            @Override
            public ItemStack getItem(int index) {
                return menu.getCarried();
            }

            @Override
            public void setItem(int index, ItemStack stack) {
                menu.setCarried(stack);
            }
        };
        return new PlayerItemAccess(player, VanillaContainerWrapper.ofUncached(cursor), 0);
    }

    /** A slot of the player's inventory; items that do not fit back go to the inventory, then to the ground. */
    static ItemAccess forPlayerSlot(Player player, int slot) {
        return new PlayerItemAccess(player, VanillaContainerWrapper.of(player.getInventory()), slot);
    }

    /** An index of a handler; new items go to that index first, then anywhere in the handler. */
    static ItemAccess forHandlerIndex(ResourceHandler<ItemResource> handler, int index) {
        return new HandlerItemAccess(handler, index, false);
    }

    /** An index of a handler; new items only go to that index. */
    static ItemAccess forHandlerIndexStrict(ResourceHandler<ItemResource> handler, int index) {
        return new HandlerItemAccess(handler, index, true);
    }

    /** A stack, changed in place on root commit; only the same item can be put back into it. */
    static ItemAccess forStack(ItemStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Expected stack to be non-empty.");
        return new StackItemAccess(stack, false);
    }

    /** The same access, seen as holding at most one item. */
    default ItemAccess oneByOne() {
        return new OneByOneItemAccess(this);
    }

    default <T> @Nullable T getCapability(ItemCapability<T, ItemAccess> capability) {
        return capability.getCapability(getResource().toStack(), this);
    }

    ItemResource getResource();

    int getAmount();

    int insert(ItemResource resource, int amount, TransactionContext transaction);

    int extract(ItemResource resource, int amount, TransactionContext transaction);

    /** Replaces {@code amount} of the current item by as many {@code newResource}: all or nothing. */
    default int exchange(ItemResource newResource, int amount, @Nullable TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(newResource, amount);
        ItemResource current = getResource();
        TransferPreconditions.checkNonEmpty(current);
        try (Transaction tx = Transaction.open(transaction)) {
            int taken = extract(current, amount, tx);
            if (taken > 0 && insert(newResource, taken, tx) == taken) {
                tx.commit();
                return taken;
            }
        }
        return 0;
    }
}
