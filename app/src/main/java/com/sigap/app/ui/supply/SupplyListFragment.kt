package com.sigap.app.ui.supply

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.chip.Chip
import com.sigap.app.R
import com.sigap.app.data.model.Category
import com.sigap.app.databinding.FragmentSupplyListBinding
import com.sigap.app.util.DateUtil
import com.sigap.app.util.Prefs
import com.sigap.app.util.ReminderWorker
import com.sigap.app.util.UiState

class SupplyListFragment : Fragment() {

    private var _b: FragmentSupplyListBinding? = null
    private val b get() = _b!!
    private val vm: SupplyViewModel by activityViewModels()
    private lateinit var adapter: SupplyAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentSupplyListBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SupplyAdapter { item ->
            findNavController().navigate(R.id.supplyDetailFragment, bundleOf("itemId" to item.id))
        }
        b.rvSupplies.adapter = adapter

        setupSearch()
        setupChips()

        b.fabAdd.setOnClickListener {
            findNavController().navigate(R.id.supplyFormFragment, bundleOf("itemId" to ""))
        }
        b.btnRetry.setOnClickListener { vm.start() }
        b.btnCheckup.setOnClickListener {
            Prefs.setLastCheckup(requireContext(), System.currentTimeMillis())
            renderCheckup()
            com.google.android.material.snackbar.Snackbar
                .make(b.root, R.string.checkup_done, com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show()
        }
        renderCheckup()

        vm.visible.observe(viewLifecycleOwner) { render(it) }
        vm.readiness.observe(viewLifecycleOwner) { r ->
            b.progressReadiness.setProgressCompat(r.percent, true)
            b.tvReadiness.text = getString(R.string.readiness_format, r.percent)
            b.tvReadinessHint.text =
                if (r.missing.isEmpty()) getString(R.string.readiness_complete)
                else getString(
                    R.string.readiness_missing,
                    r.missing.joinToString(", ") { getString(it.label) }
                )
        }
    }

    private fun setupSearch() {
        b.searchView.setQuery(vm.query.value.orEmpty(), false)
        b.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(q: String?) = false
            override fun onQueryTextChange(newText: String?): Boolean {
                vm.query.value = newText.orEmpty()
                return true
            }
        })
    }

    private fun setupChips() {
        b.chipSort.isChecked = vm.sortByExpiry.value == true
        b.chipSort.setOnCheckedChangeListener { _, checked -> vm.sortByExpiry.value = checked }

        Category.entries.forEach { cat ->
            val chip = layoutInflater.inflate(R.layout.chip_filter, b.chipGroup, false) as Chip
            chip.id = View.generateViewId()
            chip.setText(cat.label)
            chip.tag = cat
            chip.isChecked = vm.category.value == cat
            b.chipGroup.addView(chip)
        }
        b.chipGroup.setOnCheckedStateChangeListener { group, ids ->
            vm.category.value = ids.firstOrNull()?.let { group.findViewById<Chip>(it)?.tag as? Category }
        }
    }

    private fun renderCheckup() {
        val last = Prefs.lastCheckup(requireContext())
        b.tvCheckup.text = if (last == 0L) getString(R.string.checkup_never)
        else getString(R.string.checkup_last, DateUtil.formatLocal(last), ReminderWorker.CHECKUP_DAYS)
    }

    private fun render(state: UiState<List<com.sigap.app.data.model.SupplyItem>>) {
        b.progress.isVisible = state is UiState.Loading
        b.layoutError.isVisible = state is UiState.Error
        b.layoutEmpty.isVisible = false
        b.rvSupplies.isVisible = false
        when (state) {
            is UiState.Error -> b.tvError.setText(state.messageRes)
            is UiState.Success -> {
                adapter.submitList(state.data)
                if (state.data.isEmpty()) {
                    b.layoutEmpty.isVisible = true
                    // Pesan berbeda: tidak ditemukan (sedang mencari) vs. memang belum ada data.
                    b.tvEmpty.setText(if (vm.hasActiveFilter()) R.string.no_results else R.string.empty_supplies)
                } else b.rvSupplies.isVisible = true
            }
            else -> Unit
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
