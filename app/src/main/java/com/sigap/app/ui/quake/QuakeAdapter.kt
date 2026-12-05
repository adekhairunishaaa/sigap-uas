package com.sigap.app.ui.quake

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sigap.app.R
import com.sigap.app.data.model.Quake
import com.sigap.app.databinding.ItemQuakeBinding

class QuakeAdapter(private val onClick: (Quake) -> Unit) :
    ListAdapter<Quake, QuakeAdapter.VH>(Diff) {

    inner class VH(val b: ItemQuakeBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemQuakeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val q = getItem(position)
        val ctx = h.itemView.context
        h.b.tvMag.text = q.magnitude ?: "-"
        val color = when {
            q.magValue >= 5.0 -> R.color.status_bad
            q.magValue >= 4.0 -> R.color.status_warn
            else -> R.color.status_ok
        }
        val bg = DrawableCompat.wrap(h.b.tvMag.background.mutate())
        DrawableCompat.setTint(bg, ContextCompat.getColor(ctx, color))
        h.b.tvMag.background = bg
        h.b.tvRegion.text = q.region ?: "-"
        h.b.tvTime.text = ctx.getString(R.string.quake_time, q.date ?: "-", q.time ?: "-")
        h.b.tvDepth.text = ctx.getString(R.string.quake_depth, q.depth ?: "-")
        h.itemView.setOnClickListener { onClick(q) }
    }

    private object Diff : DiffUtil.ItemCallback<Quake>() {
        override fun areItemsTheSame(a: Quake, b: Quake) = a.date == b.date && a.time == b.time && a.coordinates == b.coordinates
        override fun areContentsTheSame(a: Quake, b: Quake) = a == b
    }
}
