/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.mixin;

import com.carpet.rof.ROFSettings;
import com.carpet.rof.accessor.PrimedTntAccessor;
import com.carpet.rof.world.ExplosionMergeData;
import com.carpet.rof.world.ExtraWorldData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PrimedTnt.class)
public abstract class PrimedTntMixin extends Entity implements PrimedTntAccessor {
    @Unique
    private int mergedTNTNCount = 1;

    @Shadow
    public abstract int getFuse();

    public PrimedTntMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void rof$addMergeCount(int mergeCount) {
        this.mergedTNTNCount += mergeCount;
    }

    @Override
    public int rof$getMergedTNTNCount() {
        return this.mergedTNTNCount;
    }

    @Override
    public void rof$setMergedTNTNCount(int value) {
        this.mergedTNTNCount = value;
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/PrimedTnt;getFuse()I"), cancellable = true)
    private void rof$mergeDuringCountdown(CallbackInfo ci) {
        if (!ROFSettings.mergeTNTNext.mergeDuringCountdown() || this.isRemoved() || this.getFuse() < 2) return;
        if (!(this.level instanceof ServerLevel)) return;
        ServerLevel world = (ServerLevel) this.level;

        PrimedTnt self = (PrimedTnt) (Object) this;
        PrimedTnt leader = ExtraWorldData.fromWorld(world).mergeTntMap.putIfAbsent(ROFSettings.EntityPosAndVec.of(self), self);
        if (leader != null) {
            PrimedTntAccessor.of(leader).rof$addMergeCount(this.mergedTNTNCount);
            this.discard();
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void rof$tickMergedExplode(CallbackInfo ci) {
        if (!ROFSettings.mergeTNTNext.simulateMovementOnExplode() || this.isRemoved() || this.getFuse() != 1 || this.mergedTNTNCount < 2) {
            return;
        }
        if (!(this.level instanceof ServerLevel)) return;
        ServerLevel serverLevel = (ServerLevel) this.level;

        this.rof$explodeMergedWithMovement(serverLevel);
        ci.cancel();
    }

    @Unique
    private void rof$explodeMergedWithMovement(ServerLevel level) {
        double originX = this.getX();
        double originY = this.getY();
        double originZ = this.getZ();
        boolean originOnGround = this.onGround;
        ExplosionMergeData data = ExtraWorldData.fromWorld(level).explosionMergeData;
        Vec3 lastExplosionPos = null;

        for (int i = 0; i < this.mergedTNTNCount; i++) {
            Vec3 velocity = this.getDeltaMovement();
            if (!this.isNoGravity()) {
                this.setDeltaMovement(velocity.add(0.0, -0.04, 0.0));
            }
            this.move(MoverType.SELF, this.getDeltaMovement());
            Vec3 explosionPos = new Vec3(this.getX(), this.getY(), this.getZ());
            this.setDeltaMovement(velocity);
            this.setPos(originX, originY, originZ);
            this.onGround = originOnGround;

            data.requestMerge(explosionPos.equals(lastExplosionPos) ? this.mergedTNTNCount - i : 1);
            lastExplosionPos = explosionPos;
            level.explode(
                    this,
                    explosionPos.x,
                    explosionPos.y + (double) this.getBbHeight() * 0.0625,
                    explosionPos.z,
                    4.0F,
                    Explosion.BlockInteraction.BREAK);
            i += data.mergedCount() - 1;
        }
        this.discard();
    }

    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void rof$onExplode(CallbackInfo ci) {
        if (this.mergedTNTNCount <= 0) {
            ci.cancel();
            return;
        }
        if (this.mergedTNTNCount == 1 || !(this.level instanceof ServerLevel)) return;
        ServerLevel serverLevel = (ServerLevel) this.level;

        ExplosionMergeData data = ExtraWorldData.fromWorld(serverLevel).explosionMergeData;
        for (int i = 0; i < this.mergedTNTNCount - 1; i++) {
            data.requestMerge(this.mergedTNTNCount - i);
            serverLevel.explode(this, this.getX(), this.getY(0.0625), this.getZ(), 4.0F, Explosion.BlockInteraction.BREAK);
            if (data.mergedCount() > 1) {
                ci.cancel();
                return;
            }
        }
        data.resetMerge();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void rof$writeMergedCount(CompoundTag tag, CallbackInfo ci) {
        if (this.mergedTNTNCount > 1) {
            tag.putInt("mergedTNT", this.mergedTNTNCount);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void rof$readMergedCount(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("mergedTNT")) {
            this.mergedTNTNCount = Math.max(1, tag.getInt("mergedTNT"));
        }
    }
}
