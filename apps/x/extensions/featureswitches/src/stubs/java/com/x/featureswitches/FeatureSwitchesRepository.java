// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.x.featureswitches;

import java.util.Map;

public interface FeatureSwitchesRepository {
    Map<String, Object> getFeatureSwitches();
}
