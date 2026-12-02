
package com.berra.shelflife.config

import com.berra.shelflife.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.tasks.await

object SupabaseConfig {

    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    ) {
        install(Storage)
    }

    suspend fun getFirebaseIdToken(): String {
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException("Kullanıcı giriş yapmamış")

        val result = user.getIdToken(false).await()

        return result.token
            ?: throw IllegalStateException("Firebase kimlik belirteci alınamadı")
    }
}
