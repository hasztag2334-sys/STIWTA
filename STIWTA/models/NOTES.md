# MiG-21bis for GeckoLib 4, NeoForge 1.21.1

The Java below is a starting sketch. It has not been compiled or run.

## Where the files go (under `assets/<modid>/`)

| File | Folder |
|---|---|
| `mig21bis.geo.json` | `geo/entity/` |
| `mig21bis.animation.json` | `animations/entity/` |
| `mig21bis.png`, `mig21bis_glowmask.png` | `textures/entity/` |

`mig21bis.bbmodel` is the editable source. It opens as a Bedrock model; to edit it as a
GeckoLib model, use File > Convert Project with the GeckoLib plugin installed.

## Renderer (translucent glass and glow)

```java
public class Mig21Renderer extends GeoEntityRenderer<Mig21Entity> {
    public Mig21Renderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Mig21Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(Mig21Entity entity, ResourceLocation texture,
                                    MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
```

## Hide the flame when the afterburner is off (in the GeoModel)

```java
@Override
public void setCustomAnimations(Mig21Entity plane, long id, AnimationState<Mig21Entity> state) {
    GeoBone flame = getAnimationProcessor().getBone("afterburner");
    if (flame != null) flame.setHidden(!plane.isAfterburnerOn());
}
```

## Seat and culling (in the entity)

```java
@Override
protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions size, float partialTick) {
    return new Vec3(0, 1.5, 1.5).yRot(-getYRot() * Mth.DEG_TO_RAD);
}

@Override
public AABB getBoundingBoxForCulling() {
    return getBoundingBox().inflate(9, 3, 9);
}
```

## Animations

`gear_retract`, `gear_extend`, `canopy_open`, `canopy_close`, `airbrake_open`,
`airbrake_close`, `afterburner_loop`.

Use a separate animation controller for gear, canopy, air brakes and afterburner,
so they can play at the same time.

Flaps, ailerons, tailplanes, rudder, stick, throttle and wheels have pivots but no
animations. Rotate those bones from code, following the flight controls.
