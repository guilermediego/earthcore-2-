package com.example.earthcore;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

// Aparência da dimensão: sem céu, sem nuvens, névoa densa alaranjada (a cor vem do bioma).
public class EarthCoreEffects extends DimensionSpecialEffects {
    public EarthCoreEffects() {
        super(Float.NaN, true, DimensionSpecialEffects.SkyType.NONE, false, true);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor.multiply(brightness * 0.94 + 0.06, brightness * 0.94 + 0.06, brightness * 0.91 + 0.09);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return true;
    }
}
