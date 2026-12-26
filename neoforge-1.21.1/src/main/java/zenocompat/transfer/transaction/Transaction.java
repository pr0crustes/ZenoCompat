/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.transaction.Transaction
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18 to 2026-12-20.
 */
package zenocompat.transfer.transaction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Platform transaction for Minecraft versions whose loader has no transfer API (1.21.1). Same contract as the 26.1
 * NeoForge transaction: one stack per thread, closing without {@link #commit()} aborts, journals record their state
 * the first time they change inside a transaction, and root-commit callbacks run once the outermost transaction
 * commits.
 */
public final class Transaction implements AutoCloseable, TransactionContext {
    private static final ThreadLocal<ThreadState> STATE = ThreadLocal.withInitial(ThreadState::new);

    private final ThreadState state;
    private final int depth;
    private boolean open = true;
    final List<SnapshotJournal<?>> journals = new ArrayList<>();

    private Transaction(ThreadState state, int depth) {
        this.state = state;
        this.depth = depth;
    }

    /** Opens the outermost transaction; fails if one is already open on this thread. */
    public static Transaction openRoot() {
        ThreadState state = STATE.get();
        if (!state.stack.isEmpty()) throw new IllegalStateException("A root transaction is already open on " + Thread.currentThread().getName());
        return state.push();
    }

    /** Opens a transaction nested in {@code parent}, or a root one when it is null. */
    public static Transaction open(@Nullable TransactionContext parent) {
        if (parent == null) return openRoot();
        Transaction outer = (Transaction) parent;
        outer.checkCurrent();
        return outer.state.push();
    }

    /**
     * Opens a transaction nested in the innermost open one on this thread, or a root one. For adapters called by code
     * that does not know about transactions (other mods' handler calls), which may run inside one of ours.
     */
    public static Transaction openNestedOrRoot() {
        ThreadState state = STATE.get();
        return state.stack.isEmpty() ? openRoot() : open(state.stack.peekLast());
    }

    public void commit() {
        close(false);
    }

    @Override
    public void close() {
        if (open) close(true);
    }

    @Override
    public int depth() {
        return depth;
    }

    void checkOpen() {
        if (!open) throw new IllegalStateException("Transaction is closed");
    }

    private void checkCurrent() {
        checkOpen();
        if (state.stack.peekLast() != this) throw new IllegalStateException("Transaction at depth " + depth + " is not the innermost open one");
    }

    Transaction outer() {
        for (Transaction t : state.stack) if (t.depth == depth - 1) return t;
        throw new IllegalStateException("No outer transaction for depth " + depth);
    }

    void queueRootCommit(SnapshotJournal<?> journal) {
        state.rootCommits.add(journal);
    }

    private void close(boolean abort) {
        checkCurrent();
        open = false;
        RuntimeException failure = null;
        for (SnapshotJournal<?> journal : journals) {
            try {
                journal.close(this, abort);
            } catch (RuntimeException e) {
                if (failure == null) failure = e; else failure.addSuppressed(e);
            }
        }
        journals.clear();
        state.stack.removeLast();
        // onRootCommit callbacks may open and close root transactions, which queue more callbacks: those are processed by
        // the loop already running higher up the stack (26.1's processingRootCommitQueue), so none runs nested.
        if (state.stack.isEmpty() && !state.processingRootCommits) {
            state.processingRootCommits = true;
            try {
                while (!state.rootCommits.isEmpty()) {
                    try {
                        state.rootCommits.removeFirst().rootCommitted();
                    } catch (RuntimeException e) {
                        if (failure == null) failure = e; else failure.addSuppressed(e);
                    }
                }
            } finally {
                state.processingRootCommits = false;
            }
        }
        if (failure != null) throw failure;
    }

    private static final class ThreadState {
        final ArrayDeque<Transaction> stack = new ArrayDeque<>();
        final ArrayDeque<SnapshotJournal<?>> rootCommits = new ArrayDeque<>();
        boolean processingRootCommits;

        Transaction push() {
            Transaction transaction = new Transaction(this, stack.size());
            stack.addLast(transaction);
            return transaction;
        }
    }
}
