package zenocompat.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;
import zenocompat.caps.ZCaps;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.energy.ItemAccessEnergyHandler;
import zenocompat.transfer.energy.SimpleEnergyHandler;
import zenocompat.transfer.fluid.FluidResource;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.item.ItemStacksResourceHandler;
import zenocompat.transfer.item.VanillaContainerWrapper;
import zenocompat.transfer.transaction.Transaction;

/** Item accesses, the energy handlers and the vanilla container wrapper in transactions. */
class ItemAccessTest {
    @Test
    void stackAccessChangesTheStackInPlaceOnRootCommit() {
        ItemStack stack = new ItemStack(Items.STICK, 3);
        ItemAccess access = ItemAccess.forStack(stack);
        // REPAIR_COST stands in for an energy component (any integer component works).
        ItemAccessEnergyHandler energy = new ItemAccessEnergyHandler(access, DataComponents.REPAIR_COST, 100, 40);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(39, energy.insert(90, tx)); // 40 at most, 13 per stick
            assertEquals(39, energy.getAmountAsLong());
            assertEquals(0, stack.getOrDefault(DataComponents.REPAIR_COST, 0)); // nothing written before the commit
        }
        assertEquals(0, energy.getAmountAsLong());
        try (Transaction tx = Transaction.openRoot()) {
            energy.insert(30, tx);
            tx.commit();
        }
        assertEquals(10, stack.get(DataComponents.REPAIR_COST));
        assertEquals(3, stack.getCount());
        assertEquals(300, energy.getCapacityAsLong());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(30, energy.extract(1000, tx));
            tx.commit();
        }
        assertEquals(0, stack.get(DataComponents.REPAIR_COST));
    }

    @Test
    void stackAccessRefusesAnotherItem() {
        ItemStack stack = new ItemStack(Items.BUCKET);
        ItemAccess access = ItemAccess.forStack(stack);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(0, access.exchange(ItemResource.of(Items.WATER_BUCKET), 1, tx));
            tx.commit();
        }
        assertTrue(stack.is(Items.BUCKET));
        assertEquals(1, stack.getCount());
    }

    @Test
    void handlerAccessPutsExchangedItemsElsewhere() {
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(2);
        try (Transaction tx = Transaction.openRoot()) {
            handler.insert(0, ItemResource.of(Items.BUCKET), 2, tx);
            tx.commit();
        }
        ItemAccess access = ItemAccess.forHandlerIndex(handler, 0).oneByOne();
        assertEquals(1, access.getAmount());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(1, access.exchange(ItemResource.of(Items.WATER_BUCKET), 1, tx));
            tx.commit();
        }
        assertEquals(1, handler.getAmountAsInt(0));
        assertEquals(ItemResource.of(Items.WATER_BUCKET), handler.getResource(1));
    }

    @Test
    void foreignBucketFillsThroughTheAccess() {
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(1);
        try (Transaction tx = Transaction.openRoot()) {
            handler.insert(0, ItemResource.of(Items.BUCKET), 1, tx);
            tx.commit();
        }
        ResourceHandler<FluidResource> bucket = ItemAccess.forHandlerIndex(handler, 0).getCapability(ZCaps.Fluid.ITEM);
        assertNotNull(bucket);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(0, bucket.insert(FluidResource.of(Fluids.WATER), 500, tx)); // a bucket takes whole buckets
            assertEquals(1000, bucket.insert(FluidResource.of(Fluids.WATER), 1000, tx));
            assertEquals(ItemResource.of(Items.WATER_BUCKET), handler.getResource(0));
        }
        assertEquals(ItemResource.of(Items.BUCKET), handler.getResource(0));
        assertNull(ItemAccess.forStack(new ItemStack(Items.STICK)).getCapability(ZCaps.Fluid.ITEM));
    }

    @Test
    void simpleEnergyHandlerLimitsAndNotifiesOnRootCommit() {
        int[] changes = {0};
        SimpleEnergyHandler energy = new SimpleEnergyHandler(1000, 100, 50) {
            @Override
            protected void onEnergyChanged(int previousAmount) {
                changes[0]++;
            }
        };
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(100, energy.insert(500, tx));
            try (Transaction nested = Transaction.open(tx)) {
                assertEquals(50, energy.extract(500, nested));
            }
            assertEquals(100, energy.getAmountAsLong());
            assertEquals(0, changes[0]);
            tx.commit();
        }
        assertEquals(1, changes[0]);
        energy.set(1000);
        assertEquals(2, changes[0]);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(0, energy.insert(10, tx));
        }
    }

    @Test
    void vanillaContainerRollsBackAndMarksChangedOnCommit() {
        int[] changed = {0};
        SimpleContainer container = new SimpleContainer(2) {
            @Override
            public void setChanged() {
                changed[0]++;
            }
        };
        ResourceHandler<ItemResource> wrapper = VanillaContainerWrapper.of(container);
        assertSame(wrapper, VanillaContainerWrapper.of(container));
        ItemResource iron = ItemResource.of(Items.IRON_INGOT);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(100, wrapper.insert(iron, 100, tx));
            assertEquals(64, container.getItem(0).getCount());
        }
        assertTrue(container.isEmpty());
        int before;
        try (Transaction tx = Transaction.openRoot()) {
            wrapper.insert(iron, 10, tx);
            before = changed[0]; // SimpleContainer.setItem marks it too
            tx.commit();
        }
        assertEquals(10, container.getItem(0).getCount());
        assertEquals(before + 1, changed[0]);
    }
}
