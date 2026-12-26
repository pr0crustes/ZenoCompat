/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.fluid.FluidUtil
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import zenocompat.caps.ZCaps;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.transaction.Transaction;
import zenocompat.transfer.transaction.TransactionContext;

/** Fluid helpers of the 26.1 Transfer API (the ones in use), on the transactional handlers. */
public final class FluidUtil {
    private FluidUtil() {}

    /** The contents of one index as a stack. */
    public static FluidStack getStack(ResourceHandler<FluidResource> handler, int index) {
        FluidResource resource = handler.getResource(index);
        int amount = handler.getAmountAsInt(index);
        return resource.isEmpty() || amount <= 0 ? FluidStack.EMPTY : resource.toStack(amount);
    }

    /** The first fluid held by one item of {@code stack}, or empty. */
    public static FluidStack getFirstStackContained(ItemStack stack) {
        if (stack.isEmpty()) return FluidStack.EMPTY;
        ResourceHandler<FluidResource> handler = ItemAccess.forStack(stack.copyWithCount(1)).getCapability(ZCaps.Fluid.ITEM);
        if (handler == null) return FluidStack.EMPTY;
        for (int i = 0; i < handler.size(); i++) {
            FluidStack contained = getStack(handler, i);
            if (!contained.isEmpty()) return contained;
        }
        return FluidStack.EMPTY;
    }

    /** A player uses the held container on the fluid handler of a block side. */
    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, Level level, BlockPos pos, @Nullable Direction side) {
        return interactWithFluidHandler(player, hand, level, pos, side, null);
    }

    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, Level level, BlockPos pos, @Nullable Direction side,
                                                   @Nullable TransactionContext transaction) {
        ResourceHandler<FluidResource> handler = level.getCapability(ZCaps.Fluid.BLOCK, pos, side);
        return handler != null && interactWithFluidHandler(player, hand, pos, handler, transaction);
    }

    /** A player uses the held container on {@code handler}: fills the container from it, else empties it into it. */
    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, @Nullable BlockPos pos, ResourceHandler<FluidResource> handler) {
        return interactWithFluidHandler(player, hand, pos, handler, null);
    }

    public static boolean interactWithFluidHandler(Player player, InteractionHand hand, @Nullable BlockPos pos, ResourceHandler<FluidResource> handler,
                                                   @Nullable TransactionContext transaction) {
        if (player.getItemInHand(hand).isEmpty()) return false;
        ResourceHandler<FluidResource> item = ItemAccess.forPlayerInteraction(player, hand).getCapability(ZCaps.Fluid.ITEM);
        if (item == null) return false;
        try (Transaction tx = Transaction.open(transaction)) {
            boolean pickup = true;
            FluidStack moved = move(handler, item, tx);
            if (moved.isEmpty()) {
                pickup = false;
                moved = move(item, handler, tx);
            }
            if (moved.isEmpty()) return false;
            tx.commit();
            Vec3 at = pos != null ? Vec3.atCenterOf(pos) : player.position();
            triggerSoundAndGameEvent(FluidResource.of(moved), player.level(), at, player, pickup);
            return true;
        }
    }

    /** Plays the container fill or empty sound of the fluid and sends the matching game event. */
    public static void triggerSoundAndGameEvent(FluidResource resource, Level level, Vec3 position, @Nullable Player player, boolean pickup) {
        SoundEvent sound = resource.getFluidType().getSound(player, level, BlockPos.containing(position),
                pickup ? SoundActions.BUCKET_FILL : SoundActions.BUCKET_EMPTY);
        if (sound != null) level.playSound(null, position.x, position.y, position.z, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, pickup ? GameEvent.FLUID_PICKUP : GameEvent.FLUID_PLACE, position);
    }

    /** Moves as much as possible of the first fluid of {@code from} that {@code to} takes; returns what moved. */
    private static FluidStack move(ResourceHandler<FluidResource> from, ResourceHandler<FluidResource> to, TransactionContext transaction) {
        for (int i = 0; i < from.size(); i++) {
            FluidResource resource = from.getResource(i);
            int amount = from.getAmountAsInt(i);
            if (resource.isEmpty() || amount <= 0) continue;
            int fits;
            try (Transaction simulation = Transaction.open(transaction)) {
                fits = to.insert(resource, amount, simulation);
            }
            if (fits <= 0) continue;
            try (Transaction tx = Transaction.open(transaction)) {
                int taken = from.extract(i, resource, fits, tx);
                if (taken > 0 && to.insert(resource, taken, tx) == taken) {
                    tx.commit();
                    return resource.toStack(taken);
                }
            }
        }
        return FluidStack.EMPTY;
    }
}
