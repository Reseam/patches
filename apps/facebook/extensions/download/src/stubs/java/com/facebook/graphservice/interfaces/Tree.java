// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.facebook.graphservice.interfaces;

public interface Tree {
    String getString(int key);

    int getIntValue(int key);

    Tree getTree(int key);

    boolean isValidGraphServicesJNIModel();
}
