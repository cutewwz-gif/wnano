package com.wai.wnano

import android.app.Application
import com.watch.osmo.store.FileSaver
import com.watch.osmo.ui.Haptics
import com.watch.osmo.ui.Prefs
import com.watch.osmo.util.Diag

class WnanoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Haptics.init(this)
        Diag.init(filesDir, getExternalFilesDir(null))
        FileSaver.sweepCache(this)
    }
}
