/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.StacksResourceHandler
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18.
 */
package zenocompat.transfer;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.NonNullList;
import zenocompat.storage.ValueInput;
import zenocompat.storage.ValueOutput;
import zenocompat.transfer.resource.Resource;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.TransactionContext;

/** A handler backed by a list of stacks, one journal per index. */
public abstract class StacksResourceHandler<S, T extends Resource> implements ResourceHandler<T> {
    public static final String VALUE_IO_KEY = "stacks";
    protected final S emptyStack;
    protected NonNullList<S> stacks;
    private final Codec<List<S>> codec;
    private final List<IndexJournal> journals = new ArrayList<>();

    protected StacksResourceHandler(int size, S emptyStack, Codec<S> stackCodec) {
        this(NonNullList.withSize(size, emptyStack), emptyStack, stackCodec);
    }

    protected StacksResourceHandler(NonNullList<S> stacks, S emptyStack, Codec<S> stackCodec) {
        this.emptyStack = emptyStack;
        this.codec = stackCodec.listOf();
        setStacks(stacks);
    }

    @SuppressWarnings("unchecked")
    private NonNullList<S> copy(List<S> list) {
        return NonNullList.of(emptyStack, (S[]) list.toArray());
    }

    protected void setStacks(NonNullList<S> stacks) {
        this.stacks = copy(stacks);
        while (journals.size() < this.stacks.size()) journals.add(new IndexJournal(journals.size()));
        while (journals.size() > this.stacks.size()) journals.removeLast();
    }

    public void serialize(ValueOutput output) {
        output.store(VALUE_IO_KEY, codec, stacks);
    }

    public void deserialize(ValueInput input) {
        input.read(VALUE_IO_KEY, codec).ifPresent(list -> setStacks(copy(list)));
    }

    public void set(int index, T resource, int amount) {
        TransferPreconditions.checkNonNegative(amount);
        if (resource.isEmpty() && amount > 0) throw new IllegalArgumentException("Empty resource with amount " + amount);
        S previous = stacks.set(index, getStackFrom(resource, amount));
        onContentsChanged(index, previous);
    }

    protected abstract T getResourceFrom(S stack);

    protected abstract int getAmountFrom(S stack);

    protected abstract S getStackFrom(T resource, int amount);

    protected abstract S copyOf(S stack);

    protected boolean matches(S stack, T resource) {
        return getResourceFrom(stack).equals(resource);
    }

    @Override
    public boolean isValid(int index, T resource) {
        return true;
    }

    protected abstract int getCapacity(int index, T resource);

    protected void onContentsChanged(int index, S previousContents) {}

    public NonNullList<S> copyToList() {
        return copy(stacks);
    }

    @Override
    public int size() {
        return stacks.size();
    }

    @Override
    public T getResource(int index) {
        return getResourceFrom(stacks.get(Objects.checkIndex(index, size())));
    }

    @Override
    public long getAmountAsLong(int index) {
        return getAmountFrom(stacks.get(Objects.checkIndex(index, size())));
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        Objects.checkIndex(index, size());
        return resource.isEmpty() || isValid(index, resource) ? getCapacity(index, resource) : 0;
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        S current = stacks.get(Objects.checkIndex(index, size()));
        int have = getAmountFrom(current);
        if ((have != 0 && !matches(current, resource)) || !isValid(index, resource)) return 0;
        int moved = Math.min(amount, getCapacity(index, resource) - have);
        if (moved <= 0) return 0;
        journals.get(index).updateSnapshots(transaction);
        stacks.set(index, getStackFrom(resource, have + moved));
        return moved;
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        S current = stacks.get(Objects.checkIndex(index, size()));
        if (!matches(current, resource)) return 0;
        int have = getAmountFrom(current);
        int moved = Math.min(amount, have);
        if (moved <= 0) return 0;
        journals.get(index).updateSnapshots(transaction);
        stacks.set(index, getStackFrom(resource, have - moved));
        return moved;
    }

    private final class IndexJournal extends SnapshotJournal<S> {
        private final int index;

        IndexJournal(int index) {
            this.index = index;
        }

        @Override
        protected S createSnapshot() {
            return copyOf(stacks.get(index));
        }

        @Override
        protected void revertToSnapshot(S snapshot) {
            stacks.set(index, snapshot);
        }

        @Override
        protected void onRootCommit(S originalState) {
            onContentsChanged(index, originalState);
        }
    }
}
