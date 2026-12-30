// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.amazonaws.ivs.player;

public interface Player {
    String getPath();

    void pause();

    void play();
}
