package zenocompat.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import zenocompat.item.component.UseEffects;

class UseEffectsMovementTest {
    @Test
    void inputIsScaledSoThatVanillasPointTwoLeavesTheMultiplier() {
        assertEquals(1.0F, UseEffectsMovement.inputScale(UseEffects.DEFAULT), 1.0e-6F);
        float multiplier = 0.8F;
        float scale = UseEffectsMovement.inputScale(new UseEffects(true, true, multiplier));
        assertEquals(multiplier, 1.0F * scale * 0.2F, 1.0e-6F);
    }
}
