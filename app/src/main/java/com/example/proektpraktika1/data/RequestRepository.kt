package com.example.proektpraktika1.data

import kotlinx.coroutines.flow.Flow

class RequestRepository(private val dao: RequestDao) {
    fun observeAll(): Flow<List<RequestEntity>> = dao.observeAll()
    fun observeById(id: Long): Flow<RequestEntity?> = dao.observeById(id)

    suspend fun saveDraft(id: Long?, draft: RequestDraft) {
        val existing = id?.let { dao.getById(it) }
        val now = System.currentTimeMillis()
        val entity = RequestEntity(
            id = existing?.id ?: 0,
            title = draft.title,
            description = draft.description,
            category = draft.category,
            room = draft.room,
            priority = draft.priority,
            status = RequestStatuses.DRAFT,
            imageUri = draft.imageUri,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        if (existing == null) dao.insert(entity) else dao.update(entity)
    }

    suspend fun submit(id: Long?, draft: RequestDraft): String? {
        RequestRules.validationError(draft)?.let { return it }
        val existing = id?.let { dao.getById(it) }
        val now = System.currentTimeMillis()
        val entity = RequestEntity(
            id = existing?.id ?: 0,
            title = draft.title.trim(),
            description = draft.description.trim(),
            category = draft.category,
            room = draft.room.trim(),
            priority = draft.priority,
            status = if (existing?.status == RequestStatuses.DRAFT || existing == null)
                RequestStatuses.NEW else existing.status,
            imageUri = draft.imageUri,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        if (existing == null) dao.insert(entity) else dao.update(entity)
        return null
    }

    suspend fun advanceStatus(id: Long) {
        val request = dao.getById(id) ?: return
        val next = RequestRules.nextStatus(request.status) ?: return
        dao.update(request.copy(status = next, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteDraft(id: Long) {
        val request = dao.getById(id) ?: return
        if (request.status == RequestStatuses.DRAFT) dao.delete(request)
    }
}
