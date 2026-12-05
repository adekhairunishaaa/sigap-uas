package com.sigap.app.ui.supply

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.sigap.app.R
import com.sigap.app.data.model.Category
import com.sigap.app.data.model.SupplyItem
import com.sigap.app.databinding.FragmentSupplyDetailBinding
import com.sigap.app.util.DateUtil
import com.sigap.app.util.ExpiryStatus
import com.sigap.app.util.UiState

class SupplyDetailFragment : Fragment() {

    private var _b: FragmentSupplyDetailBinding? = null
    private val b get() = _b!!
    private val vm: SupplyViewModel by activityViewModels()
    private val itemId: String get() = requireArguments().getString("itemId").orEmpty()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentSupplyDetailBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnEdit.setOnClickListener {
            findNavController().navigate(R.id.supplyFormFragment, bundleOf("itemId" to itemId))
        }
        b.btnDelete.setOnClickListener { vm.find(itemId)?.let { confirmDelete(it) } }

        vm.allItems.observe(viewLifecycleOwner) { state ->
            b.progress.isVisible = state is UiState.Loading
            b.content.isVisible = false
            if (state is UiState.Success) {
                val item = state.data.firstOrNull { it.id == itemId }
                if (item == null) findNavController().popBackStack() // item sudah dihapus
                else { bind(item); b.content.isVisible = true }
            }
        }
    }

    private fun bind(item: SupplyItem) {
        b.tvName.text = item.name
        b.tvCategory.setText(Category.fromKey(item.category).label)
        b.tvQty.text = getString(R.string.qty_format, item.quantity, item.unit)
        b.tvLocation.text = item.location
        b.tvNotes.text = item.notes.ifBlank { getString(R.string.dash) }
        b.tvAdded.text = if (item.createdAt == 0L) getString(R.string.dash) else DateUtil.formatLocal(item.createdAt)

        val status = DateUtil.status(item.expiryDate)
        b.tvExpiry.text = when (status) {
            ExpiryStatus.NONE -> getString(R.string.expiry_none)
            ExpiryStatus.EXPIRED -> getString(
                R.string.expiry_detail_expired, DateUtil.format(item.expiryDate), -DateUtil.daysLeft(item.expiryDate)
            )
            else -> getString(
                R.string.expiry_detail_left, DateUtil.format(item.expiryDate), DateUtil.daysLeft(item.expiryDate)
            )
        }
    }

    private fun confirmDelete(item: SupplyItem) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, item.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                vm.delete(item.id)
                findNavController().popBackStack()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
