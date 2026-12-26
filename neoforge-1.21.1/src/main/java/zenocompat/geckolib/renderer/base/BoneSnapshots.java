package zenocompat.geckolib.renderer.base;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

/**
 * GeckoLib 5's bones of one render pass, over a GeckoLib 4 model: the library's renderers make one after the animations
 * ran, hand it to {@code adjustModelBonesForRender}, and {@link #restore} the bones once the pass is drawn.
 */
public final class BoneSnapshots {
    private final GeoModel<?> model;
    private final Map<GeoBone, BoneSnapshot> touched = new LinkedHashMap<>();

    public BoneSnapshots(GeoModel<?> model) {
        this.model = model;
    }

    public Optional<BoneSnapshot> get(String name) {
        return model.getBone(name).map(bone -> touched.computeIfAbsent(bone, BoneSnapshot::new));
    }

    public void ifPresent(String name, Consumer<BoneSnapshot> action) {
        get(name).ifPresent(action);
    }

    public void restore() {
        touched.values().forEach(BoneSnapshot::restore);
        touched.clear();
    }
}
