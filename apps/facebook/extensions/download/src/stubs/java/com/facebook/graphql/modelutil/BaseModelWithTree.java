// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.facebook.graphql.modelutil;

import com.facebook.graphservice.interfaces.Tree;
import com.google.common.collect.ImmutableList;

public abstract class BaseModelWithTree implements Tree {
    public native String getTypeName();

    public final native String getCachedString(int key);

    public final native int getCachedInt(int key);

    public final native BaseModelWithTree getCachedModel(int key, Class type, int typeTag);

    public final native ImmutableList getCachedModelList(int key, Class type, int typeTag);
}
