package com.sigap.app.ui.quake

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.sigap.app.R
import com.sigap.app.data.model.Quake
import com.sigap.app.databinding.FragmentQuakeBinding
import com.sigap.app.util.UiState

class QuakeFragment : Fragment() {

    private var _b: FragmentQuakeBinding? = null
    private val b get() = _b!!
    private val vm: QuakeViewModel by viewModels()
    private lateinit var adapter: QuakeAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentQuakeBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = QuakeAdapter { showDetail(it) }
        b.rvQuakes.adapter = adapter

        b.chipFelt.isChecked = vm.mode.value == QuakeViewModel.Mode.FELT
        b.chipRecent.isChecked = vm.mode.value == QuakeViewModel.Mode.RECENT
        b.chipGroup.setOnCheckedStateChangeListener { _, ids ->
            when (ids.firstOrNull()) {
                R.id.chip_felt -> vm.setMode(QuakeViewModel.Mode.FELT)
                R.id.chip_recent -> vm.setMode(QuakeViewModel.Mode.RECENT)
            }
        }
        b.swipe.setOnRefreshListener { vm.load() }
        b.btnRetry.setOnClickListener { vm.load() }

        vm.state.observe(viewLifecycleOwner) { s ->
            if (s !is UiState.Loading) b.swipe.isRefreshing = false
            b.progress.isVisible = s is UiState.Loading && !b.swipe.isRefreshing
            b.layoutError.isVisible = s is UiState.Error
            b.layoutEmpty.isVisible = s is UiState.Success && s.data.isEmpty()
            b.rvQuakes.isVisible = s is UiState.Success && s.data.isNotEmpty()
            when (s) {
                is UiState.Error -> b.tvError.setText(s.messageRes)
                is UiState.Success -> adapter.submitList(s.data)
                else -> Unit
            }
        }
    }

    private fun showDetail(q: Quake) {
        val msg = buildString {
            appendLine(getString(R.string.quake_time, q.date ?: "-", q.time ?: "-"))
            appendLine(getString(R.string.quake_mag_full, q.magnitude ?: "-"))
            appendLine(getString(R.string.quake_depth, q.depth ?: "-"))
            appendLine(getString(R.string.quake_coord, q.coordinates ?: "-"))
            q.potential?.let { appendLine("\n$it") }
            q.felt?.let { appendLine("\n" + getString(R.string.quake_felt, it)) }
        }
        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(q.region ?: getString(R.string.nav_quake))
            .setMessage(msg.trim())
            .setNegativeButton(R.string.close, null)
        q.latLon?.let { (lat, lon) ->
            builder.setPositiveButton(R.string.open_map) { _, _ -> openMap(lat, lon, q.region.orEmpty()) }
        }
        builder.show()
    }

    private fun openMap(lat: Double, lon: Double, label: String) {
        val geo = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(label)})")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, geo))
        } catch (e: ActivityNotFoundException) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$lat,$lon")))
            } catch (e2: ActivityNotFoundException) {
                Toast.makeText(requireContext(), R.string.err_no_app, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
