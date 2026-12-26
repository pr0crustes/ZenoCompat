package zenocompat;

import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.IBlockCapabilityProvider;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registration with 26.1's shapes (properties as an operator on fresh properties, block entity types from a factory
 * and blocks). 1.21.1 implementation. Like 26.1, the properties are built when the entry is registered, not when it is
 * declared: they may read other registered values (a data component type).
 */
public final class ZReg {
    private ZReg() {}

    public static <B extends Block> DeferredBlock<B> block(DeferredRegister.Blocks register, String name,
                                                           Function<BlockBehaviour.Properties, ? extends B> factory,
                                                           UnaryOperator<BlockBehaviour.Properties> properties) {
        return register.register(name, id -> factory.apply(properties.apply(BlockBehaviour.Properties.of())));
    }

    /** 26.1's {@code registerBlock(name, factory, () -> properties)}. */
    public static <B extends Block> DeferredBlock<B> block(DeferredRegister.Blocks register, String name,
                                                           Function<BlockBehaviour.Properties, ? extends B> factory,
                                                           java.util.function.Supplier<BlockBehaviour.Properties> properties) {
        return register.register(name, id -> factory.apply(properties.get()));
    }

    public static <B extends Block> DeferredBlock<B> block(DeferredRegister.Blocks register, String name,
                                                           Function<BlockBehaviour.Properties, ? extends B> factory) {
        return register.registerBlock(name, factory, BlockBehaviour.Properties.of());
    }

    public static <I extends Item> DeferredItem<I> item(DeferredRegister.Items register, String name,
                                                        Function<Item.Properties, ? extends I> factory, UnaryOperator<Item.Properties> properties) {
        return register.register(name, id -> factory.apply(properties.apply(new Item.Properties())));
    }

    public static <I extends Item> DeferredItem<I> item(DeferredRegister.Items register, String name, Function<Item.Properties, ? extends I> factory) {
        return register.registerItem(name, factory, new Item.Properties());
    }

    /** 26.1's {@code DeferredRegister.Blocks.registerSimpleBlock(name, properties)}, the properties as an operator. */
    public static DeferredBlock<Block> simpleBlock(DeferredRegister.Blocks register, String name, UnaryOperator<BlockBehaviour.Properties> properties) {
        return register.register(name, id -> new Block(properties.apply(BlockBehaviour.Properties.of())));
    }

    public static DeferredBlock<Block> simpleBlock(DeferredRegister.Blocks register, String name) {
        return register.registerSimpleBlock(name, BlockBehaviour.Properties.of());
    }

    /** 26.1's {@code DeferredRegister.Items.registerSimpleItem(name, properties)}, the properties as an operator. */
    public static DeferredItem<Item> simpleItem(DeferredRegister.Items register, String name, UnaryOperator<Item.Properties> properties) {
        return register.register(name, id -> simple(properties.apply(new Item.Properties())));
    }

    public static DeferredItem<Item> simpleItem(DeferredRegister.Items register, String name) {
        return register.registerItem(name, ZReg::simple, new Item.Properties());
    }

    /** A plain item; a worn one (an equippable component in its properties) when they name a slot. */
    private static Item simple(Item.Properties properties) {
        return zenocompat.item.ItemProps.of(properties).equippable() != null
                ? new zenocompat.item.ZEquippableItem(properties) : new ZItem(properties);
    }

    /** Block items take the block's name: 26.1 asks for it in the properties, 1.21.1 does it by itself. */
    public static Item.Properties blockItem(Item.Properties properties) {
        return properties;
    }

    @SafeVarargs
    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityType.BlockEntitySupplier<? extends T> factory, Block... blocks) {
        return BlockEntityType.Builder.<T>of(factory, blocks).build(null);
    }

    /**
     * {@code event.registerBlock(capability, provider, blocks)}: the same call on both versions, caught by the rule for
     * {@code DeferredRegister.Blocks.registerBlock}; passes it on unchanged.
     */
    public static <T, C> void block(RegisterCapabilitiesEvent event, BlockCapability<T, C> capability,
                                    IBlockCapabilityProvider<T, C> provider, Block... blocks) {
        event.registerBlock(capability, provider, blocks);
    }

    /**
     * {@code event.registerItem(capability, provider, items)}, like {@link #block(RegisterCapabilitiesEvent, BlockCapability, IBlockCapabilityProvider, Block...)}:
     * goes through {@link zenocompat.caps.ZCaps#registerItem}, which also exposes our item capabilities to other mods.
     */
    public static <T, C> void item(RegisterCapabilitiesEvent event, ItemCapability<T, C> capability,
                                   ICapabilityProvider<net.minecraft.world.item.ItemStack, C, T> provider, ItemLike... items) {
        zenocompat.caps.ZCaps.registerItem(event, capability, provider, items);
    }
}
