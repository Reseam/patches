// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.airbnb.lottie;

import android.content.Context;
import android.widget.ImageView;
import java.io.InputStream;

/** Compile-time view of the Lottie class already shipped by YouTube, an ImageView there too. */
public class LottieAnimationView extends ImageView {
    public LottieAnimationView(Context context) {
        super(context);
    }

    public void patch_setAnimation(int resourceId) {}

    public void patch_setAnimation(InputStream stream, String cacheKey) {}
}
