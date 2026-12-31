package com.sandesh.spliteasy.feature.guidance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.repository.FirstUseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FirstUseState(
    val owner: Long? = null,
    val ready: Boolean = false,
    val completed: Set<FirstUseGuide> = emptySet(),
) {
    fun shouldShow(guide: FirstUseGuide): Boolean = ready && guide !in completed
}

@HiltViewModel
class FirstUseViewModel @Inject constructor(private val repository: FirstUseRepository) :
    ViewModel() {
    private val _state = MutableStateFlow(FirstUseState())
    val state = _state.asStateFlow()
    private var loading: Job? = null

    fun load(owner: Long) {
        if (_state.value.owner == owner) return
        loading?.cancel()
        _state.value = FirstUseState(owner = owner)
        loading = viewModelScope.launch {
            try {
                val saved = repository.completed(owner)
                val completed = FirstUseGuide.entries.filter { it.id in saved }
                _state.value = FirstUseState(owner, ready = true, completed = completed.toSet())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Progress is optional. A failed local read must not interrupt the app or replay
                // tips.
            }
        }
    }

    fun dismiss(guide: FirstUseGuide) {
        val current = _state.value
        val owner = current.owner ?: return
        if (!current.shouldShow(guide)) return
        _state.update { it.copy(completed = it.completed + guide) }
        // Enter the durable save before session disposal can cancel this ViewModel.
        // The captured owner keeps an account switch from attributing progress to another user.
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                withContext(NonCancellable) { repository.complete(owner, guide.id) }
                repository.completed(owner)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Keep it dismissed for this session even if the device cannot save progress.
            }
        }
    }
}
