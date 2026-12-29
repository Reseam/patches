// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.google.common.collect;

import java.util.AbstractList;
import java.util.Collection;

public abstract class ImmutableList<E> extends AbstractList<E> {
    public static <E> ImmutableList<E> copyOf(Collection<? extends E> elements) {
        throw new UnsupportedOperationException();
    }
}
