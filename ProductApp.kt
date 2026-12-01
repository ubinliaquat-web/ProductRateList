package com.productratelist

import android.app.Application
import com.productratelist.sync.SyncManager

class ProductApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SyncManager.schedulePeriodic(this)
    }
}
