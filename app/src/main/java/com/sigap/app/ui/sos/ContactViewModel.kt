package com.sigap.app.ui.sos

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.sigap.app.R
import com.sigap.app.data.model.Contact
import com.sigap.app.data.repo.ContactRepository
import com.sigap.app.util.Event
import com.sigap.app.util.UiState
import com.sigap.app.util.toMessageRes
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ContactViewModel : ViewModel() {
    private val uid = FirebaseAuth.getInstance().currentUser?.uid
    private val repo = uid?.let { ContactRepository(it) }
    private var job: Job? = null

    private val _contacts = MutableLiveData<UiState<List<Contact>>>(UiState.Loading)
    val contacts: LiveData<UiState<List<Contact>>> = _contacts

    val message = MutableLiveData<Event<Int>>()

    init { start() }

    fun start() {
        val r = repo
        if (r == null) { _contacts.value = UiState.Error(R.string.err_session); return }
        _contacts.value = UiState.Loading
        job?.cancel()
        job = viewModelScope.launch {
            r.observe()
                .catch { _contacts.value = UiState.Error(it.toMessageRes()) }
                .collect { _contacts.value = UiState.Success(it) }
        }
    }

    fun current(): List<Contact> = (_contacts.value as? UiState.Success)?.data.orEmpty()

    fun save(c: Contact) {
        repo?.save(c)?.addOnFailureListener { message.postValue(Event(it.toMessageRes())) }
    }

    fun delete(id: String) {
        repo?.delete(id)?.addOnFailureListener { message.postValue(Event(it.toMessageRes())) }
    }
}
