package com.berra.shelflife

import android.app.Application
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

class ShelfLifeApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG && BuildConfig.USE_FIREBASE_EMULATOR) {
            FirebaseAuth.getInstance()
                .useEmulator("10.0.2.2", 9099)

            FirebaseFirestore.getInstance()
                .useEmulator("10.0.2.2", 8080)

            FirebaseFunctions.getInstance()
                .useEmulator("10.0.2.2", 5001)
        }
    }
}
