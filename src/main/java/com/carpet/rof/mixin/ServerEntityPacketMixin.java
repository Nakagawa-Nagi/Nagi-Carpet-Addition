/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.mixin;

import com.carpet.rof.ROFSettings;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerEntity.class)
public abstract class ServerEntityPacketMixin {
    @Shadow @Final private Entity entity;

    @Inject(method = "sendDirtyEntityData", at = @At("HEAD"), cancellable = true)
    private void rof$cancelRedundantTntFusePacket(CallbackInfo ci) {
        if (ROFSettings.tntPacketOptimization && this.entity instanceof PrimedTnt) {
            if (((PrimedTnt) this.entity).getFuse() > 1) {
                ci.cancel();
            }
        }
    }
}
