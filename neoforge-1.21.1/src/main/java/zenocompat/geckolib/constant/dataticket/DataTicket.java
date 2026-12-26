package zenocompat.geckolib.constant.dataticket;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * GeckoLib 5's typed key for data carried on a render state ({@code GeoRenderState#addGeckolibData}). One ticket per id
 * and type: {@link #create} returns the same instance for the same pair.
 *
 * <p>This class does not reference GeckoLib: render states hold these tickets whether GeckoLib is installed or not.
 * It is not GeckoLib 4's {@code software.bernie.geckolib.constant.dataticket.DataTicket}, which keys GeckoLib 4's
 * animation state data; the two are not interchangeable. GeckoLib 5's {@code TypeToken} overload is not offered.
 *
 * @param <D> the data type
 */
public final class DataTicket<D> {
    private static final Map<String, DataTicket<?>> CACHE = new HashMap<>();

    private final String id;
    private final Class<?> dataType;

    private DataTicket(String id, Class<?> dataType) {
        this.id = id;
        this.dataType = dataType;
    }

    /** The ticket for the given id and data type; keep it in a static field and reuse it. */
    @SuppressWarnings("unchecked")
    public static <D> DataTicket<D> create(String id, Class<? extends D> objectType) {
        synchronized (CACHE) {
            return (DataTicket<D>) CACHE.computeIfAbsent(objectType.getName() + '\0' + id, key -> new DataTicket<>(id, objectType));
        }
    }

    public String id() {
        return id;
    }

    /** The data's class (GeckoLib 5 answers a {@code java.lang.reflect.Type}; a class is one). */
    public Class<?> dataType() {
        return dataType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, dataType);
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof DataTicket<?> other && dataType == other.dataType && id.equals(other.id);
    }

    @Override
    public String toString() {
        return "DataTicket{" + id + ": " + dataType.getTypeName() + "}";
    }
}
