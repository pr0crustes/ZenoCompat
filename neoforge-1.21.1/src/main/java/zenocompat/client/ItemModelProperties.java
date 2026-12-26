package zenocompat.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import zenocompat.ZenoCompat;

/**
 * Item properties that 26.1's item model definitions express with conditions and 1.21.1 only has as model overrides.
 * The port tool turns a {@code minecraft:condition} on {@code minecraft:using_item} into an override on
 * {@value #USING_ITEM}: 1 while the entity is using that very stack (a raised shield, a drawn bow). A
 * {@code minecraft:condition} on {@code minecraft:has_component} becomes an override on
 * {@code zenocompat:has_component/<namespace>/<path>} (one property per registered data component type): 1 while the
 * stack has that component.
 */
public final class ItemModelProperties {
    public static final String USING_ITEM = "zenocompat:using_item";

    private ItemModelProperties() {}

    @EventBusSubscriber(modid = ZenoCompat.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registrar {
        private Registrar() {}

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ItemProperties.registerGeneric(ZenoCompat.id("using_item"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F));
            BuiltInRegistries.DATA_COMPONENT_TYPE.entrySet().forEach(entry -> {
                ResourceLocation id = entry.getKey().location();
                ItemProperties.registerGeneric(ZenoCompat.id("has_component/" + id.getNamespace() + "/" + id.getPath()),
                        (stack, level, entity, seed) -> stack.has(entry.getValue()) ? 1.0F : 0.0F);
            });
        }
    }
}
