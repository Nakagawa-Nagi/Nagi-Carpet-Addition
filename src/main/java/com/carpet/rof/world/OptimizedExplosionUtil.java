/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.world;

import com.carpet.rof.ROFSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EntityBasedExplosionDamageCalculator;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

public final class OptimizedExplosionUtil {
    private static final float MAX_POWER_FACTOR = 1.3F;

    private OptimizedExplosionUtil() {
    }

    public static boolean isApplicable(float radius, ExplosionDamageCalculator calculator) {
        return ROFSettings.optimizedExplosionEnabled()
                && radius > 1.0E-5F
                && isSupportedCalculator(calculator);
    }

    private static boolean isSupportedCalculator(ExplosionDamageCalculator calculator) {
        if (calculator == null) return false;
        Class<?> type = calculator.getClass();
        return type == ExplosionDamageCalculator.class
                || type == EntityBasedExplosionDamageCalculator.class;
    }

    public static AABB makeEntityBox(double cx, double cy, double cz, float radius) {
        float doubleRadius = radius * 2.0F;
        return new AABB(
                Mth.floor(cx - doubleRadius - 1.0),
                Mth.floor(cy - doubleRadius - 1.0),
                Mth.floor(cz - doubleRadius - 1.0),
                Mth.floor(cx + doubleRadius + 1.0),
                Mth.floor(cy + doubleRadius + 1.0),
                Mth.floor(cz + doubleRadius + 1.0));
    }

    public static boolean worstCaseDestroysBlock(
            Explosion explosion, ServerLevel level, ExplosionDamageCalculator calculator,
            double cx, double cy, double cz, float radius) {
        float maxPower = radius * MAX_POWER_FACTOR;
        for (int xx = 0; xx < 16; xx++) {
            for (int yy = 0; yy < 16; yy++) {
                for (int zz = 0; zz < 16; zz++) {
                    if (xx != 0 && xx != 15 && yy != 0 && yy != 15 && zz != 0 && zz != 15) continue;
                    double xd = xx / 15.0F * 2.0F - 1.0F;
                    double yd = yy / 15.0F * 2.0F - 1.0F;
                    double zd = zz / 15.0F * 2.0F - 1.0F;
                    double length = Math.sqrt(xd * xd + yd * yd + zd * zd);
                    if (rayDestroysBlock(explosion, level, calculator, cx, cy, cz, maxPower,
                            xd / length, yd / length, zd / length)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean rayDestroysBlock(
            Explosion explosion, ServerLevel level, ExplosionDamageCalculator calculator,
            double cx, double cy, double cz, float maxPower,
            double xd, double yd, double zd) {
        double x = cx;
        double y = cy;
        double z = cz;
        float power = maxPower;
        while (power > 0.0F) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isInWorldBounds(pos)) return false;
            BlockState state = level.getBlockState(pos);
            FluidState fluid = level.getFluidState(pos);
            Optional<Float> resistance = calculator.getBlockExplosionResistance(explosion, level, pos, state, fluid);
            if (resistance.isPresent()) {
                power -= (resistance.get() + 0.3F) * 0.3F;
            }
            if (power > 0.0F && !state.isAir() && calculator.shouldBlockExplode(explosion, level, pos, state, power)) {
                return true;
            }
            power -= 0.22500001F;
            x += xd * 0.30000001192092896;
            y += yd * 0.30000001192092896;
            z += zd * 0.30000001192092896;
        }
        return false;
    }
}
