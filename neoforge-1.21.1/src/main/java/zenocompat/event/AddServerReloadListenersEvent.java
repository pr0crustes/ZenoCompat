package zenocompat.event;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * 26.1's server reload listener event, where listeners have ids and dependencies (1.21.1 implementation over
 * {@link AddReloadListenerEvent}). Ported code registers with {@link #listen} instead of the event bus; all callbacks
 * run in one 1.21.1 event, then the listeners are added in an order that puts each after its dependencies.
 */
public final class AddServerReloadListenersEvent {
    private static final List<Consumer<AddServerReloadListenersEvent>> CALLBACKS = new ArrayList<>();
    private static boolean registered;

    private final AddReloadListenerEvent event;
    private final Map<ResourceLocation, PreparableReloadListener> listeners = new LinkedHashMap<>();
    private final Map<ResourceLocation, List<ResourceLocation>> dependencies = new LinkedHashMap<>();

    private AddServerReloadListenersEvent(AddReloadListenerEvent event) {
        this.event = event;
    }

    public static synchronized void listen(Consumer<AddServerReloadListenersEvent> callback) {
        CALLBACKS.add(callback);
        if (!registered) {
            registered = true;
            NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, AddReloadListenerEvent.class, AddServerReloadListenersEvent::fire);
        }
    }

    private static void fire(AddReloadListenerEvent event) {
        AddServerReloadListenersEvent wrapper = new AddServerReloadListenersEvent(event);
        for (Consumer<AddServerReloadListenersEvent> callback : List.copyOf(CALLBACKS)) callback.accept(wrapper);
        List<ResourceLocation> done = new ArrayList<>();
        for (ResourceLocation id : wrapper.listeners.keySet()) wrapper.add(id, done, new ArrayList<>());
    }

    private void add(ResourceLocation id, List<ResourceLocation> done, List<ResourceLocation> visiting) {
        if (done.contains(id) || visiting.contains(id) || !listeners.containsKey(id)) return;
        visiting.add(id);
        for (ResourceLocation dependency : dependencies.getOrDefault(id, List.of())) add(dependency, done, visiting);
        done.add(id);
        event.addListener(listeners.get(id));
    }

    public void addListener(ResourceLocation id, PreparableReloadListener listener) {
        if (listeners.putIfAbsent(id, listener) != null) throw new IllegalArgumentException("Duplicate reload listener " + id);
    }

    /** {@code first} is applied before {@code second} (1.21.1 applies listeners in the order they are added). */
    public void addDependency(ResourceLocation first, ResourceLocation second) {
        if (!listeners.containsKey(first) || !listeners.containsKey(second)) throw new IllegalArgumentException("Unknown reload listener " + first + " or " + second);
        dependencies.computeIfAbsent(second, k -> new ArrayList<>()).add(first);
    }

    /** The listeners added so far, by id (26.1's listener registry; only this mod's ids on 1.21.1). */
    public Map<ResourceLocation, PreparableReloadListener> getRegistry() {
        return java.util.Collections.unmodifiableMap(listeners);
    }
}
