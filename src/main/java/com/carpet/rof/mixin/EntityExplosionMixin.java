/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.mixin;

import com.carpet.rof.accessor.EntityAccessor;
import com.carpet.rof.world.ExplosionMergeData;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityExplosionMixin implements EntityAccessor {
    @Unique
    private int rof$exposureStamp;

    @Unique
    private float rof$cachedExposure;

    @Override
    public int rof$getExposureStamp() {
        return this.rof$exposureStamp;
    }

    @Override
    public void rof$setExposureStamp(int value) {
        this.rof$exposureStamp = value;
    }

    @Override
    public float rof$getCachedExposure() {
        return this.rof$cachedExposure;
    }

    @Override
    public void rof$setCachedExposure(float value) {
        this.rof$cachedExposure = value;
    }

    @Inject(method = "setPosRaw", at = @At("HEAD"))
    private void rof$invalidateExposureOnMove(double x, double y, double z, CallbackInfo ci) {
        ExplosionMergeData data = ExplosionMergeData.ACTIVE;
        if (data != null) {
            data.tryAddEntity((Entity) (Object) this, x, y, z);
        }
        if (this.rof$exposureStamp > 0) {
            this.rof$exposureStamp = -1;
        }
    }
}
