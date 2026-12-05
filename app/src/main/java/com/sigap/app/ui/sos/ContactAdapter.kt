package com.sigap.app.ui.sos

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sigap.app.R
import com.sigap.app.data.model.Contact
import com.sigap.app.databinding.ItemContactBinding

class ContactAdapter(
    private val onEdit: (Contact) -> Unit,
    private val onCall: (Contact) -> Unit
) : ListAdapter<Contact, ContactAdapter.VH>(Diff) {

    inner class VH(val b: ItemContactBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemContactBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val c = getItem(position)
        h.b.tvName.text = c.name
        h.b.tvPhone.text =
            if (c.relation.isBlank()) c.phone
            else h.itemView.context.getString(R.string.contact_sub, c.relation, c.phone)
        h.itemView.setOnClickListener { onEdit(c) }
        h.b.btnCall.setOnClickListener { onCall(c) }
    }

    private object Diff : DiffUtil.ItemCallback<Contact>() {
        override fun areItemsTheSame(a: Contact, b: Contact) = a.id == b.id
        override fun areContentsTheSame(a: Contact, b: Contact) = a == b
    }
}
