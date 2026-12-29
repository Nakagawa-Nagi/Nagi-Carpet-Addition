/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.mixin;

import com.carpet.rof.world.ExplosionMergeData;
import com.carpet.rof.world.ExtraWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(value = Explosion.class, priority = 500)
public abstract class ExplosionMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private double x;
    @Shadow @Final private double y;
    @Shadow @Final private double z;
    @Shadow @Final private Entity source;
    @Shadow @Final private float radius;
    @Shadow @Final private ExplosionDamageCalculator damageCalculator;
    @Shadow @Final private Map<Player, Vec3> hitPlayers;

    @Shadow public abstract DamageSource getDamageSource();

    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void rof$optimizedEntityOnlyExplode(CallbackInfo ci) {
        if (!(this.level instanceof ServerLevel)) return;
        ServerLevel serverLevel = (ServerLevel) this.level;
        Explosion self = (Explosion) (Object) this;
        ExplosionMergeData data = ExtraWorldData.fromWorld(serverLevel).explosionMergeData;

        if (!data.shouldSkipBlockCalculation(self, serverLevel, this.x, this.y, this.z, this.radius, this.source, this.damageCalculator)) {
            return;
        }

        // Exact vanilla 1.17.1 entity damage & push loop with cached entities, cached exposure, and ULP-exact merged push
        this.level.gameEvent(this.source, GameEvent.EXPLODE, new BlockPos(this.x, this.y, this.z));

        float doubleRadius = this.radius * 2.0F;
        List<Entity> entities = data.entitySnapshot();
        Vec3 center = new Vec3(this.x, this.y, this.z);
        int mergedCount = data.mergedCount();

        for (int i = 0; i < entities.size(); i++) {
            Entity entity = entities.get(i);
            if (entity.ignoreExplosion()) continue;

            double distRatio = Math.sqrt(entity.distanceToSqr(center)) / (double) doubleRadius;
            if (distRatio > 1.0) continue;

            double dx = entity.getX() - this.x;
            double dy = (entity instanceof PrimedTnt ? entity.getY() : entity.getEyeY()) - this.y;
            double dz = entity.getZ() - this.z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist == 0.0) continue;

            dx /= dist;
            dy /= dist;
            dz /= dist;

            float cached = data.cachedExposure(entity);
            double seen;
            if (!Float.isNaN(cached)) {
                seen = (double) cached;
            } else {
                float computed = Explosion.getSeenPercent(center, entity);
                data.cacheExposure(entity, computed);
                seen = (double) computed;
            }

            double impact = (1.0 - distRatio) * seen;
            entity.hurt(this.getDamageSource(), (float) ((int) ((impact * impact + impact) / 2.0 * 7.0 * (double) doubleRadius + 1.0)));

            double knockback = impact;
            if (entity instanceof LivingEntity) {
                knockback = ProtectionEnchantment.getExplosionKnockbackAfterDampener((LivingEntity) entity, impact);
            }

            double pushX = dx * knockback;
            double pushY = dy * knockback;
            double pushZ = dz * knockback;
            Vec3 motion = entity.getDeltaMovement();
            for (int m = 0; m < mergedCount; m++) {
                motion = motion.add(pushX, pushY, pushZ);
            }
            entity.setDeltaMovement(motion);

            if (entity instanceof Player) {
                Player player = (Player) entity;
                if (!player.isSpectator() && (!player.isCreative() || !player.getAbilities().flying)) {
                    this.hitPlayers.put(player, new Vec3(dx * impact * mergedCount, dy * impact * mergedCount, dz * impact * mergedCount));
                }
            }
        }

        ci.cancel();
    }
}
