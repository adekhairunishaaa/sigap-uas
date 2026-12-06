package com.sigap.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.firebase.auth.FirebaseAuth
import com.sigap.app.databinding.ActivityMainBinding
import com.sigap.app.ui.auth.LoginActivity
import com.sigap.app.ui.supply.SupplyViewModel
import com.sigap.app.util.ReminderWorker

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private val supplyVm: SupplyViewModel by viewModels()
    private lateinit var navController: androidx.navigation.NavController

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* ditolak pun aplikasi tetap jalan */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java)); finish(); return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, 0, bars.right, 0)
            b.appBar.setPadding(0, bars.top, 0, 0)
            b.bottomNav.setPadding(0, 0, 0, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }

        setSupportActionBar(b.toolbar)
        val host = supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
        navController = host.navController
        val topLevel = setOf(
            R.id.supplyListFragment, R.id.quakeFragment, R.id.sosFragment, R.id.profileFragment
        )
        setupActionBarWithNavController(navController, AppBarConfiguration(topLevel))
        b.bottomNav.setupWithNavController(navController)
        navController.addOnDestinationChangedListener { _, dest, _ ->
            b.bottomNav.isVisible = dest.id in topLevel
        }

        supplyVm.message.observe(this) { e ->
            e.getIfNotHandled()?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
        }

        requestNotificationPermission()
        ReminderWorker.schedule(this)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onSupportNavigateUp(): Boolean =
        navController.navigateUp() || super.onSupportNavigateUp()
}
