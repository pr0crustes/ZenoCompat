package zenocompat.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import zenocompat.caps.ItemHandlerAdapter;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.item.ItemStacksResourceHandler;
import zenocompat.transfer.transaction.Transaction;

/** Stack handlers in transactions, and the NeoForge item handler adapter other mods see. */
class ItemHandlerTest {
    @Test
    void insertAndExtractFollowTheTransaction() {
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(2);
        ItemResource iron = ItemResource.of(Items.IRON_INGOT);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(80, handler.insert(iron, 80, tx));
            assertEquals(64, handler.getAmountAsInt(0));
            assertEquals(16, handler.getAmountAsInt(1));
        }
        assertEquals(0, handler.getAmountAsInt(0));
        try (Transaction tx = Transaction.openRoot()) {
            handler.insert(iron, 10, tx);
            tx.commit();
        }
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(4, handler.extract(iron, 4, tx));
            assertEquals(0, handler.extract(ItemResource.of(Items.GOLD_INGOT), 4, tx));
            tx.commit();
        }
        assertEquals(6, handler.getAmountAsInt(0));
    }

    @Test
    void adapterSimulatesWithoutChangesAndExecutes() {
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(1);
        ItemHandlerAdapter adapter = new ItemHandlerAdapter(handler);
        ItemStack left = adapter.insertItem(0, new ItemStack(Items.DIAMOND, 70), true);
        assertEquals(6, left.getCount());
        assertTrue(adapter.getStackInSlot(0).isEmpty());
        adapter.insertItem(0, new ItemStack(Items.DIAMOND, 5), false);
        assertEquals(5, handler.getAmountAsInt(0));
        assertEquals(2, adapter.extractItem(0, 2, false).getCount());
        assertEquals(3, handler.getAmountAsInt(0));
    }
}
