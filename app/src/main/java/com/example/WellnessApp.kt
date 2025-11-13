package com.example

import android.app.Application
import com.example.data.db.WellnessDatabase
import com.example.data.repository.WellnessRepository

class WellnessApp : Application() {

    lateinit var database: WellnessDatabase
        private set

    lateinit var repository: WellnessRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = WellnessDatabase.getInstance(this)
        repository = WellnessRepository(database)
    }

    companion object {
        lateinit var instance: WellnessApp
            private set
    }
}
