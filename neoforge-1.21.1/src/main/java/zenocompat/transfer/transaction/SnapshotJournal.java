/*
 * Copyright (c) NeoForged and contributors
 * Copyright (c) 2026 ZenoCompat contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 *
 * Based on NeoForge 26.1.2: net.neoforged.neoforge.transfer.transaction.SnapshotJournal
 * Changed for Minecraft 1.21.1 by the ZenoCompat contributors, 2026-12-18 to 2026-12-20.
 */
package zenocompat.transfer.transaction;

import java.util.HashMap;
import java.util.Map;

/**
 * State that takes part in transactions. Call {@link #updateSnapshots} before changing the state: the journal keeps
 * one snapshot per transaction level, restores it when that level aborts and hands it to the outer level when it
 * commits. {@link #onRootCommit} runs once the outermost transaction commits, with the state from before it.
 */
public abstract class SnapshotJournal<T> {
    private final Map<Integer, T> snapshots = new HashMap<>();
    /** Live snapshots: counted before {@link #createSnapshot} and until the revert or release is done. */
    private int snapshotCount;
    private boolean hasOriginal;
    private T original;

    protected abstract T createSnapshot();

    protected abstract void revertToSnapshot(T snapshot);

    protected void releaseSnapshot(T snapshot) {}

    protected void onRootCommit(T originalState) {}

    public final boolean isInTransaction() {
        return snapshotCount > 0;
    }

    public void updateSnapshots(TransactionContext context) {
        Transaction transaction = (Transaction) context;
        transaction.checkOpen();
        if (!snapshots.containsKey(transaction.depth())) {
            // isInTransaction is true while the snapshot is created (26.1 documents it so)
            snapshotCount++;
            T snapshot;
            try {
                snapshot = createSnapshot();
            } catch (RuntimeException e) {
                snapshotCount--;
                throw e;
            }
            snapshots.put(transaction.depth(), snapshot);
            transaction.journals.add(this);
        }
    }

    final void close(Transaction transaction, boolean abort) {
        int depth = transaction.depth();
        T snapshot = snapshots.remove(depth);
        if (abort) {
            try {
                revertToSnapshot(snapshot);
                releaseSnapshot(snapshot);
            } finally {
                snapshotCount--;
            }
        } else if (depth == 0) {
            if (hasOriginal) {
                releaseSnapshot(snapshot);
            } else {
                hasOriginal = true;
                original = snapshot;
                transaction.queueRootCommit(this);
            }
            snapshotCount = 0;
        } else if (!snapshots.containsKey(depth - 1)) {
            // The outer level had not changed this state yet: our snapshot is its state from before.
            snapshots.put(depth - 1, snapshot);
            transaction.outer().journals.add(this);
        } else {
            releaseSnapshot(snapshot);
            snapshotCount--;
        }
    }

    final void rootCommitted() {
        T state = original;
        original = null;
        hasOriginal = false;
        onRootCommit(state);
        releaseSnapshot(state);
    }
}
