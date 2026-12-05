package com.sigap.app.ui.sos

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.sigap.app.R
import com.sigap.app.data.model.Contact
import com.sigap.app.databinding.DialogContactBinding
import com.sigap.app.databinding.FragmentSosBinding
import com.sigap.app.util.Prefs
import com.sigap.app.util.UiState
import com.sigap.app.util.Validators
import kotlin.math.sqrt

/**
 * Layar SOS: kirim lokasi GPS ke kontak darurat, nomor darurat, kelola kontak,
 * dan deteksi guncangan kuat (akselerometer) untuk cek keselamatan.
 */
class SosFragment : Fragment(), SensorEventListener {

    private var _b: FragmentSosBinding? = null
    private val b get() = _b!!
    private val vm: ContactViewModel by viewModels()
    private lateinit var adapter: ContactAdapter

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastShakeAt = 0L
    private var cts: CancellationTokenSource? = null

    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (!granted) toast(R.string.sos_permission_denied)
            // Izin ditolak pun SOS tetap bisa dikirim, hanya tanpa lokasi.
            if (granted) fetchLocationAndShare() else shareSos(null)
        }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentSosBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        adapter = ContactAdapter(onEdit = { showContactDialog(it) }, onCall = { dial(it.phone) })
        b.rvContacts.adapter = adapter

        b.btnSos.setOnClickListener { onSosClicked() }
        b.btnAddContact.setOnClickListener { showContactDialog(null) }
        b.btnRetry.setOnClickListener { vm.start() }

        // Nomor darurat: tombol cepat untuk menelepon (ACTION_DIAL, tanpa izin)
        for (i in 0 until b.chipsEmergency.childCount) {
            val chip = b.chipsEmergency.getChildAt(i) as Chip
            chip.setOnClickListener { dial(chip.tag.toString()) }
        }

        b.switchShake.isEnabled = accelerometer != null
        if (accelerometer == null) b.tvShakeInfo.setText(R.string.shake_unavailable)
        b.switchShake.isChecked = accelerometer != null && Prefs.shakeEnabled(requireContext())
        b.switchShake.setOnCheckedChangeListener { _, checked ->
            Prefs.setShakeEnabled(requireContext(), checked)
            updateSensor()
        }

        vm.contacts.observe(viewLifecycleOwner) { s ->
            b.progressContacts.isVisible = s is UiState.Loading
            b.layoutContactError.isVisible = s is UiState.Error
            b.tvNoContacts.isVisible = s is UiState.Success && s.data.isEmpty()
            when (s) {
                is UiState.Error -> b.tvContactError.setText(s.messageRes)
                is UiState.Success -> adapter.submitList(s.data)
                else -> Unit
            }
        }
        vm.message.observe(viewLifecycleOwner) { e ->
            e.getIfNotHandled()?.let { toast(it) }
        }
    }

    // ---------- SOS ----------
    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun onSosClicked() {
        if (hasLocationPermission()) fetchLocationAndShare()
        else locationPermission.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    @SuppressLint("MissingPermission")
    private fun fetchLocationAndShare() {
        setSosLoading(true)
        val source = CancellationTokenSource().also { cts = it }
        LocationServices.getFusedLocationProviderClient(requireContext())
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, source.token)
            .addOnSuccessListener { loc -> if (_b != null) { setSosLoading(false); shareSos(loc) } }
            .addOnFailureListener { if (_b != null) { setSosLoading(false); shareSos(null) } }
    }

    private fun setSosLoading(loading: Boolean) {
        b.btnSos.isEnabled = !loading
        b.progressSos.isVisible = loading
    }

    private fun shareSos(loc: Location?) {
        if (_b == null) return
        val name = FirebaseAuth.getInstance().currentUser?.displayName.orEmpty()
        val msg = if (loc != null)
            getString(R.string.sos_message_loc, name, "https://maps.google.com/?q=${loc.latitude},${loc.longitude}")
        else {
            toast(R.string.sos_no_location)
            getString(R.string.sos_message_noloc, name)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.sos_send_title)
            .setItems(arrayOf(getString(R.string.sos_via_sms), getString(R.string.sos_via_share))) { _, which ->
                if (which == 0) sendSms(msg) else shareText(msg)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun sendSms(msg: String) {
        val numbers = vm.current().joinToString(";") { Validators.normalizePhone(it.phone) }
        if (numbers.isEmpty()) { toast(R.string.sos_no_contacts); return }
        safeStart(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$numbers")).putExtra("sms_body", msg))
    }

    private fun shareText(msg: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, msg)
        safeStart(Intent.createChooser(send, getString(R.string.sos_send_title)))
    }

    private fun dial(number: String) =
        safeStart(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Validators.normalizePhone(number))))

    private fun safeStart(intent: Intent) {
        try { startActivity(intent) } catch (e: ActivityNotFoundException) { toast(R.string.err_no_app) }
    }

    // ---------- Kontak darurat (CRUD) ----------
    private fun showContactDialog(existing: Contact?) {
        val d = DialogContactBinding.inflate(layoutInflater)
        existing?.let {
            d.etName.setText(it.name); d.etPhone.setText(it.phone); d.etRelation.setText(it.relation)
        }
        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) R.string.contact_add else R.string.contact_edit)
            .setView(d.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null) // di-override agar dialog tidak menutup jika tidak valid
        if (existing != null) builder.setNeutralButton(R.string.delete, null)
        val dialog = builder.create()
        dialog.setOnShowListener {
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                d.tilName.error = null; d.tilPhone.error = null
                val name = d.etName.text.toString().trim()
                val phone = d.etPhone.text.toString().trim()
                var ok = true
                if (name.isEmpty()) { d.tilName.error = getString(R.string.val_required); ok = false }
                if (!Validators.isPhone(phone)) { d.tilPhone.error = getString(R.string.val_phone); ok = false }
                if (ok) {
                    vm.save(Contact(existing?.id.orEmpty(), name, Validators.normalizePhone(phone),
                        d.etRelation.text.toString().trim()))
                    dialog.dismiss()
                }
            }
            dialog.getButton(android.content.DialogInterface.BUTTON_NEUTRAL)?.setOnClickListener {
                dialog.dismiss(); confirmDelete(existing!!)
            }
        }
        dialog.show()
    }

    private fun confirmDelete(c: Contact) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, c.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> vm.delete(c.id) }
            .show()
    }

    // ---------- Sensor guncangan ----------
    private fun updateSensor() {
        sensorManager?.unregisterListener(this)
        if (b.switchShake.isChecked) {
            accelerometer?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        }
    }

    override fun onResume() { super.onResume(); updateSensor() }
    override fun onPause() { super.onPause(); sensorManager?.unregisterListener(this) }

    override fun onSensorChanged(e: SensorEvent) {
        val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
        val now = SystemClock.elapsedRealtime()
        if (g > SHAKE_THRESHOLD && now - lastShakeAt > SHAKE_COOLDOWN_MS && _b != null) {
            lastShakeAt = now
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.shake_title)
                .setMessage(R.string.shake_message)
                .setNegativeButton(R.string.shake_safe, null)
                .setPositiveButton(R.string.shake_sos) { _, _ -> onSosClicked() }
                .show()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun toast(res: Int) = Toast.makeText(requireContext(), res, Toast.LENGTH_LONG).show()

    override fun onDestroyView() {
        super.onDestroyView()
        cts?.cancel()
        _b = null
    }

    companion object {
        private const val SHAKE_THRESHOLD = 25f      // m/s² (gravitasi ≈ 9,8) → guncangan kuat
        private const val SHAKE_COOLDOWN_MS = 15_000L
    }
}
