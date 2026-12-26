package zenocompat.entity;

import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 26.1's {@code DeferredRegister.Entities} on 1.21.1. */
public final class EntityRegister {
    private final DeferredRegister<EntityType<?>> register;

    private EntityRegister(String modid) {
        this.register = DeferredRegister.create(Registries.ENTITY_TYPE, modid);
    }

    public static EntityRegister create(String modid) {
        return new EntityRegister(modid);
    }

    public <E extends Entity> DeferredHolder<EntityType<?>, EntityType<E>> registerEntityType(String name, EntityType.EntityFactory<E> factory,
                                                                                            MobCategory category, UnaryOperator<EntityType.Builder<E>> builder) {
        return register.register(name, () -> builder.apply(EntityType.Builder.of(factory, category)).build(name));
    }

    public void register(IEventBus modBus) {
        register.register(modBus);
    }
}
