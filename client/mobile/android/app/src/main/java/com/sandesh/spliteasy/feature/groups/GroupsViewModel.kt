package com.sandesh.spliteasy.feature.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.GroupsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class GroupsUiState(
    val groups: List<GroupDTO> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasError: Boolean = false,
    val loadMoreFailed: Boolean = false,
    val canLoadMore: Boolean = false,
    val createdGroup: GroupDTO? = null,
    val isRefreshing: Boolean = false,
)

@HiltViewModel
class GroupsViewModel @Inject constructor(private val groupsRepository: GroupsRepository) :
    ViewModel() {
    private val _uiState = MutableStateFlow(GroupsUiState())
    val uiState = _uiState.asStateFlow()

    private var request: Job? = null
    private var loadedGroups = emptyList<GroupDTO>()
    // The API pages oldest first. Keep new groups visible without changing server offsets.
    private val recentGroups = linkedMapOf<Long, GroupDTO>()
    private var nextOffset = 0
    private var dataGeneration = 0
    private var hasLoaded = false

    suspend fun poll(): Boolean {
        val current = _uiState.value
        if (!hasLoaded || current.isLoading || current.isLoadingMore) return true
        val generation = dataGeneration
        return try {
            val page = groupsRepository.getLoadedGroups(nextOffset)
            val recentIds = recentGroups.keys.toList()
            val recent = readRecentGroups(page, recentIds)
            currentCoroutineContext().ensureActive()
            if (generation == dataGeneration) {
                loadedGroups = page
                nextOffset = page.size
                recentIds.forEach { recentGroups.remove(it) }
                recent.forEach { recentGroups[it.id] = it }
                _uiState.update {
                    it.copy(
                        groups = visibleGroups(),
                        hasError = false,
                        loadMoreFailed = false,
                        canLoadMore = page.isNotEmpty() && page.size % PAGE_SIZE == 0,
                    )
                }
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }

    private var seenMembershipRevision: Int? = null

    fun refreshIfMembershipChanged(revision: Int) {
        val previous = seenMembershipRevision
        seenMembershipRevision = revision
        if (previous != null && previous != revision) loadGroups()
    }

    init {
        loadGroups()
    }

    fun onGroupCreated(group: GroupDTO) {
        dataGeneration++
        recentGroups[group.id] = group
        _uiState.update {
            it.copy(groups = visibleGroups(), createdGroup = group)
        }
        // An in-flight page already merges recentGroups after its response.
        // Do not cancel and resend it just because creation returned first.
        if (!_uiState.value.isLoading) loadGroups()
    }

    fun dismissConfirmation() {
        _uiState.update { it.copy(createdGroup = null) }
    }

    fun refresh() = loadGroups(refreshing = true)

    fun loadGroups() = loadGroups(refreshing = false)

    private fun loadGroups(refreshing: Boolean) {
        request?.cancel()
        dataGeneration++
        _uiState.update {
            it.copy(
                isLoading = true,
                isRefreshing = refreshing,
                isLoadingMore = false,
                hasError = false,
                loadMoreFailed = false,
            )
        }
        request = viewModelScope.launch {
            try {
                val page = groupsRepository.getGroups(PAGE_SIZE, 0)
                // Refresh recently created rows too, including membership/deletion changes.
                val recentIds = recentGroups.keys.toList()
                val recent = readRecentGroups(page, recentIds)
                currentCoroutineContext().ensureActive()
                loadedGroups = page
                hasLoaded = true
                nextOffset = page.size
                // Keep creations that arrived while checking the captured IDs.
                recentIds.forEach { recentGroups.remove(it) }
                recent.forEach { recentGroups[it.id] = it }
                _uiState.update {
                    it.copy(
                        groups = visibleGroups(),
                        isLoading = false,
                        isRefreshing = false,
                        canLoadMore = page.size == PAGE_SIZE,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, hasError = true)
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.canLoadMore) return
        dataGeneration++
        _uiState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        request = viewModelScope.launch {
            try {
                val page = groupsRepository.getGroups(PAGE_SIZE, nextOffset)
                currentCoroutineContext().ensureActive()
                nextOffset += page.size
                loadedGroups = (loadedGroups + page).distinctBy { it.id }
                page.forEach { if (it.id in recentGroups) recentGroups[it.id] = it }
                _uiState.update {
                    it.copy(
                        groups = visibleGroups(),
                        isLoadingMore = false,
                        canLoadMore = page.size == PAGE_SIZE,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                _uiState.update { it.copy(isLoadingMore = false, loadMoreFailed = true) }
            }
        }
    }

    private suspend fun readRecentGroups(page: List<GroupDTO>, ids: List<Long>): List<GroupDTO> =
        ids.mapNotNull { id ->
            try {
                page.firstOrNull { it.id == id } ?: groupsRepository.getGroup(id)
            } catch (error: HttpException) {
                if (error.code() == 403 || error.code() == 404) null else throw error
            }
        }

    private fun visibleGroups(): List<GroupDTO> =
        (recentGroups.values.reversed() + loadedGroups).distinctBy { it.id }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
