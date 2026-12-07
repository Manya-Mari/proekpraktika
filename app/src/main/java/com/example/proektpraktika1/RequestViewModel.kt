package com.example.proektpraktika1

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.proektpraktika1.data.RequestDraft
import com.example.proektpraktika1.data.RequestEntity
import com.example.proektpraktika1.data.RequestRepository
import com.example.proektpraktika1.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RequestViewModel(
    private val repository: RequestRepository,
    private val settings: SettingsRepository
) : ViewModel() {
    private val refreshRequests = MutableStateFlow(0)
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError

    val requests: StateFlow<List<RequestEntity>> =
        refreshRequests.flatMapLatest {
            repository.observeAll()
                .onEach { _loadError.value = null }
                .catch { _loadError.value = "Не удалось прочитать сохранённые заявки. Попробуйте обновить список."; emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hideCompleted: StateFlow<Boolean> =
        settings.hideCompleted.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _formError = MutableStateFlow<String?>(null)
    val formError: StateFlow<String?> = _formError

    fun saveDraft(id: Long?, draft: RequestDraft, onSaved: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.saveDraft(id, draft) }
                .onSuccess { _formError.value = null; onSaved() }
                .onFailure { _formError.value = "Не удалось сохранить черновик. Попробуйте ещё раз." }
        }
    }

    fun submit(id: Long?, draft: RequestDraft, onSaved: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.submit(id, draft) }
                .onSuccess { error ->
                    _formError.value = error
                    if (error == null) onSaved()
                }
                .onFailure { _formError.value = "Не удалось сохранить заявку. Проверьте данные и повторите попытку." }
        }
    }

    fun clearFormError() { _formError.value = null }
    fun retryLoad() { refreshRequests.value += 1 }

    fun advanceStatus(id: Long) {
        viewModelScope.launch { runCatching { repository.advanceStatus(id) } }
    }

    fun deleteDraft(id: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.deleteDraft(id) }.onSuccess { onDeleted() }
        }
    }

    fun setHideCompleted(value: Boolean) {
        viewModelScope.launch { runCatching { settings.setHideCompleted(value) } }
    }

    class Factory(
        private val repository: RequestRepository,
        private val settings: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RequestViewModel::class.java)) {
                return RequestViewModel(repository, settings) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
