package zenocompat.client.renderer.entity.state;

import zenocompat.client.renderer.item.ItemStackRenderState;

/** 26.1's render state of thrown items. */
public class ThrownItemRenderState extends EntityRenderState {
    public final ItemStackRenderState item = new ItemStackRenderState();
}
