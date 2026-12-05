package com.sigap.app.ui.quake

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sigap.app.data.model.Quake
import com.sigap.app.data.repo.QuakeRepository
import com.sigap.app.util.UiState
import com.sigap.app.util.toMessageRes
import kotlinx.coroutines.launch

class QuakeViewModel : ViewModel() {
    enum class Mode { FELT, RECENT }

    private val repo = QuakeRepository()

    private val _mode = MutableLiveData(Mode.FELT)
    val mode: LiveData<Mode> = _mode

    private val _state = MutableLiveData<UiState<List<Quake>>>(UiState.Loading)
    val state: LiveData<UiState<List<Quake>>> = _state

    init { load() }

    fun setMode(m: Mode) {
        if (_mode.value != m) { _mode.value = m; load() }
    }

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val list = if (_mode.value == Mode.FELT) repo.felt() else repo.recent()
                UiState.Success(list)
            } catch (e: Exception) {
                UiState.Error(e.toMessageRes())
            }
        }
    }
}
