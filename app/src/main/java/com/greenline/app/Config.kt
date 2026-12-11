package com.greenline.app

object Config {
    // Apps that count as "social media". Add or remove package names here.
    val SOCIAL = setOf(
        "com.instagram.android",
        "com.facebook.katana",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.twitter.android",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.google.android.youtube",
        "com.pinterest"
    )

    // Counted too, but only while Test mode is on, so you can test with Chrome.
    const val TEST_APP = "com.android.chrome"

    const val PREFS = "greenline"
    const val USE_STEP_SEC = 600.0   // 10 minutes of use = one level up
    const val OFF_STEP_SEC = 600.0   // 10 minutes screen off = one level down
}
