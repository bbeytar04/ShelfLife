
package com.berra.shelflife.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.berra.shelflife.database.AppDatabase
import com.google.firebase.auth.FirebaseAuth
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.berra.shelflife.R

class ExpiryCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {


    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                "expiry_channel",
                "Son Kullanma Tarihi Hatırlatıcıları",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            channel.description =
                "Son kullanma tarihi yaklaşan ürünler için bildirimler"

            val notificationManager =
                applicationContext.getSystemService(
                    Context.NOTIFICATION_SERVICE
                ) as NotificationManager

            notificationManager.createNotificationChannel(channel)
        }
    }


    private fun sendExpiryNotification(
        productName: String,
        remainingDays: Long,
        notificationId: Int
    ) {
        val message = when (remainingDays) {
            0L -> "$productName ürününün son kullanma tarihi bugün!"
            1L -> "$productName ürününün son kullanma tarihine 1 gün kaldı."
            else -> "$productName ürününün son kullanma tarihine $remainingDays gün kaldı."
        }

        val notification = NotificationCompat.Builder(
            applicationContext,
            "expiry_channel"
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("ShelfLife - Son Kullanma Hatırlatıcısı")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        if (ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(applicationContext)
                .notify(notificationId, notification)
        }
    }



    override suspend fun doWork(): Result {

        createNotificationChannel()

        val currentUser = FirebaseAuth.getInstance().currentUser
            ?: return Result.success()

        val uid = currentUser.uid

        val database = AppDatabase.getDatabase(applicationContext)
        val productDao = database.productDao()

        val products = productDao.getProductsByUser(uid)


        val preferences = applicationContext.getSharedPreferences(
            "ShelfLifePreferences_$uid",
            Context.MODE_PRIVATE
        )

        val notificationDays = preferences.getInt(
            "notificationDays",
            3
        )


        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()

        for (product in products) {
            if (product.consumedAt != null || product.wastedAt != null) {
                continue
            }

            val expiryDate = Instant
                .ofEpochMilli(product.expiryDate)
                .atZone(zoneId)
                .toLocalDate()

            val remainingDays = ChronoUnit.DAYS.between(
                today,
                expiryDate
            )



            if (remainingDays in 0..notificationDays) {

                android.util.Log.d(
                    "ShelfLifeWorker",
                    "BİLDİRİM GEREKLİ: ${product.name} - $remainingDays gün kaldı"
                )

                val notificationId = "${product.userId}_${product.id}".hashCode()


                val notificationKey = "lastNotification_${product.id}"
                val todayString = today.toString()

                val lastNotificationDate = preferences.getString(
                    notificationKey,
                    null
                )


                android.util.Log.d(
                    "ShelfLifeWorker",
                    "${product.name} - Son bildirim tarihi: $lastNotificationDate, Bugün: $todayString"
                )


                if (lastNotificationDate != todayString) {

                    val notificationId =
                        "${product.userId}_${product.id}".hashCode()

                    sendExpiryNotification(
                        productName = product.name,
                        remainingDays = remainingDays,
                        notificationId = notificationId
                    )

                    preferences.edit()
                        .putString(notificationKey, todayString)
                        .apply()
                }

            }


        }

        return Result.success()
    }



}
