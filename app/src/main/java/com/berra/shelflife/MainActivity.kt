package com.berra.shelflife

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.berra.shelflife.worker.ExpiryWorkerScheduler
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->

            if (isGranted) {
                android.util.Log.d(
                    "ShelfLifeNotification",
                    "Bildirim izni verildi"
                )
            } else {
                android.util.Log.d(
                    "ShelfLifeNotification",
                    "Bildirim izni verilmedi"
                )
            }
        }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        requestNotificationPermission()
        ExpiryWorkerScheduler.schedule(this)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        val navHostFragment = supportFragmentManager
            .findFragmentById(
                R.id.nav_host_fragment
            ) as NavHostFragment

        val navController = navHostFragment.navController

        val bottomNavigationView =
            findViewById<BottomNavigationView>(
                R.id.bottom_navigation
            )

        val toolbar =
            findViewById<MaterialToolbar>(
                R.id.main_toolbar
            )

        bottomNavigationView.setupWithNavController(
            navController
        )

        // Geri dönüş oku
        toolbar.setNavigationIcon(
            androidx.appcompat.R.drawable.abc_ic_ab_back_material
        )

        toolbar.setNavigationContentDescription("Geri dön")

        toolbar.setNavigationOnClickListener {
            navController.navigateUp()
        }

        // Alt menüdeki ana ekranlar
        val mainScreens = setOf(
            R.id.homeFragment,
            R.id.productListFragment,
            R.id.expiringProductsFragment,
            R.id.profileFragment
        )

        // Yeni geri dönüş oku gösterilecek ekranlar
        val screensWithBackArrow = mapOf(
            R.id.addProductFragment to "Ürün Ekle",
            R.id.barcodeScannerFragment to "Barkod Tara",
            R.id.createHouseholdFragment to "Ortak Ev Oluştur",
            R.id.joinHouseholdFragment to "Ortak Eve Katıl",
            R.id.pendingJoinRequestsFragment to "Katılma İstekleri",
            R.id.registerFragment to "Kayıt Ol"
        )

        navController.addOnDestinationChangedListener {
                _, destination, _ ->

            // Alt menü yalnızca ana ekranlarda görünsün
            bottomNavigationView.visibility =
                if (destination.id in mainScreens) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

            // Geri dönüş oku yalnızca belirlenen
            // alt sayfalarda gösterilsin
            val screenTitle =
                screensWithBackArrow[destination.id]

            if (screenTitle != null) {

                toolbar.title = screenTitle
                toolbar.visibility = View.VISIBLE

            } else {

                toolbar.visibility = View.GONE
            }
        }
    }
}
