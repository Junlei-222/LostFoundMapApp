package com.example.lostfoundmap

import android.app.Application
import com.google.android.libraries.places.api.Places

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (!Places.isInitialized()) {
            Places.initialize(applicationContext, "AIzaSyButLFZhiwrzZGpNocnEN6K2Aux_X-9GgU")
        }
    }
}