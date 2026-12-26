package zenocompat.geckolib.renderer.base;

import software.bernie.geckolib.cache.object.GeoBone;

/**
 * GeckoLib 5's per-pass bone adjustment over a GeckoLib 4 bone. As in GeckoLib 5, rotations, positions and scales are
 * relative to the bone as modelled (rotation 0 is the geo file's rotation).
 */
public final class BoneSnapshot {
    private final GeoBone bone;
    private final float baseRotX, baseRotY, baseRotZ;
    private final float rotX, rotY, rotZ, posX, posY, posZ, scaleX, scaleY, scaleZ;
    private final boolean hidden, hidingChildren;

    BoneSnapshot(GeoBone bone) {
        this.bone = bone;
        var base = bone.getInitialSnapshot();
        baseRotX = base == null ? 0 : base.getRotX();
        baseRotY = base == null ? 0 : base.getRotY();
        baseRotZ = base == null ? 0 : base.getRotZ();
        rotX = bone.getRotX();
        rotY = bone.getRotY();
        rotZ = bone.getRotZ();
        posX = bone.getPosX();
        posY = bone.getPosY();
        posZ = bone.getPosZ();
        scaleX = bone.getScaleX();
        scaleY = bone.getScaleY();
        scaleZ = bone.getScaleZ();
        hidden = bone.isHidden();
        hidingChildren = bone.isHidingChildren();
    }

    /** GeckoLib 4's bones are shared by every entity of a model: put this one back after the pass. */
    void restore() {
        bone.updateRotation(rotX, rotY, rotZ);
        bone.updatePosition(posX, posY, posZ);
        bone.updateScale(scaleX, scaleY, scaleZ);
        bone.setHidden(hidden);
        bone.setChildrenHidden(hidingChildren);
    }

    public float getRotX() { return bone.getRotX() - baseRotX; }
    public float getRotY() { return bone.getRotY() - baseRotY; }
    public float getRotZ() { return bone.getRotZ() - baseRotZ; }
    public BoneSnapshot setRotX(float value) { bone.setRotX(baseRotX + value); return this; }
    public BoneSnapshot setRotY(float value) { bone.setRotY(baseRotY + value); return this; }
    public BoneSnapshot setRotZ(float value) { bone.setRotZ(baseRotZ + value); return this; }

    public float getTranslateX() { return bone.getPosX(); }
    public float getTranslateY() { return bone.getPosY(); }
    public float getTranslateZ() { return bone.getPosZ(); }
    public BoneSnapshot setTranslateX(float value) { bone.setPosX(value); return this; }
    public BoneSnapshot setTranslateY(float value) { bone.setPosY(value); return this; }
    public BoneSnapshot setTranslateZ(float value) { bone.setPosZ(value); return this; }

    public float getScaleX() { return bone.getScaleX(); }
    public float getScaleY() { return bone.getScaleY(); }
    public float getScaleZ() { return bone.getScaleZ(); }
    public BoneSnapshot setScaleX(float value) { bone.setScaleX(value); return this; }
    public BoneSnapshot setScaleY(float value) { bone.setScaleY(value); return this; }
    public BoneSnapshot setScaleZ(float value) { bone.setScaleZ(value); return this; }

    /** Skips this bone's own cubes (its children still draw, unless {@link #skipChildrenRender}). */
    public BoneSnapshot skipRender(boolean skip) {
        boolean children = bone.isHidingChildren();
        bone.setHidden(skip);
        bone.setChildrenHidden(children);
        return this;
    }

    public BoneSnapshot skipChildrenRender(boolean skip) {
        bone.setChildrenHidden(skip);
        return this;
    }
}
