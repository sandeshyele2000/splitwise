package com.sandesh.spliteasy.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileState(
    val profile: PublicProfileDTO? = null,
    val busy: Boolean = false,
    val failed: Boolean = false,
    val refreshing: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(private val repository: SocialRepository) : ViewModel() {
    private val _state = MutableStateFlow(ProfileState())
    val state = _state.asStateFlow()
    private var requestedProfile: Long? = null

    fun ensureLoaded(id: Long) {
        if (requestedProfile != id) load(id, refreshing = false)
    }

    fun load(id: Long, refreshing: Boolean = true) {
        if (_state.value.busy) return
        requestedProfile = id
        _state.value = _state.value.copy(busy = true, failed = false, refreshing = refreshing)
        viewModelScope.launch {
            try {
                _state.value = ProfileState(profile = repository.profile(id))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(failed = true)
            } finally {
                _state.value = _state.value.copy(busy = false, refreshing = false)
            }
        }
    }
}
