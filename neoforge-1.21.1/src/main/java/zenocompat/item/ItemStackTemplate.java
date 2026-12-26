package zenocompat.item;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 26.1's {@code ItemStackTemplate} on 1.21.1, where an item stack can be decoded while datapacks load: a stack kept
 * as a template and copied on {@link #create}.
 */
public record ItemStackTemplate(ItemStack stack) {
    /** A bare item id ({@code "minecraft:sand"}, 26.1 shorthand) or a stack object ({@code {"id": ..., "count": 2}}). */
    public static final Codec<ItemStackTemplate> CODEC = Codec.either(BuiltInRegistries.ITEM.byNameCodec(), ItemStack.CODEC).xmap(
            e -> new ItemStackTemplate(e.<ItemStack>map(item -> new ItemStack(item), s -> s)), t -> Either.right(t.stack()));

    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ItemStackTemplate> STREAM_CODEC =
            ItemStack.STREAM_CODEC.map(ItemStackTemplate::new, ItemStackTemplate::stack);

    public ItemStackTemplate(Item item) {
        this(item, 1);
    }

    public ItemStackTemplate(Item item, int count) {
        this(new ItemStack(item, count));
    }

    public ItemStackTemplate(Item item, DataComponentPatch patch) {
        this(item, 1, patch);
    }

    public ItemStackTemplate(Item item, int count, DataComponentPatch patch) {
        this(new ItemStack(BuiltInRegistries.ITEM.wrapAsHolder(item), count, patch));
    }

    public ItemStackTemplate(Holder<Item> item) {
        this(item.value());
    }

    public ItemStackTemplate(Holder<Item> item, int count) {
        this(item.value(), count);
    }

    public ItemStackTemplate(Holder<Item> item, int count, DataComponentPatch components) {
        this(item.value(), count, components);
    }

    public Holder<Item> item() {
        return stack.getItemHolder();
    }

    public int count() {
        return stack.getCount();
    }

    public DataComponentPatch components() {
        return stack.getComponentsPatch();
    }

    public static ItemStackTemplate fromNonEmptyStack(ItemStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("empty stack");
        return new ItemStackTemplate(stack.copy());
    }

    public ItemStack create() {
        return stack.copy();
    }
}
