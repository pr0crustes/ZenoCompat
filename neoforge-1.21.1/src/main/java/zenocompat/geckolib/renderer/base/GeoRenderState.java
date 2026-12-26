package zenocompat.geckolib.renderer.base;

import java.util.Map;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import zenocompat.geckolib.constant.dataticket.DataTicket;

/**
 * GeckoLib 5's data carrier on render states. On 26.1 GeckoLib injects it into every render state; here
 * {@link zenocompat.client.renderer.entity.state.EntityRenderState} implements it, so the states of
 * {@link zenocompat.geckolib.renderer.GeoEntityRenderer} carry ticket data.
 *
 * <p>This interface does not reference GeckoLib. Differences from GeckoLib 5: no overriding tickets (data read from
 * the state's own fields), and no {@code getPackedLight}, {@code getPartialTick} or {@code getAnimatableAge}: GeckoLib
 * 4 does not put its built-in tickets on the state. Use the state's fields ({@code lightCoords}, {@code partialTick},
 * {@code ageInTicks}).
 */
public interface GeoRenderState {
    default <D> void addGeckolibData(DataTicket<D> dataTicket, D data) {
        getDataMap().put(dataTicket, data);
    }

    default boolean hasGeckolibData(DataTicket<?> dataTicket) {
        return getDataMap().containsKey(dataTicket);
    }

    @SuppressWarnings("unchecked")
    default <D> @Nullable D getGeckolibData(DataTicket<D> dataTicket) {
        return (D) getDataMap().get(dataTicket);
    }

    default <D> @Nullable D getOrDefaultGeckolibData(DataTicket<D> dataTicket, @Nullable D defaultValue) {
        D data = getGeckolibData(dataTicket);
        return data != null ? data : defaultValue;
    }

    default <D> @Nullable D getOrDefaultGeckolibData(DataTicket<D> dataTicket, Supplier<@Nullable D> defaultValue) {
        D data = getGeckolibData(dataTicket);
        return data != null ? data : defaultValue.get();
    }

    /** The ticket data of this state (internal in GeckoLib 5). */
    Map<DataTicket<?>, Object> getDataMap();
}
