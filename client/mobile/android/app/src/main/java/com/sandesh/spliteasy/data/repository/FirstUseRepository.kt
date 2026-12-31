package com.sandesh.spliteasy.data.repository

import com.sandesh.spliteasy.data.local.OfflineLedger
import com.sandesh.spliteasy.data.local.Snapshot
import com.sandesh.spliteasy.data.remote.api.FirstUseApi
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

/** Account-scoped server progress; local completions are retained until they can be uploaded. */
class FirstUseRepository
@Inject
constructor(
    private val offline: OfflineLedger,
    private val api: FirstUseApi? = null,
) {
    suspend fun completed(owner: Long): Set<String> {
        val guides = listOf("home-v1", "groups-v1", "ledger-v1")
        val local = guides.filter { isCompleted(owner, it) }.toSet()
        val remote = api ?: return local
        val session =
            offline.auth.session.value?.takeIf { it.user.id == owner }
                ?: throw CancellationException("Session changed")
        val bearer = "Bearer ${session.token}"
        val saved =
            try {
                remote.progress(bearer).completed.filter { it in guides }.toSet()
            } catch (error: IOException) {
                // A fresh installation must not replay guides before server progress is known.
                if (local.isNotEmpty() || offline.dao.snapshot(owner, "first-use/loaded") == "true")
                    return local
                throw error
            }
        for (guide in saved) complete(owner, guide)
        for (guide in local - saved) remote.complete(bearer, guide)
        offline.dao.save(Snapshot(owner, "first-use/loaded", "true"))
        return local + saved
    }

    suspend fun isCompleted(owner: Long, guide: String): Boolean =
        offline.dao.snapshot(owner, "first-use/$guide") == "true"

    suspend fun complete(owner: Long, guide: String) {
        offline.dao.save(Snapshot(owner, "first-use/$guide", "true"))
    }
}
