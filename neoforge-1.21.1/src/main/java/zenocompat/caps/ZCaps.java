package zenocompat.caps;

import java.util.function.BiFunction;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import zenocompat.transfer.access.ItemAccess;
import zenocompat.transfer.access.StackItemAccess;
import zenocompat.caps.EnergyStorageAdapter;
import zenocompat.caps.FluidHandlerAdapter;
import zenocompat.caps.ForeignEnergy;
import zenocompat.caps.ForeignFluids;
import zenocompat.caps.ForeignItems;
import zenocompat.caps.ItemHandlerAdapter;
import zenocompat.transfer.ResourceHandler;
import zenocompat.transfer.energy.EnergyHandler;
import zenocompat.transfer.fluid.FluidResource;
import zenocompat.transfer.item.ItemResource;

/**
 * Item, fluid and energy block capabilities with the transactional handler types (1.21.1 implementation).
 * <p>
 * On 26.1 these constants are NeoForge's own {@code Capabilities.Item/Fluid/Energy.BLOCK}. On 1.21.1 NeoForge only
 * has {@link IItemHandler}, {@link IFluidHandler} and {@link IEnergyStorage}, so they are the mods' own
 * capabilities: our block entities provide them directly and expose an adapter on NeoForge's capability for other
 * mods, and every other block gets a provider that wraps its NeoForge handler (changes applied on root commit).
 * <p>
 * The item capabilities take an {@link ItemAccess} as context, like on 26.1. Our items also get NeoForge's item
 * capability (an adapter over a stack access that changes the stack in place); other mods' items are wrapped: the
 * change runs on a copy of one item and the changed item is exchanged through the access.
 */
public final class ZCaps {
    private ZCaps() {}

    public static final class Item {
        public static final BlockCapability<ResourceHandler<ItemResource>, @Nullable Direction> BLOCK =
                BlockCapability.createSided(zenocompat.ZenoCompat.id("item_handler"), ResourceHandler.asClass());
        public static final ItemCapability<ResourceHandler<ItemResource>, ItemAccess> ITEM =
                ItemCapability.create(zenocompat.ZenoCompat.id("item_handler"), ResourceHandler.asClass(), ItemAccess.class);
    }

    public static final class Fluid {
        public static final BlockCapability<ResourceHandler<FluidResource>, @Nullable Direction> BLOCK =
                BlockCapability.createSided(zenocompat.ZenoCompat.id("fluid_handler"), ResourceHandler.asClass());
        public static final ItemCapability<ResourceHandler<FluidResource>, ItemAccess> ITEM =
                ItemCapability.create(zenocompat.ZenoCompat.id("fluid_handler"), ResourceHandler.asClass(), ItemAccess.class);
    }

    public static final class Energy {
        public static final BlockCapability<EnergyHandler, @Nullable Direction> BLOCK =
                BlockCapability.createSided(zenocompat.ZenoCompat.id("energy_handler"), EnergyHandler.class);
        public static final ItemCapability<EnergyHandler, ItemAccess> ITEM =
                ItemCapability.create(zenocompat.ZenoCompat.id("energy_handler"), EnergyHandler.class, ItemAccess.class);
    }

    /** Wraps other mods' handlers for every block; runs after our own registrations so ours win. */
    public static void init(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, ZCaps::registerForeign);
    }

    /**
     * Registers one of our block entities' handlers: directly on {@code capability}, and as NeoForge's matching
     * capability for other mods.
     */
    @SuppressWarnings("unchecked")
    public static <T, B extends BlockEntity> void registerBlockEntity(RegisterCapabilitiesEvent event, BlockCapability<T, @Nullable Direction> capability,
                                                                       BlockEntityType<B> type, BiFunction<B, @Nullable Direction, @Nullable T> provider) {
        event.registerBlockEntity(capability, type, provider::apply);
        if (capability == Item.BLOCK) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> {
                var handler = (ResourceHandler<ItemResource>) provider.apply(be, side);
                return handler == null ? null : new ItemHandlerAdapter(handler);
            });
        } else if (capability == Fluid.BLOCK) {
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (be, side) -> {
                var handler = (ResourceHandler<FluidResource>) provider.apply(be, side);
                return handler == null ? null : new FluidHandlerAdapter(handler);
            });
        } else if (capability == Energy.BLOCK) {
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, (be, side) -> {
                var handler = (EnergyHandler) provider.apply(be, side);
                return handler == null ? null : new EnergyStorageAdapter(handler);
            });
        }
    }

    /**
     * Registers an item capability ({@code event.registerItem} on 26.1). For our item capabilities the items also get
     * NeoForge's matching capability for other mods, backed by an access over the queried stack.
     */
    @SuppressWarnings("unchecked")
    public static <T, C> void registerItem(RegisterCapabilitiesEvent event, ItemCapability<T, C> capability,
                                           ICapabilityProvider<ItemStack, C, T> provider, ItemLike... items) {
        event.registerItem(capability, provider, items);
        if (capability == Item.ITEM) {
            event.registerItem(Capabilities.ItemHandler.ITEM, (stack, context) -> {
                var handler = (ResourceHandler<ItemResource>) provider.getCapability(stack, (C) new StackItemAccess(stack, false));
                return handler == null ? null : new ItemHandlerAdapter(handler);
            }, items);
        } else if (capability == Fluid.ITEM) {
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> {
                StackItemAccess access = new StackItemAccess(stack, true);
                var handler = (ResourceHandler<FluidResource>) provider.getCapability(stack, (C) access);
                return handler == null ? null : new FluidHandlerItemAdapter(access, handler);
            }, items);
        } else if (capability == Energy.ITEM) {
            event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> {
                var handler = (EnergyHandler) provider.getCapability(stack, (C) new StackItemAccess(stack, false));
                return handler == null ? null : new EnergyStorageAdapter(handler);
            }, items);
        }
    }

    private static void registerForeign(RegisterCapabilitiesEvent event) {
        net.minecraft.world.item.Item[] items = BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR).toArray(net.minecraft.world.item.Item[]::new);
        event.registerItem(Item.ITEM, (stack, access) -> stack.getCapability(Capabilities.ItemHandler.ITEM) == null ? null : new ForeignItemItems(access), items);
        event.registerItem(Fluid.ITEM, (stack, access) -> stack.getCapability(Capabilities.FluidHandler.ITEM) == null ? null : new ForeignItemFluids(access), items);
        event.registerItem(Energy.ITEM, (stack, access) -> stack.getCapability(Capabilities.EnergyStorage.ITEM) == null ? null : new ForeignItemEnergy(access), items);
        Block[] blocks = BuiltInRegistries.BLOCK.stream().toArray(Block[]::new);
        event.registerBlock(Item.BLOCK, (level, pos, state, be, side) -> {
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, be, side);
            if (handler == null) return null;
            return handler instanceof ItemHandlerAdapter adapter ? adapter.handler() : new ForeignItems(handler);
        }, blocks);
        event.registerBlock(Fluid.BLOCK, (level, pos, state, be, side) -> {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, state, be, side);
            if (handler == null) return null;
            return handler instanceof FluidHandlerAdapter adapter ? adapter.handler() : new ForeignFluids(handler);
        }, blocks);
        event.registerBlock(Energy.BLOCK, (level, pos, state, be, side) -> {
            IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, state, be, side);
            if (storage == null) return null;
            return storage instanceof EnergyStorageAdapter adapter ? adapter.handler() : new ForeignEnergy(storage);
        }, blocks);
    }
}
