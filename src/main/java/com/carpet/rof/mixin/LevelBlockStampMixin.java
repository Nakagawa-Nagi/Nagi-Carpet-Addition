/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.mixin;

import com.carpet.rof.accessor.LevelAccessor;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Level.class)
public abstract class LevelBlockStampMixin implements LevelAccessor {
    @Unique
    private int rof$blockChangeStamp = 0;

    @Override
    public int rof$getBlockChangeStamp() {
        return this.rof$blockChangeStamp;
    }

    @Override
    public void rof$blockChangeStampAdd() {
        this.rof$blockChangeStamp++;
    }
}
