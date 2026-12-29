/*
 * Ported from ROF-Carpet-Addition (https://github.com/Melationin/ROF-Carpet-Addition)
 * Original Author: Melationin (Zhddsj)
 * Copyright (c) 2025 Melationin
 * Licensed under the MIT License. See the LICENSE file in the project root for full license information.
 */
package com.carpet.rof.accessor;

public interface PrimedTntAccessor {
    static PrimedTntAccessor of(Object object) {
        return (PrimedTntAccessor) object;
    }

    void rof$addMergeCount(int mergeCount);

    int rof$getMergedTNTNCount();

    void rof$setMergedTNTNCount(int value);
}
