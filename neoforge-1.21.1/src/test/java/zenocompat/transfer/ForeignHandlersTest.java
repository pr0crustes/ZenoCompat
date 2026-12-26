package zenocompat.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.junit.jupiter.api.Test;
import zenocompat.caps.ForeignEnergy;
import zenocompat.caps.ForeignFluids;
import zenocompat.caps.ForeignItems;
import zenocompat.transfer.fluid.FluidResource;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.transaction.Transaction;

/** Other mods' handlers wrapped for transactions: several wrappers and several moves in one root transaction. */
class ForeignHandlersTest {
    private static final ItemResource STONE = ItemResource.of(Items.STONE);
    private static final FluidResource WATER = FluidResource.of(Fluids.WATER);

    @Test
    void twoWrappersOfOneInventoryDoNotPromiseTheSameRoom() {
        // Vanilla containers are wrapped afresh on every capability query: equal wrappers, different objects.
        SimpleContainer container = new SimpleContainer(1);
        ForeignItems a = new ForeignItems(new InvWrapper(container));
        ForeignItems b = new ForeignItems(new InvWrapper(container));
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(64, a.insert(0, STONE, 64, tx));
            assertEquals(0, b.insert(0, STONE, 64, tx)); // the slot is spoken for
            assertEquals(0, a.insert(0, STONE, 64, tx));
            tx.commit();
        }
        assertEquals(64, container.getItem(0).getCount());
    }

    @Test
    void twoInsertsIntoOneSlotAddUp() {
        ItemStackHandler handler = new ItemStackHandler(1);
        ForeignItems items = new ForeignItems(handler);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(40, items.insert(0, STONE, 40, tx));
            assertEquals(24, items.insert(0, STONE, 40, tx)); // 64 in all
            assertEquals(0, items.insert(0, STONE, 40, tx));
            tx.commit();
        }
        assertEquals(64, handler.getStackInSlot(0).getCount());
    }

    @Test
    void twoExtractsFromOneSlotAddUp() {
        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, new ItemStack(Items.STONE, 50));
        ForeignItems items = new ForeignItems(handler);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(30, items.extract(0, STONE, 30, tx));
            assertEquals(20, items.extract(0, STONE, 30, tx));
            assertEquals(0, items.extract(0, STONE, 30, tx));
            tx.commit();
        }
        assertEquals(0, handler.getStackInSlot(0).getCount());
    }

    @Test
    void anotherResourceOrDirectionWaitsForTheNextTransaction() {
        ItemStackHandler handler = new ItemStackHandler(1);
        ForeignItems items = new ForeignItems(handler);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(10, items.insert(0, STONE, 10, tx));
            assertEquals(0, items.insert(0, ItemResource.of(Items.DIRT), 10, tx));
            assertEquals(0, items.extract(0, STONE, 10, tx));
            // Nothing committed: the slot stays empty.
        }
        assertEquals(0, handler.getStackInSlot(0).getCount());
    }

    @Test
    void anAbortedChangeIsForgotten() {
        ItemStackHandler handler = new ItemStackHandler(1);
        ForeignItems items = new ForeignItems(handler);
        try (Transaction outer = Transaction.openRoot()) {
            try (Transaction inner = Transaction.open(outer)) {
                assertEquals(64, items.insert(0, STONE, 64, inner)); // aborted
            }
            assertEquals(64, items.insert(0, STONE, 64, outer));
            outer.commit();
        }
        assertEquals(64, handler.getStackInSlot(0).getCount());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(0, items.insert(0, STONE, 64, tx)); // full now, and no stale plan
        }
    }

    @Test
    void twoWrappersOfOneTankShareTheRoom() {
        FluidTank tank = new FluidTank(1000);
        ForeignFluids a = new ForeignFluids(tank);
        ForeignFluids b = new ForeignFluids(tank);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(600, a.insert(WATER, 600, tx));
            assertEquals(400, b.insert(WATER, 600, tx));
            assertEquals(0, a.insert(WATER, 100, tx));
            tx.commit();
        }
        assertEquals(1000, tank.getFluidAmount());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(700, a.extract(WATER, 700, tx));
            assertEquals(300, b.extract(WATER, 700, tx));
            tx.commit();
        }
        assertEquals(0, tank.getFluidAmount());
    }

    @Test
    void severalPacketsIntoOneForeignTankAllArrive() {
        FluidTank tank = new FluidTank(1000);
        ForeignFluids fluids = new ForeignFluids(tank);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(250, fluids.insert(WATER, 250, tx));
            assertEquals(250, fluids.insert(WATER, 250, tx));
            tx.commit();
        }
        assertEquals(500, tank.getFluidAmount());
    }

    @Test
    void energyInsertsAndExtractsAddUp() {
        EnergyStorage storage = new EnergyStorage(1000, 1000, 1000, 0);
        ForeignEnergy a = new ForeignEnergy(storage);
        ForeignEnergy b = new ForeignEnergy(storage);
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(700, a.insert(700, tx));
            assertEquals(300, b.insert(700, tx));
            assertEquals(0, a.insert(1, tx));
            tx.commit();
        }
        assertEquals(1000, storage.getEnergyStored());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(600, a.extract(600, tx));
            assertEquals(400, b.extract(600, tx));
            tx.commit();
        }
        assertEquals(0, storage.getEnergyStored());
    }
}
