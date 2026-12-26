package zenocompat.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.Transaction;
import zenocompat.transfer.transaction.TransactionContext;

/** The 26.1 transaction contract, which ported code relies on. */
class TransactionTest {
    /** An int that takes part in transactions; root commits are recorded. */
    static final class Counter extends SnapshotJournal<Integer> {
        int value;
        final List<Integer> rootCommits = new ArrayList<>();

        void add(int amount, TransactionContext transaction) {
            updateSnapshots(transaction);
            value += amount;
        }

        @Override
        protected Integer createSnapshot() {
            return value;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            value = snapshot;
        }

        @Override
        protected void onRootCommit(Integer originalState) {
            rootCommits.add(originalState);
        }
    }

    @Test
    void closingWithoutCommitAborts() {
        Counter c = new Counter();
        try (Transaction tx = Transaction.openRoot()) {
            c.add(5, tx);
            assertEquals(5, c.value);
        }
        assertEquals(0, c.value);
        assertEquals(List.of(), c.rootCommits);
    }

    @Test
    void commitKeepsAndCallsRootCommitOnceWithTheOriginal() {
        Counter c = new Counter();
        c.value = 2;
        try (Transaction tx = Transaction.openRoot()) {
            c.add(3, tx);
            c.add(4, tx);
            tx.commit();
        }
        assertEquals(9, c.value);
        assertEquals(List.of(2), c.rootCommits);
    }

    @Test
    void nestedAbortRestoresOnlyItsOwnChanges() {
        Counter c = new Counter();
        try (Transaction root = Transaction.openRoot()) {
            c.add(1, root);
            try (Transaction inner = Transaction.open(root)) {
                c.add(10, inner);
            }
            assertEquals(1, c.value);
            try (Transaction inner = Transaction.open(root)) {
                c.add(100, inner);
                inner.commit();
            }
            assertEquals(101, c.value);
            root.commit();
        }
        assertEquals(101, c.value);
        assertEquals(List.of(0), c.rootCommits);
    }

    @Test
    void nestedCommitIsUndoneByTheOuterAbort() {
        Counter c = new Counter();
        try (Transaction root = Transaction.openRoot()) {
            try (Transaction inner = Transaction.open(root)) {
                c.add(7, inner);
                inner.commit();
            }
            assertEquals(7, c.value);
        }
        assertEquals(0, c.value);
        assertEquals(List.of(), c.rootCommits);
    }

    @Test
    void onlyOneRootPerThreadAndOnlyTheInnermostCloses() {
        try (Transaction root = Transaction.openRoot()) {
            assertThrows(IllegalStateException.class, Transaction::openRoot);
            try (Transaction inner = Transaction.open(root)) {
                assertThrows(IllegalStateException.class, root::commit);
                assertEquals(1, inner.depth());
            }
        }
    }

    @Test
    void openNestedOrRootNestsInTheInnermost() {
        Counter c = new Counter();
        try (Transaction root = Transaction.openRoot()) {
            try (Transaction adapter = Transaction.openNestedOrRoot()) {
                assertEquals(1, adapter.depth());
                c.add(3, adapter);
                adapter.commit();
            }
        }
        assertEquals(0, c.value);
        try (Transaction alone = Transaction.openNestedOrRoot()) {
            assertEquals(0, alone.depth());
        }
    }

    /** Records what isInTransaction answers inside its own callbacks. */
    static final class Probe extends SnapshotJournal<Integer> {
        final List<String> seen = new ArrayList<>();
        Runnable inRootCommit = () -> {};

        @Override
        protected Integer createSnapshot() {
            seen.add("create:" + isInTransaction());
            return 0;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            seen.add("revert:" + isInTransaction());
        }

        @Override
        protected void releaseSnapshot(Integer snapshot) {
            seen.add("release:" + isInTransaction());
        }

        @Override
        protected void onRootCommit(Integer originalState) {
            seen.add("root:" + isInTransaction());
            inRootCommit.run();
        }
    }

    @Test
    void isInTransactionIsTrueWhileSnapshotsAreCreatedAndRevertedAndFalseAtRootCommit() {
        Probe aborted = new Probe();
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(false, aborted.isInTransaction());
            aborted.updateSnapshots(tx);
            assertEquals(true, aborted.isInTransaction());
        }
        assertEquals(List.of("create:true", "revert:true", "release:true"), aborted.seen);
        assertEquals(false, aborted.isInTransaction());

        Probe committed = new Probe();
        try (Transaction tx = Transaction.openRoot()) {
            committed.updateSnapshots(tx);
            tx.commit();
        }
        assertEquals(List.of("create:true", "root:false", "release:false"), committed.seen);
    }

    @Test
    void rootCommitCallbacksDoNotRunNested() {
        Probe first = new Probe();
        Probe second = new Probe();
        List<String> order = new ArrayList<>();
        first.inRootCommit = () -> {
            order.add("first:start");
            try (Transaction tx = Transaction.openRoot()) {
                second.updateSnapshots(tx);
                tx.commit();
            }
            order.add("first:end");
        };
        second.inRootCommit = () -> order.add("second");
        try (Transaction tx = Transaction.openRoot()) {
            first.updateSnapshots(tx);
            tx.commit();
        }
        // second's callback is queued and runs after first's returns, not inside its nested root transaction
        assertEquals(List.of("first:start", "first:end", "second"), order);
    }
}
