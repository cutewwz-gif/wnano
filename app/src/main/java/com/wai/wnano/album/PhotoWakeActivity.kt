package com.wai.wnano.album

import android.app.Activity
import android.os.Bundle

/**
 * Other watch apps start this when ColorOS refuses to cold-start the photo provider.
 * The activity only brings the process up, then finishes.
 */
class PhotoWakeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        finish()
    }
}
