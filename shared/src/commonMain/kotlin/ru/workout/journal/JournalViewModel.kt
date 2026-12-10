package ru.workout.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.workout.journal.data.JournalRepository
import ru.workout.journal.domain.Journal

enum class LoadStatus { LOADING, READY, FAILED }

class JournalViewModel(private val repository: JournalRepository) : ViewModel() {
    val journal = repository.state
    private val loadMutable = MutableStateFlow(LoadStatus.LOADING)
    val loadStatus = loadMutable.asStateFlow()
    private val busyMutable = MutableStateFlow(false)
    val busy = busyMutable.asStateFlow()
    private val errorMutable = MutableStateFlow<String?>(null)
    val error = errorMutable.asStateFlow()

    init { load() }

    fun load() {
        if (busyMutable.value) return
        busyMutable.value = true
        loadMutable.value = LoadStatus.LOADING
        viewModelScope.launch {
            try {
                repository.load()
                loadMutable.value = LoadStatus.READY
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loadMutable.value = LoadStatus.FAILED
                errorMutable.value = "Не удалось прочитать данные. База не изменена. Проверь свободное место и повтори попытку."
            } finally { busyMutable.value = false }
        }
    }

    fun change(
        transform: (Journal) -> Journal,
        onFailure: ((String) -> Unit)? = null,
        onSuccess: () -> Unit = {},
    ) {
        if (busyMutable.value || loadMutable.value != LoadStatus.READY) return
        busyMutable.value = true
        viewModelScope.launch {
            val failure = try {
                repository.mutate(transform)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                e.message ?: "Проверь введённые данные."
            } catch (e: Exception) {
                "Не удалось сохранить данные. Изменения не записаны. Попробуй ещё раз."
            } finally {
                busyMutable.value = false
            }
            if (failure == null) onSuccess()
            else if (onFailure != null) onFailure(failure)
            else errorMutable.value = failure
        }
    }

    fun clearError() { errorMutable.value = null }
}
