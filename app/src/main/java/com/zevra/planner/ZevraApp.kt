package com.zevra.planner

import android.app.Application
import com.zevra.planner.data.PlannerRepository
import com.zevra.planner.data.SettingsStore
import com.zevra.planner.data.mock.MockPlannerRepository
import com.zevra.planner.data.mock.sampleData

class ZevraApp : Application() {
    val settings by lazy { SettingsStore(this) }

    /** The one line to change when a real backend is ready. */
    val repository: PlannerRepository by lazy { MockPlannerRepository(sampleData()) }
}
