package com.cadence.app

import android.app.Application
import com.cadence.app.data.CadenceDatabase

class CadenceApp : Application() {
    val database: CadenceDatabase by lazy {
        CadenceDatabase.getInstance(this)
    }
}
