// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.facebook.graphservice.interfaces;

import java.util.List;

public class PaginableList {
    public final boolean hasNextPage() {
        throw new UnsupportedOperationException();
    }

    public final List<Object> underlyingList() {
        throw new UnsupportedOperationException();
    }
}
