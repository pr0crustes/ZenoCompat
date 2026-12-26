package zenocompat.caps;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import zenocompat.transfer.transaction.SnapshotJournal;
import zenocompat.transfer.transaction.TransactionContext;

/**
 * Changes to another mod's (non-transactional) handler, planned with a simulation inside a transaction and applied
 * when the root transaction commits; dropped when it aborts.
 * <p>
 * The handler is only changed on commit, so a simulation must account for what is already planned: {@link #planned}
 * gives the amount planned at an index, and the wrapper simulates that much more (the handler as it will be when the
 * planned changes are applied; same thread, same tick). An index that has a change of another direction or resource
 * planned is not touched again in that transaction. Every wrapper of the same handler (the capability provider
 * wraps the handler on each query) shares one ledger while the transaction has changes planned, so two wrappers
 * cannot both promise the same room or the same stock.
 */
public final class DeferredOps extends SnapshotJournal<List<DeferredOps.Op>> {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The ledgers with changes planned, by the wrapped handler (its equals/hashCode: wrappers of one inventory are equal). */
    private static final ThreadLocal<Map<Object, DeferredOps>> ACTIVE = ThreadLocal.withInitial(HashMap::new);

    /**
     * A planned change; {@code apply} returns how much was really moved. {@code input} tells inserts from extracts,
     * {@code resource} what is moved (compared with equals).
     */
    public record Op(int index, int expected, java.util.function.IntSupplier apply, String what, boolean input, Object resource) {}

    private final Object handler;
    private List<Op> pending = List.of();

    /** @param handler the wrapped handler: wrappers of equal handlers share their planned changes */
    public DeferredOps(Object handler) {
        this.handler = handler;
    }

    /** The ledger to use now: the one with changes planned for an equal handler, else this one. */
    public DeferredOps active() {
        DeferredOps shared = ACTIVE.get().get(handler);
        return shared != null ? shared : this;
    }

    /**
     * The amount planned at {@code index} for this direction and resource, or -1 when a change of the other
     * direction or of another resource is planned there (the index is not touched again in this transaction).
     */
    public int planned(int index, boolean input, Object resource) {
        int sum = 0;
        for (Op op : pending) {
            if (op.index != index) continue;
            if (op.input != input || !op.resource.equals(resource)) return -1;
            sum += op.expected;
        }
        return sum;
    }

    /** Plans {@code op}; call on {@link #active()}. */
    public void plan(Op op, TransactionContext transaction) {
        updateSnapshots(transaction);
        List<Op> next = new ArrayList<>(pending);
        next.add(op);
        pending = List.copyOf(next);
        ACTIVE.get().putIfAbsent(handler, this);
    }

    private void release() {
        if (pending.isEmpty()) ACTIVE.get().values().remove(this);
    }

    @Override
    protected List<Op> createSnapshot() {
        return pending;
    }

    @Override
    protected void revertToSnapshot(List<Op> snapshot) {
        pending = snapshot;
        release();
    }

    @Override
    protected void onRootCommit(List<Op> originalState) {
        List<Op> ops = pending;
        pending = List.of();
        release();
        for (Op op : ops) {
            int moved = op.apply.getAsInt();
            if (moved != op.expected) {
                LOGGER.warn("Foreign handler moved {} instead of the simulated {} ({}, index {})", moved, op.expected, op.what, op.index);
            }
        }
    }
}
