package zenocompat.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import zenocompat.ZItem;
import zenocompat.ZenoCompat;
import zenocompat.item.component.UseEffects;

/**
 * 26.1's use effects while the local player uses an item: the movement speed multiplier and whether the player may
 * sprint. 1.21.1's {@code LocalPlayer.aiStep} fires {@link MovementInputUpdateEvent} right after the input is
 * ticked and then, if the player uses an item, multiplies both impulses by 0.2 and forbids starting a sprint. The
 * input is scaled here by {@code multiplier / 0.2} so that vanilla's 0.2 leaves {@code multiplier}; a sprint that
 * 1.21.1 would not start is started here (same conditions as {@code canStartSprinting}) when the item allows it.
 */
@EventBusSubscriber(modid = ZenoCompat.MODID, value = Dist.CLIENT)
public final class UseEffectsMovement {
    private static final float VANILLA_USE_MULTIPLIER = 0.2F;

    private UseEffectsMovement() {}

    /** The use effects of the stack's item, or null when it has none (vanilla behavior). */
    static UseEffects effectsOf(ItemStack stack) {
        return stack.getItem() instanceof ZItem item ? item.useEffects() : null;
    }

    /** The factor to apply to the input before vanilla's 0.2, or 1 for no change. */
    public static float inputScale(UseEffects effects) {
        return effects.speedMultiplier() / VANILLA_USE_MULTIPLIER;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || !player.isUsingItem() || player.isPassenger()) return;
        UseEffects effects = effectsOf(player.getUseItem());
        if (effects == null) return;
        var input = event.getInput();
        float scale = inputScale(effects);
        // Sprint start as vanilla's canStartSprinting, minus its "not using an item" clause.
        if (effects.canSprint() && !player.isSprinting() && Minecraft.getInstance().options.keySprint.isDown()
                && input.forwardImpulse >= 0.8F
                && (player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly)
                && !player.hasEffect(MobEffects.BLINDNESS) && !player.isFallFlying()) {
            player.setSprinting(true);
        }
        input.leftImpulse *= scale;
        input.forwardImpulse *= scale;
    }
}
