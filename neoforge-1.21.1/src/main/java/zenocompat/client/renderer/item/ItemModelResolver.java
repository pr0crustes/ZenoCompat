package zenocompat.client.renderer.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 26.1's item model resolver. It only records what to draw in the {@link ItemStackRenderState}: 1.21.1 picks the baked
 * model when the item is drawn. 26.1's renderer contexts hand one out ({@code context.getItemModelResolver()}); the port
 * rules turn that into {@link #of}.
 */
public class ItemModelResolver {
    private static final ItemModelResolver INSTANCE = new ItemModelResolver();

    /** The resolver; {@code source} (a renderer context or the client) is not needed on 1.21.1. */
    public static ItemModelResolver of(Object source) {
        return INSTANCE;
    }

    public void updateForLiving(ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext, LivingEntity entity) {
        update(output, item, displayContext, entity);
        output.owner = entity;
    }

    public void updateForNonLiving(ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext, Entity entity) {
        update(output, item, displayContext, entity);
    }

    private static void update(ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext, Entity entity) {
        output.clear();
        if (item.isEmpty()) return;
        output.stack = item;
        output.displayContext = displayContext;
        output.level = entity.level();
        output.seed = entity.getId() + displayContext.ordinal();
    }
}
