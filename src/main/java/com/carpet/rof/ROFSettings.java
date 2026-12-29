/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof;

import carpet.settings.Rule;
import carpet.settings.RuleCategory;
import dev.nagi.carpet.NagiSettings;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;

public class ROFSettings {
    public static final String ROF = "ROF";

    public enum MergeTNTNextMode {
        TRUE, FALSE, SAFE, ALMOST_VANILLA, SAFE_PLUS;

        public boolean mergeDuringCountdown() {
            return this == TRUE || this == SAFE;
        }

        public boolean simulateMovementOnExplode() {
            return this == SAFE || this == ALMOST_VANILLA || this == SAFE_PLUS;
        }
    }

    @Rule(
            desc = "A more aggressive TNT merging scheme, may cause unexpected results. Cannot be used together with other TNT merging rules.",
            extra = {
                    "False: no merging",
                    "TRUE: old explosion handling; moving merged TNT behaves unlike vanilla",
                    "SAFE: safer explosion handling; moving merged TNT behaves like vanilla",
                    "AlmostVanilla: merges only at explosion time in a once-per-tick pre-pass over adjacent same-position TNTs, keeping entity tick order",
                    "AlmostVanilla should not change TNT behaviour; report any vanilla mismatch as an issue",
                    "SafePlus: tries every tick in a pre-pass to merge adjacent TNTs in tick order that share the same position, velocity and fuse",
                    "Ported from ROF-Carpet-Addition"
            },
            category = {NagiSettings.NAGI, ROF, RuleCategory.OPTIMIZATION, RuleCategory.TNT, RuleCategory.FEATURE}
    )
    public static MergeTNTNextMode mergeTNTNext = MergeTNTNextMode.FALSE;

    @Rule(
            desc = "Once this many explosions hit the same point within one game tick, the block calculation is skipped when a worst-case check proves no block can be destroyed; only entities are affected",
            extra = {
                    "0 or less disables it",
                    "Only same-tick explosions with identical coordinates and power",
                    "Ported from ROF-Carpet-Addition"
            },
            options = {"0", "4", "8", "16"},
            strict = false,
            category = {NagiSettings.NAGI, ROF, RuleCategory.OPTIMIZATION, RuleCategory.TNT, RuleCategory.EXPERIMENTAL}
    )
    public static int optimizedExplosion = 0;

    @Rule(
            desc = "Merges the multiple explosions produced by one merged TNT into a single explosion, so entities are affected only once. Only applies when TNT merging and explosion optimization are both enabled.",
            extra = {
                    "Requires mergeTNTNext to be a mode other than False",
                    "Damage is applied once; knockback is scaled by the merge count, so the total push matches vanilla",
                    "Ported from ROF-Carpet-Addition"
            },
            category = {NagiSettings.NAGI, ROF, RuleCategory.OPTIMIZATION, RuleCategory.TNT, RuleCategory.FEATURE}
    )
    public static boolean mergeExplosion = false;

    @Rule(
            desc = "Optimizes TNT entities by removing unnecessary TNT entity packets (Fuse) and reducing packet frequency",
            extra = {
                    "May cause client display errors",
                    "Ported from ROF-Carpet-Addition"
            },
            category = {NagiSettings.NAGI, ROF, RuleCategory.OPTIMIZATION, RuleCategory.TNT}
    )
    public static boolean tntPacketOptimization = false;

    public static boolean optimizedExplosionEnabled() {
        return optimizedExplosion > 0;
    }

    public static final class EntityPosAndVec {
        private final long posXBits;
        private final long posYBits;
        private final long posZBits;
        private final long vecXBits;
        private final long vecYBits;
        private final long vecZBits;
        private final int fuse;
        private final int hash;

        public EntityPosAndVec(double posX, double posY, double posZ,
                               double vecX, double vecY, double vecZ,
                               int fuse) {
            this.posXBits = Double.doubleToLongBits(posX);
            this.posYBits = Double.doubleToLongBits(posY);
            this.posZBits = Double.doubleToLongBits(posZ);
            this.vecXBits = Double.doubleToLongBits(vecX);
            this.vecYBits = Double.doubleToLongBits(vecY);
            this.vecZBits = Double.doubleToLongBits(vecZ);
            this.fuse = fuse;
            this.hash = Objects.hash(posXBits, posYBits, posZBits, vecXBits, vecYBits, vecZBits, fuse);
        }

        public static EntityPosAndVec of(PrimedTnt tnt) {
            Vec3 delta = tnt.getDeltaMovement();
            return new EntityPosAndVec(tnt.getX(), tnt.getY(), tnt.getZ(), delta.x, delta.y, delta.z, tnt.getFuse());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof EntityPosAndVec)) return false;
            EntityPosAndVec that = (EntityPosAndVec) o;
            return posXBits == that.posXBits
                    && posYBits == that.posYBits
                    && posZBits == that.posZBits
                    && vecXBits == that.vecXBits
                    && vecYBits == that.vecYBits
                    && vecZBits == that.vecZBits
                    && fuse == that.fuse;
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }
}
