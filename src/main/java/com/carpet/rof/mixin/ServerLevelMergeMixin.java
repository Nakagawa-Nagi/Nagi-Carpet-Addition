/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.mixin;

import com.carpet.rof.ROFSettings;
import com.carpet.rof.accessor.PrimedTntAccessor;
import com.carpet.rof.accessor.ServerLevelAccessor;
import com.carpet.rof.world.ExplosionMergeData;
import com.carpet.rof.world.ExtraWorldData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.entity.EntityTickList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMergeMixin implements ServerLevelAccessor {
    @Shadow
    @Final
    EntityTickList entityTickList;

    @Unique
    private final ExtraWorldData rof$extraWorldData = new ExtraWorldData();

    @Override
    public ExtraWorldData rof$getExtraWorldData() {
        return this.rof$extraWorldData;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void rof$clearTickCaches(BooleanSupplier haveTime, CallbackInfo ci) {
        this.rof$extraWorldData.mergeTntMap.clear();
        this.rof$extraWorldData.explosionMergeData.clear();
    }

    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/entity/EntityTickList;forEach(Ljava/util/function/Consumer;)V")
    )
    private void rof$preMergeTnt(BooleanSupplier haveTime, CallbackInfo ci) {
        if (ROFSettings.mergeTNTNext == ROFSettings.MergeTNTNextMode.ALMOST_VANILLA) {
            this.rof$preMergeAdjacentTnt(true);
        } else if (ROFSettings.mergeTNTNext == ROFSettings.MergeTNTNextMode.SAFE_PLUS) {
            this.rof$preMergeAdjacentTnt(false);
        }
    }

    @Inject(method = "addEntity(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"))
    private void rof$trackSpawnedEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        ExplosionMergeData data = ExplosionMergeData.ACTIVE;
        if (data != null) {
            data.tryAddEntity(entity);
        }
    }

    @Unique
    private void rof$preMergeAdjacentTnt(boolean onlyAtExplode) {
        PrimedTnt[] leader = new PrimedTnt[1];
        ROFSettings.EntityPosAndVec[] leaderKey = new ROFSettings.EntityPosAndVec[1];
        this.entityTickList.forEach(entity -> {
            if (!this.rof$willTick(entity)) return;
            if (!(entity instanceof PrimedTnt)) {
                leader[0] = null;
                return;
            }
            PrimedTnt tnt = (PrimedTnt) entity;
            if (onlyAtExplode && tnt.getFuse() != 1) {
                leader[0] = null;
                return;
            }
            ROFSettings.EntityPosAndVec key = ROFSettings.EntityPosAndVec.of(tnt);
            if (leader[0] != null && key.equals(leaderKey[0])) {
                PrimedTntAccessor.of(leader[0]).rof$addMergeCount(PrimedTntAccessor.of(tnt).rof$getMergedTNTNCount());
                tnt.discard();
            } else {
                leader[0] = tnt;
                leaderKey[0] = key;
            }
        });
    }

    @Unique
    private boolean rof$willTick(Entity entity) {
        ServerLevel level = (ServerLevel) (Object) this;
        return !entity.isRemoved()
                && (entity instanceof ServerPlayer || level.isPositionEntityTicking(entity.blockPosition()));
    }
}
