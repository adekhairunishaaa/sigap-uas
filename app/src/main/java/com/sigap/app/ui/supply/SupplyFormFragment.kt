package com.sigap.app.ui.supply

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.navigation.fragment.findNavController
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.textfield.TextInputLayout
import com.sigap.app.R
import com.sigap.app.data.model.Category
import com.sigap.app.data.model.SupplyItem
import com.sigap.app.databinding.FragmentSupplyFormBinding
import com.sigap.app.util.DateUtil

/** Menyimpan pilihan form agar tidak hilang saat layar diputar. */
class SupplyFormState : ViewModel() {
    var category: Category? = null
    var expiry: Long = 0L
    var prefilled = false
}

/** Form tambah & edit (mode edit jika itemId tidak kosong). */
class SupplyFormFragment : Fragment() {

    private var _b: FragmentSupplyFormBinding? = null
    private val b get() = _b!!
    private val vm: SupplyViewModel by activityViewModels()
    private val state: SupplyFormState by viewModels()
    private val itemId: String get() = requireArguments().getString("itemId").orEmpty()
    private val isEdit get() = itemId.isNotEmpty()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentSupplyFormBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as AppCompatActivity).supportActionBar?.setTitle(
            if (isEdit) R.string.title_edit else R.string.title_add
        )

        val labels = Category.entries.map { getString(it.label) }
        b.actvCategory.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, labels))
        b.actvCategory.setOnItemClickListener { _, _, pos, _ -> state.category = Category.entries[pos] }

        if (isEdit && !state.prefilled) {
            vm.find(itemId)?.let { prefill(it) }
            state.prefilled = true
        }
        renderState()

        b.etExpiry.setOnClickListener { pickDate() }
        b.tilExpiry.setEndIconOnClickListener { pickDate() }
        b.btnClearDate.setOnClickListener { state.expiry = 0L; renderState() }
        b.btnSave.setOnClickListener { save() }
    }

    private fun prefill(item: SupplyItem) {
        b.etName.setText(item.name)
        b.etQty.setText(item.quantity.toString())
        b.etUnit.setText(item.unit)
        b.etLocation.setText(item.location)
        b.etNotes.setText(item.notes)
        state.category = Category.fromKey(item.category)
        state.expiry = item.expiryDate
    }

    private fun renderState() {
        state.category?.let { b.actvCategory.setText(getString(it.label), false) }
        b.etExpiry.setText(if (state.expiry == 0L) "" else DateUtil.format(state.expiry))
    }

    private fun pickDate() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.field_expiry)
            .setSelection(if (state.expiry == 0L) MaterialDatePicker.todayInUtcMilliseconds() else state.expiry)
            .build()
        picker.addOnPositiveButtonClickListener { state.expiry = it; renderState() }
        picker.show(childFragmentManager, "date")
    }

    private fun TextInputLayout.fail(msg: Int): Boolean { error = getString(msg); return false }

    private fun save() {
        listOf(b.tilName, b.tilCategory, b.tilQty, b.tilUnit, b.tilLocation).forEach { it.error = null }
        val name = b.etName.text.toString().trim()
        val unit = b.etUnit.text.toString().trim()
        val location = b.etLocation.text.toString().trim()
        val qty = b.etQty.text.toString().trim().toIntOrNull()

        var ok = true
        if (name.isEmpty()) ok = b.tilName.fail(R.string.val_required)
        if (state.category == null) ok = b.tilCategory.fail(R.string.val_category)
        if (qty == null || qty < 1 || qty > 9999) ok = b.tilQty.fail(R.string.val_quantity)
        if (unit.isEmpty()) ok = b.tilUnit.fail(R.string.val_required)
        if (location.isEmpty()) ok = b.tilLocation.fail(R.string.val_required)
        if (!ok) return

        val old = if (isEdit) vm.find(itemId) else null
        vm.save(
            SupplyItem(
                id = itemId,
                name = name,
                category = state.category!!.name,
                quantity = qty!!,
                unit = unit,
                expiryDate = state.expiry,
                location = location,
                notes = b.etNotes.text.toString().trim(),
                createdAt = old?.createdAt ?: 0L
            )
        )
        findNavController().popBackStack()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
