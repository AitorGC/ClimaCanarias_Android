package com.example

import android.app.Application
import com.example.service.ErrorControlService

class ClimaCanariasApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ErrorControlService.init(this)
    }
}
