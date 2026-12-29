/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.accessor;

public interface LevelAccessor {
    static LevelAccessor of(Object object) {
        return (LevelAccessor) object;
    }

    int rof$getBlockChangeStamp();

    void rof$blockChangeStampAdd();
}
