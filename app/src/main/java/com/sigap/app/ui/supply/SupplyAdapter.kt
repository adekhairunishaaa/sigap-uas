package com.sigap.app.ui.supply

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sigap.app.R
import com.sigap.app.data.model.Category
import com.sigap.app.data.model.SupplyItem
import com.sigap.app.databinding.ItemSupplyBinding
import com.sigap.app.util.DateUtil
import com.sigap.app.util.ExpiryStatus

class SupplyAdapter(private val onClick: (SupplyItem) -> Unit) :
    ListAdapter<SupplyItem, SupplyAdapter.VH>(Diff) {

    inner class VH(val b: ItemSupplyBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemSupplyBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val item = getItem(position)
        val ctx = h.itemView.context
        h.b.tvName.text = item.name
        h.b.tvCategory.setText(Category.fromKey(item.category).label)
        h.b.tvQty.text = ctx.getString(R.string.qty_format, item.quantity, item.unit)
        h.b.tvLocation.text = item.location
        val (iconRes, tintRes) = when (Category.fromKey(item.category)) {
            Category.FOOD ->
                if (Regex("""\b(air|minum|minuman|galon|mineral|water|susu|teh|kopi|jus|sirup|sari)\b""", RegexOption.IGNORE_CASE).containsMatchIn(item.name))
                    R.drawable.ic_cat_water to R.color.cat_water
                else R.drawable.ic_cat_food to R.color.cat_food
            Category.MEDICAL -> R.drawable.ic_cat_medical to R.color.cat_medical
            Category.POWER -> R.drawable.ic_cat_power to R.color.cat_power
            Category.DOCS -> R.drawable.ic_cat_docs to R.color.cat_docs
            Category.CLOTHING -> R.drawable.ic_cat_clothing to R.color.cat_clothing
            Category.OTHER -> R.drawable.ic_cat_other to R.color.cat_other
        }
        h.b.ivCategory.setImageResource(iconRes)
        h.b.ivCategory.imageTintList =
            android.content.res.ColorStateList.valueOf(ContextCompat.getColor(ctx, tintRes))
        bindExpiry(h, item)
        h.itemView.setOnClickListener { onClick(item) }
    }

    private fun bindExpiry(h: VH, item: SupplyItem) {
        val ctx = h.itemView.context
        val (textRes, colorRes) = when (DateUtil.status(item.expiryDate)) {
            ExpiryStatus.NONE -> R.string.expiry_none to R.color.status_neutral
            ExpiryStatus.EXPIRED -> R.string.expiry_expired to R.color.status_bad
            ExpiryStatus.SOON -> R.string.expiry_soon to R.color.status_warn
            ExpiryStatus.OK -> R.string.expiry_ok to R.color.status_ok
        }
        h.b.chipExpiry.text = if (item.expiryDate == 0L) ctx.getString(textRes)
        else ctx.getString(textRes) + " · " + DateUtil.format(item.expiryDate)
        h.b.chipExpiry.chipBackgroundColor =
            android.content.res.ColorStateList.valueOf(ContextCompat.getColor(ctx, colorRes))
    }

    private object Diff : DiffUtil.ItemCallback<SupplyItem>() {
        override fun areItemsTheSame(a: SupplyItem, b: SupplyItem) = a.id == b.id
        override fun areContentsTheSame(a: SupplyItem, b: SupplyItem) = a == b
    }
}
