// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.ss.android.ugc.aweme.experiment;

import java.util.List;

@SuppressWarnings("unused")
public class FeedAdaptionMultiContainerSettingsConfig {
    public final float smallest_container_trans_top_by_bottom_tab = 0;
    public final List<Integer> multi_container_top_type_list = null;
    public final List<Integer> multi_container_bottom_type_list = null;
    public final List<Integer> multi_container_top_type_list_small = null;
    public final List<Float> multi_container_width_threshold = null;
    public final List<Integer> multi_container_align_type_list = null;
    public final List<Float> multi_containers_between_threshold_default = null;
    public final List<Float> multi_containers_between_threshold_text = null;
    public final List<Float> multi_containers_top_black_rate_list = null;

    public FeedAdaptionMultiContainerSettingsConfig(
            float smallestTopOffset,
            List<Integer> tops,
            List<Integer> bottoms,
            List<Integer> smallTops,
            List<Integer> smallBottoms,
            List<Float> widthThresholds,
            List<Integer> alignments,
            List<Float> betweenDefault,
            List<Float> betweenText,
            List<Float> topBlackRates) {}
}
