package com.sigap.app.ui.supply

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.sigap.app.R
import com.sigap.app.data.model.Category
import com.sigap.app.data.model.Readiness
import com.sigap.app.data.model.SupplyItem
import com.sigap.app.data.repo.SupplyRepository
import com.sigap.app.util.DateUtil
import com.sigap.app.util.Event
import com.sigap.app.util.ExpiryStatus
import com.sigap.app.util.UiState
import com.sigap.app.util.toMessageRes
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** ViewModel bersama (activity-scoped) untuk daftar, detail, dan form perlengkapan. */
class SupplyViewModel : ViewModel() {

    private val uid = FirebaseAuth.getInstance().currentUser?.uid
    private val repo = uid?.let { SupplyRepository(it) }
    private var job: Job? = null

    private val _all = MutableLiveData<UiState<List<SupplyItem>>>(UiState.Loading)
    val allItems: LiveData<UiState<List<SupplyItem>>> = _all

    // Input pencarian & filter
    val query = MutableLiveData("")
    val category = MutableLiveData<Category?>(null)
    val sortByExpiry = MutableLiveData(false)

    /** Daftar yang sudah dicari/difilter/diurutkan. */
    val visible = MediatorLiveData<UiState<List<SupplyItem>>>()
    val readiness = MediatorLiveData<Readiness>()
    val message = MutableLiveData<Event<Int>>()

    init {
        visible.addSource(_all) { recompute() }
        visible.addSource(query) { recompute() }
        visible.addSource(category) { recompute() }
        visible.addSource(sortByExpiry) { recompute() }
        readiness.addSource(_all) { s ->
            if (s is UiState.Success) readiness.value = computeReadiness(s.data)
        }
        start()
    }

    fun start() {
        val r = repo
        if (r == null) { _all.value = UiState.Error(R.string.err_session); return }
        _all.value = UiState.Loading
        job?.cancel()
        job = viewModelScope.launch {
            r.observe()
                .catch { _all.value = UiState.Error(it.toMessageRes()) }
                .collect { _all.value = UiState.Success(it) }
        }
    }

    private fun recompute() {
        val state = _all.value ?: return
        visible.value = if (state is UiState.Success) {
            var list = state.data
            val q = query.value.orEmpty().trim()
            if (q.isNotEmpty()) {
                list = list.filter { it.name.contains(q, true) || it.location.contains(q, true) }
            }
            category.value?.let { c -> list = list.filter { it.category == c.name } }
            if (sortByExpiry.value == true) {
                list = list.sortedBy { if (it.expiryDate == 0L) Long.MAX_VALUE else it.expiryDate }
            }
            UiState.Success(list)
        } else state
    }

    private fun computeReadiness(items: List<SupplyItem>): Readiness {
        val ok = items.filter {
            it.quantity > 0 && DateUtil.status(it.expiryDate) != ExpiryStatus.EXPIRED
        }.map { Category.fromKey(it.category) }.toSet()
        val core = Category.core
        val missing = core.filter { it !in ok }
        return Readiness(core.size - missing.size, core.size, missing)
    }

    fun find(id: String): SupplyItem? = (_all.value as? UiState.Success)?.data?.firstOrNull { it.id == id }

    fun hasActiveFilter() = !query.value.isNullOrBlank() || category.value != null

    fun save(item: SupplyItem) {
        repo?.save(item)?.addOnFailureListener { message.postValue(Event(it.toMessageRes())) }
    }

    fun delete(id: String) {
        repo?.delete(id)?.addOnFailureListener { message.postValue(Event(it.toMessageRes())) }
    }
}
