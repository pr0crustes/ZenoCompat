package zenocompat;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Base of block items: 26.1-shaped tooltip and use hooks over 1.21.1's, and 26.1's {@code useItemDescriptionPrefix}
 * (the item's own name instead of the block's).
 */
public class ZBlockItem extends BlockItem {
    private final boolean itemDescription;

    public ZBlockItem(net.minecraft.world.level.block.Block block, Properties properties) {
        super(block, properties);
        this.itemDescription = zenocompat.item.ItemProps.of(properties).itemDescriptionPrefix();
    }

    @Override
    public String getDescriptionId() {
        return itemDescription ? getOrCreateDescriptionId() : super.getDescriptionId();
    }

    @Override
    public final void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        appendHoverText(stack, context, TooltipDisplay.DEFAULT, lines::add, flag);
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltipList(tooltip), flag);
    }

    private static List<Component> tooltipList(Consumer<Component> tooltip) {
        return new java.util.AbstractList<>() {
            @Override public Component get(int index) { throw new IndexOutOfBoundsException(); }
            @Override public int size() { return 0; }
            @Override public boolean add(Component line) { tooltip.accept(line); return true; }
        };
    }

    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemResults.holder(useItem(level, player, hand), player.getItemInHand(hand));
    }

    /** 26.1's {@code Item.use}. */
    public InteractionResult useItem(Level level, Player player, InteractionHand hand) {
        return super.use(level, player, hand).getResult();
    }
}
