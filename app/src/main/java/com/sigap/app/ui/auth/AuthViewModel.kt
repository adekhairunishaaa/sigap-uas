package com.sigap.app.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sigap.app.R
import com.sigap.app.data.repo.AuthRepository
import com.sigap.app.util.Event
import com.sigap.app.util.UiState
import com.sigap.app.util.toMessageRes
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    private val repo = AuthRepository()

    private val _state = MutableLiveData<UiState<Unit>?>(null)
    val state: LiveData<UiState<Unit>?> = _state

    private val _info = MutableLiveData<Event<Int>>()
    val info: LiveData<Event<Int>> = _info

    /** Mode layar (login/daftar) disimpan di ViewModel agar selamat dari rotasi. */
    var isRegister = false

    fun login(email: String, password: String) = execute {
        repo.login(email, password)
    }

    fun register(name: String, email: String, password: String) = execute {
        repo.register(name, email, password)
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            try {
                repo.resetPassword(email)
                _info.value = Event(R.string.reset_sent)
            } catch (e: Exception) {
                _info.value = Event(e.toMessageRes())
            }
        }
    }

    private fun execute(block: suspend () -> Unit) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = try {
                block()
                UiState.Success(Unit)
            } catch (e: Exception) {
                UiState.Error(e.toMessageRes())
            }
        }
    }
}
