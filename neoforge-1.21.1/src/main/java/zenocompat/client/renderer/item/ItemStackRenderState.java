package zenocompat.client.renderer.item;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import zenocompat.client.renderer.BufferSubmitNodeCollector;
import zenocompat.client.renderer.SubmitNodeCollector;

/**
 * 26.1's resolved item to draw. 26.1 resolves the item model into layers of quads when the state is extracted; 1.21.1
 * resolves the baked model when it draws, so this state keeps the stack, display context and owner, and
 * {@link #submit} hands them to 1.21.1's item renderer.
 */
public class ItemStackRenderState {
    ItemStack stack = ItemStack.EMPTY;
    ItemDisplayContext displayContext = ItemDisplayContext.NONE;
    @Nullable Level level;
    @Nullable LivingEntity owner;
    int seed;
    @Nullable ResourceLocation standaloneModel;

    /**
     * Draws the stack with a model registered through {@code ModelEvent.RegisterAdditional} as
     * {@code ModelResourceLocation.standalone(id)}, as 26.1 draws a stack with an {@code item_model} component (1.21.1
     * has no such component). Call it after the resolver filled the state.
     */
    public void useStandaloneModel(ResourceLocation id) {
        this.standaloneModel = id;
    }

    public void clear() {
        standaloneModel = null;
        stack = ItemStack.EMPTY;
        displayContext = ItemDisplayContext.NONE;
        level = null;
        owner = null;
        seed = 0;
    }

    public boolean isEmpty() {
        return stack.isEmpty();
    }

    /** {@code outlineColor} is ignored (1.21.1 draws entity outlines through its own outline buffer source). */
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, int outlineColor) {
        if (stack.isEmpty()) return;
        if (standaloneModel != null) {
            Minecraft minecraft = Minecraft.getInstance();
            BakedModel model = minecraft.getModelManager().getModel(ModelResourceLocation.standalone(standaloneModel));
            minecraft.getItemRenderer().render(stack, displayContext, false, poseStack,
                    BufferSubmitNodeCollector.bufferSource(submitNodeCollector), lightCoords, overlayCoords, model);
            return;
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(owner, stack, displayContext, false, poseStack,
                BufferSubmitNodeCollector.bufferSource(submitNodeCollector), level, lightCoords, overlayCoords, seed);
    }
}
