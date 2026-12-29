/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.world;

import com.carpet.rof.ROFSettings;
import com.carpet.rof.accessor.ServerLevelAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.PrimedTnt;

import java.util.HashMap;

public class ExtraWorldData {
    public final HashMap<ROFSettings.EntityPosAndVec, PrimedTnt> mergeTntMap = new HashMap<>();
    public final ExplosionMergeData explosionMergeData = new ExplosionMergeData();

    public static ExtraWorldData fromWorld(ServerLevel world) {
        return ServerLevelAccessor.of(world).rof$getExtraWorldData();
    }
}
