/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.accessor;

import com.carpet.rof.world.ExtraWorldData;

public interface ServerLevelAccessor {
    static ServerLevelAccessor of(Object object) {
        return (ServerLevelAccessor) object;
    }

    ExtraWorldData rof$getExtraWorldData();
}
