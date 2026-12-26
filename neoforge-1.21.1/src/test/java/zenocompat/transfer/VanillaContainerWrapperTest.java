package zenocompat.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import zenocompat.transfer.item.ItemResource;
import zenocompat.transfer.item.VanillaContainerWrapper;
import zenocompat.transfer.transaction.Transaction;

class VanillaContainerWrapperTest {
    @Test
    void capacityUsesTheContainersLimitForTheStack() {
        SimpleContainer container = new SimpleContainer(1) {
            @Override
            public int getMaxStackSize(ItemStack stack) {
                return stack.is(Items.IRON_INGOT) ? 5 : super.getMaxStackSize(stack);
            }
        };
        var handler = VanillaContainerWrapper.of(container);
        assertEquals(5, handler.getCapacityAsLong(0, ItemResource.of(Items.IRON_INGOT)));
        assertEquals(64, handler.getCapacityAsLong(0, ItemResource.of(Items.GOLD_INGOT)));
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(5, handler.insert(0, ItemResource.of(Items.IRON_INGOT), 20, tx));
            tx.commit();
        }
        assertEquals(5, container.getItem(0).getCount());
    }

    @Test
    void wrappersAreSharedPerContainerByIdentity() {
        SimpleContainer container = new SimpleContainer(1);
        assertSame(VanillaContainerWrapper.of(container), VanillaContainerWrapper.of(container));
    }
}
