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
    val addingFriend: Boolean = false,
    val addFriendFailed: Boolean = false,
    val friendAdded: Boolean = false,
    val removingFriend: Boolean = false,
    val removeFriendFailed: Boolean = false,
    val friendRemoved: Boolean = false,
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
        if (_state.value.busy || _state.value.addingFriend || _state.value.removingFriend) return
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

    fun friendChangeHandled() {
        _state.value = _state.value.copy(friendAdded = false, friendRemoved = false)
    }

    fun addFriend() {
        val profile = _state.value.profile ?: return
        if (
            profile.isFriend ||
                _state.value.busy ||
                _state.value.addingFriend ||
                _state.value.removingFriend
        )
            return
        _state.value = _state.value.copy(addingFriend = true, addFriendFailed = false)
        viewModelScope.launch {
            try {
                repository.addFriend(profile.id)
                _state.value =
                    _state.value.copy(profile = profile.copy(isFriend = true), friendAdded = true)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(addFriendFailed = true)
            } finally {
                _state.value = _state.value.copy(addingFriend = false)
            }
        }
    }

    fun removeFriend() {
        val profile = _state.value.profile ?: return
        if (
            !profile.isFriend ||
                _state.value.busy ||
                _state.value.addingFriend ||
                _state.value.removingFriend
        )
            return
        _state.value = _state.value.copy(removingFriend = true, removeFriendFailed = false)
        viewModelScope.launch {
            try {
                repository.removeFriend(profile.id)
                _state.value =
                    _state.value.copy(
                        profile = profile.copy(isFriend = false),
                        friendRemoved = true,
                    )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(removeFriendFailed = true)
            } finally {
                _state.value = _state.value.copy(removingFriend = false)
            }
        }
    }
}
