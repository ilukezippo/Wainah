package com.ilukezippo.wainah.ui

import androidx.work.testing.WorkManagerTestInitHelper
import com.ilukezippo.wainah.WainahApp

/** The real app for screenshot tests, with WorkManager in test mode so the daily price check can be scheduled. */
class ShotsApp : WainahApp() {
    override fun onCreate() {
        WorkManagerTestInitHelper.initializeTestWorkManager(this)
        super.onCreate()
    }
}
