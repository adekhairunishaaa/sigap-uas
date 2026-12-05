package com.sigap.app.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.sigap.app.R
import com.sigap.app.data.repo.AuthRepository
import com.sigap.app.databinding.FragmentProfileBinding
import com.sigap.app.ui.auth.LoginActivity
import com.sigap.app.util.Prefs
import com.sigap.app.util.ReminderWorker

class ProfileFragment : Fragment() {

    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentProfileBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        val user = FirebaseAuth.getInstance().currentUser
        b.tvName.text = user?.displayName?.ifBlank { null } ?: getString(R.string.dash)
        b.tvEmail.text = user?.email.orEmpty()
        b.tvVersion.text = getString(
            R.string.version_format,
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        )

        b.switchReminder.isChecked = Prefs.remindersEnabled(ctx)
        b.switchReminder.setOnCheckedChangeListener { _, v -> Prefs.setRemindersEnabled(ctx, v) }
        b.btnTestReminder.setOnClickListener {
            ReminderWorker.runNow(ctx)
            Toast.makeText(ctx, R.string.reminder_test_started, Toast.LENGTH_SHORT).show()
        }

        // Tema (mode gelap): sistem / terang / gelap
        val checkedId = when (Prefs.themeMode(ctx)) {
            AppCompatDelegate.MODE_NIGHT_NO -> R.id.btn_theme_light
            AppCompatDelegate.MODE_NIGHT_YES -> R.id.btn_theme_dark
            else -> R.id.btn_theme_system
        }
        b.toggleTheme.check(checkedId)
        b.toggleTheme.addOnButtonCheckedListener { _, id, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val mode = when (id) {
                R.id.btn_theme_light -> AppCompatDelegate.MODE_NIGHT_NO
                R.id.btn_theme_dark -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            Prefs.setThemeMode(ctx, mode)
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        b.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_logout) { _, _ ->
                    AuthRepository().logout()
                    startActivity(
                        Intent(ctx, LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                }
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
