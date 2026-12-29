/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.world;

import com.carpet.rof.ROFSettings;
import com.carpet.rof.accessor.EntityAccessor;
import com.carpet.rof.accessor.LevelAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

public class ExplosionMergeData {
    public static ExplosionMergeData ACTIVE;
    private static int nextStamp;

    private ServerLevel level;
    private double x;
    private double y;
    private double z;
    private float radius;
    private Entity source;
    private AABB entityBox;

    private int count;
    private boolean blockDamageEmpty;
    private boolean forceStopped;
    private int levelStamp;

    private int pendingMergeCount = 1;
    private int mergedCount = 1;

    private int exposureStamp;
    private final List<Entity> entities = new ArrayList<>();

    public boolean shouldSkipBlockCalculation(
            Explosion explosion, ServerLevel explosionLevel,
            double cx, double cy, double cz, float explosionRadius,
            Entity directSource, ExplosionDamageCalculator calculator) {
        int requestedMerge = this.pendingMergeCount;
        this.resetMerge();

        if (!OptimizedExplosionUtil.isApplicable(explosionRadius, calculator)) {
            return false;
        }

        if (!this.matches(explosionLevel, cx, cy, cz, explosionRadius)) {
            this.begin(explosionLevel, cx, cy, cz, explosionRadius, directSource);
        }
        this.count++;

        if ((this.blockDamageEmpty || this.forceStopped) && this.levelStamp != this.currentBlockStamp()) {
            this.deactivate();
            this.forceStopped = false;
        }

        if (this.blockDamageEmpty) {
            return this.skipBlocks(requestedMerge);
        }
        if (this.forceStopped) {
            return false;
        }
        if (this.count < ROFSettings.optimizedExplosion) {
            return false;
        }

        if (OptimizedExplosionUtil.worstCaseDestroysBlock(explosion, explosionLevel, calculator, cx, cy, cz, explosionRadius)) {
            this.deactivate();
            this.forceStopped = true;
            this.levelStamp = this.currentBlockStamp();
            return false;
        }

        this.activate();
        return this.skipBlocks(requestedMerge);
    }

    private boolean skipBlocks(int requestedMerge) {
        if (ROFSettings.mergeExplosion && requestedMerge > 1) {
            this.mergedCount = requestedMerge;
        }
        return true;
    }

    public boolean matches(ServerLevel level, double x, double y, double z, float radius) {
        return this.level == level && this.x == x && this.y == y && this.z == z && this.radius == radius;
    }

    private void begin(ServerLevel level, double cx, double cy, double cz, float radius, Entity source) {
        this.releaseGroup();
        this.level = level;
        this.x = cx;
        this.y = cy;
        this.z = cz;
        this.radius = radius;
        this.source = source;
        this.entityBox = OptimizedExplosionUtil.makeEntityBox(cx, cy, cz, radius);
    }

    private void activate() {
        this.blockDamageEmpty = true;
        this.forceStopped = false;
        int stamp = ++nextStamp;
        this.exposureStamp = stamp <= 0 ? (nextStamp = 1) : stamp;
        this.entities.clear();
        this.entities.addAll(this.level.getEntities(this.source, this.entityBox));
        this.levelStamp = this.currentBlockStamp();
        ACTIVE = this;
    }

    private void deactivate() {
        if (ACTIVE == this) ACTIVE = null;
        this.blockDamageEmpty = false;
    }

    public void requestMerge(int count) {
        this.pendingMergeCount = Math.max(1, count);
        this.mergedCount = 1;
    }

    public void resetMerge() {
        this.pendingMergeCount = 1;
        this.mergedCount = 1;
    }

    public int mergedCount() {
        return this.mergedCount;
    }

    public void clear() {
        if (this.level != null) this.releaseGroup();
        this.resetMerge();
    }

    private void releaseGroup() {
        this.deactivate();
        this.level = null;
        this.source = null;
        this.entityBox = null;
        this.count = 0;
        this.forceStopped = false;
        this.exposureStamp = 0;
        this.levelStamp = 0;
        this.entities.clear();
    }

    private int currentBlockStamp() {
        return LevelAccessor.of(this.level).rof$getBlockChangeStamp();
    }

    public void tryAddEntity(Entity entity) {
        this.tryAddEntity(entity, entity.getX(), entity.getY(), entity.getZ());
    }

    public void tryAddEntity(Entity entity, double x, double y, double z) {
        if (!this.blockDamageEmpty || entity == this.source || entity.isRemoved() || entity.level != this.level) return;
        double halfWidth = entity.getBbWidth() / 2.0;
        double height = entity.getBbHeight();
        AABB box = new AABB(x - halfWidth, y, z - halfWidth, x + halfWidth, y + height, z + halfWidth);
        if (box.intersects(this.entityBox) && !this.entities.contains(entity)) {
            this.entities.add(entity);
        }
    }

    public List<Entity> entitySnapshot() {
        List<Entity> snapshot = new ArrayList<>(this.entities.size());
        for (int i = 0; i < this.entities.size(); i++) {
            Entity entity = this.entities.get(i);
            if (!entity.isRemoved()) snapshot.add(entity);
        }
        return snapshot;
    }

    public float cachedExposure(Entity entity) {
        EntityAccessor access = EntityAccessor.of(entity);
        int stamp = access.rof$getExposureStamp();
        if (stamp != this.exposureStamp) {
            return Float.NaN;
        }
        return access.rof$getCachedExposure();
    }

    public void cacheExposure(Entity entity, float value) {
        EntityAccessor access = EntityAccessor.of(entity);
        access.rof$setCachedExposure(value);
        access.rof$setExposureStamp(this.exposureStamp);
    }
}
