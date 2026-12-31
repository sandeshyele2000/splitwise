package com.sandesh.spliteasy.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.core.invites.InviteLinks
import com.sandesh.spliteasy.data.remote.dto.InvitationDTO
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class SocialState(
    val selected: Set<Long> = emptySet(),
    val addedGroup: Long? = null,
    val friends: List<PublicProfileDTO> = emptyList(),
    val more: Boolean = false,
    val busy: Boolean = false,
    val refreshing: Boolean = false,
    val friendsFailed: Boolean = false,
    val failed: Boolean = false,
    val errorCode: Int? = null,
    val sharing: Boolean = false,
    val group: Long? = null,
    val invitation: InvitationDTO? = null,
    val link: String? = null,
)

@HiltViewModel
class SocialViewModel @Inject constructor(private val repository: SocialRepository) : ViewModel() {
    private val _state = MutableStateFlow(SocialState())
    val state = _state.asStateFlow()
    private var job: Job? = null
    private var friendsVersion = 0
    private var requestedFriendsVersion: Int? = null
    private var friendsLoadPending = false

    fun ensureFriendsLoaded() {
        if (requestedFriendsVersion == friendsVersion) return
        if (_state.value.busy) {
            friendsLoadPending = true
            return
        }
        loadFriends()
    }

    fun friendsChanged() {
        friendsVersion++
        ensureFriendsLoaded()
    }

    fun refreshFriends() = loadFriends(refreshing = true)

    fun loadFriends(more: Boolean = false, refreshing: Boolean = false) {
        if (_state.value.busy || (more && !_state.value.more)) return
        val version = friendsVersion
        request(refreshing = refreshing, friends = true) {
            try {
                val previous = if (more) _state.value.friends else emptyList()
                val page = repository.friends(previous.size)
                _state.update { it.copy(friends = previous + page, more = page.size == 100) }
                if (!more) requestedFriendsVersion = version
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Navigation does not turn a failed initial attempt into a retry loop.
                if (!more) requestedFriendsVersion = version
                throw error
            }
        }
    }

    fun removeFriend(id: Long) =
        request(friends = true) {
            repository.removeFriend(id)
            _state.update {
                it.copy(
                    friends = it.friends.filterNot { friend -> friend.id == id },
                    selected = it.selected - id,
                )
            }
        }

    fun resetSelection() {
        _state.update {
            it.copy(selected = emptySet(), addedGroup = null, failed = false, errorCode = null)
        }
    }

    fun toggle(id: Long) {
        _state.update {
            if (it.busy) it
            else
                it.copy(
                    selected =
                        if (id in it.selected) it.selected - id
                        else if (it.selected.size < 99) it.selected + id else it.selected
                )
        }
    }

    fun addToGroup(id: Long) = request {
        repository.addFriends(id, _state.value.selected.toList())
        _state.update { it.copy(addedGroup = id, selected = emptySet()) }
    }

    fun manage(group: Long?) {
        job?.cancel()
        _state.update {
            it.copy(
                sharing = true,
                group = group,
                invitation = null,
                link = null,
                busy = false,
                failed = false,
            )
        }
        request {
            val invite = repository.invitation(group)
            val saved =
                repository.savedLink(group)?.takeIf { link ->
                    val parsed = InviteLinks.parse(link)
                    invite != null && parsed?.first == invite.kind
                }
            // Validate cached tokens: another device may have replaced the active invitation.
            val valid = saved?.takeIf {
                try {
                    val preview = repository.preview(checkNotNull(InviteLinks.parse(it)).second)
                    preview.ownInvite && preview.groupId == group && preview.kind == invite?.kind
                } catch (error: CancellationException) {
                    throw error
                } catch (error: HttpException) {
                    if (error.code() in listOf(404, 410)) false else throw error
                }
            }
            _state.update { it.copy(invitation = invite, link = valid) }
        }
    }

    fun issue() = request {
        val (invite, link) = repository.issue(_state.value.group)
        _state.update { it.copy(invitation = invite, link = link) }
    }

    fun revoke() = request {
        repository.revoke(_state.value.group)
        _state.update { it.copy(invitation = null, link = null) }
    }

    fun closeSharing() {
        if (!_state.value.busy) _state.update { it.copy(sharing = false) }
    }

    private fun request(
        refreshing: Boolean = false,
        friends: Boolean = false,
        action: suspend () -> Unit,
    ) {
        if (_state.value.busy) return
        _state.update {
            if (friends) it.copy(busy = true, refreshing = refreshing, friendsFailed = false)
            else it.copy(busy = true, failed = false, errorCode = null)
        }
        job = viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update {
                    if (friends) it.copy(friendsFailed = true)
                    else it.copy(failed = true, errorCode = (error as? HttpException)?.code())
                }
            } finally {
                if (isActive) {
                    _state.update { it.copy(busy = false, refreshing = false) }
                    if (
                        friendsLoadPending ||
                            (requestedFriendsVersion != null &&
                                requestedFriendsVersion != friendsVersion)
                    ) {
                        friendsLoadPending = false
                        ensureFriendsLoaded()
                    }
                }
            }
        }
    }
}
