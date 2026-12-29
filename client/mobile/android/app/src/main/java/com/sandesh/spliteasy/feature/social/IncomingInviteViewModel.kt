package com.sandesh.spliteasy.feature.social

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.core.invites.InviteLinks
import com.sandesh.spliteasy.data.remote.dto.InvitePreviewDTO
import com.sandesh.spliteasy.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class IncomingInviteState(
    val link: String? = null,
    val preview: InvitePreviewDTO? = null,
    val busy: Boolean = false,
    val error: Int? = null,
    val accepted: InvitePreviewDTO? = null,
    val acceptedForUser: Long? = null,
)

@HiltViewModel
class IncomingInviteViewModel
@Inject
constructor(
    private val repository: SocialRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(IncomingInviteState(link = saved["pendingInvite"]))
    val state = _state.asStateFlow()
    private var job: Job? = null
    private var activeUser: Long? = null

    fun sessionChanged(user: Long?) {
        if (activeUser == user) return
        activeUser = user
        job?.cancel()
        _state.update { it.copy(busy = false, accepted = null, acceptedForUser = null) }
        _state.value.link?.let(::receive)
    }

    init {
        _state.value.link?.let(::receive)
    }

    fun receive(link: String) {
        job?.cancel()
        saved["pendingInvite"] = link
        _state.value = IncomingInviteState(link = link)
        val parsed = InviteLinks.parse(link)
        if (parsed == null) {
            _state.update { it.copy(error = 400) }
            return
        }
        _state.update { it.copy(busy = true) }
        job = viewModelScope.launch {
            try {
                val preview = repository.preview(parsed.second)
                currentCoroutineContext().ensureActive()
                check(preview.kind == parsed.first)
                _state.update { it.copy(preview = preview) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = (error as? HttpException)?.code() ?: 0) }
            } finally {
                if (isActive) _state.update { it.copy(busy = false) }
            }
        }
    }

    fun accept() {
        val user = activeUser ?: return
        val current = _state.value
        if (current.busy || current.preview == null || current.accepted != null) return
        val parsed = current.link?.let(InviteLinks::parse) ?: return
        _state.update { it.copy(busy = true, error = null) }
        job = viewModelScope.launch {
            try {
                val result = repository.accept(parsed.second)
                currentCoroutineContext().ensureActive()
                saved["pendingInvite"] = null
                if (user == activeUser)
                    _state.update { it.copy(accepted = result, acceptedForUser = user) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = (error as? HttpException)?.code() ?: 0) }
            } finally {
                if (isActive) _state.update { it.copy(busy = false) }
            }
        }
    }

    fun dismiss() {
        job?.cancel()
        saved["pendingInvite"] = null
        _state.value = IncomingInviteState()
    }

    fun retry() {
        _state.value.link?.let(::receive)
    }
}
