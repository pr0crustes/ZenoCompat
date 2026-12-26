package zenocompat;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;

/** Maps 26.1's single {@code InteractionResult} onto 1.21.1's three result types. */
public final class ItemResults {
    /**
     * 26.1's {@code InteractionResult.TRY_WITH_EMPTY_HAND} (go on to the block's empty-hand use). 1.21.1 has no such
     * value; this one never comes from 26.1-shaped code otherwise.
     */
    public static final InteractionResult TRY_WITH_EMPTY_HAND = InteractionResult.SUCCESS_NO_ITEM_USED;

    private ItemResults() {}

    public static ItemInteractionResult itemOn(InteractionResult result) {
        return switch (result) {
            case SUCCESS -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemInteractionResult.CONSUME_PARTIAL;
            case FAIL -> ItemInteractionResult.FAIL;
            // PASS on 26.1 means "this block does nothing with the item": the item's own use runs.
            case PASS -> ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case SUCCESS_NO_ITEM_USED -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        };
    }

    public static InteractionResultHolder<ItemStack> holder(InteractionResult result, ItemStack stack) {
        return new InteractionResultHolder<>(result, stack);
    }
}
