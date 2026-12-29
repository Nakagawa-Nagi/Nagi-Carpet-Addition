/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.accessor;

public interface EntityAccessor {
    static EntityAccessor of(Object object) {
        return (EntityAccessor) object;
    }

    int rof$getExposureStamp();

    void rof$setExposureStamp(int value);

    float rof$getCachedExposure();

    void rof$setCachedExposure(float value);
}
