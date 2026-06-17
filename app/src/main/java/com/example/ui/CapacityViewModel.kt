package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiApiClient
import com.example.data.CapacityDatabase
import com.example.data.CapacityRepository
import com.example.data.DailyCapacityEntity
import com.example.data.EventEntity
import com.example.data.TaskEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface AiAdviceUiState {
    object Initial : AiAdviceUiState
    object Loading : AiAdviceUiState
    data class Success(val advice: String) : AiAdviceUiState
    data class Error(val message: String) : AiAdviceUiState
}

class CapacityViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CapacityRepository

    init {
        val database = CapacityDatabase.getDatabase(application)
        repository = CapacityRepository(database)
    }

    private val todayDateStr: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    // flow for tasks
    val tasks: StateFlow<List<TaskEntity>> = repository.getTasksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // flow for capacity hours for today
    val todayCapacity: StateFlow<DailyCapacityEntity?> = repository.getCapacityFlow(todayDateStr)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // flow for events
    val events: StateFlow<List<EventEntity>> = repository.getEventsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // local state for AI feedback
    private val _aiAdviceState = MutableStateFlow<AiAdviceUiState>(AiAdviceUiState.Initial)
    val aiAdviceState: StateFlow<AiAdviceUiState> = _aiAdviceState.asStateFlow()

    // Task operations
    fun addTask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title)
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTask(task)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    // Capacity hours operations
    fun updateHours(available: Double, worked: Double) {
        viewModelScope.launch {
            repository.saveCapacityHours(todayDateStr, available, worked)
        }
    }

    // Event operations
    fun addEvent(name: String, description: String, reward: Int, learning: Int, networking: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addEvent(name, description, reward, learning, networking)
        }
    }

    fun toggleEventAction(event: EventEntity, skip: Boolean) {
        viewModelScope.launch {
            repository.toggleEventAction(event, skip)
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            repository.deleteEvent(event)
        }
    }

    // AI advice generator
    fun fetchAiAdvice(customQuery: String = "Should I participate in these upcoming hackathons and events given my current capacity, productivity, and burnout risk?") {
        viewModelScope.launch {
            _aiAdviceState.value = AiAdviceUiState.Loading
            
            val completedCount = tasks.value.count { it.isCompleted }
            val totalCount = tasks.value.size

            val capacity = todayCapacity.value ?: DailyCapacityEntity(todayDateStr, 8.0, 0.0)
            val burnoutScoreVal = if (capacity.availableHours > 0) capacity.workedHours / capacity.availableHours else 0.0

            val eventsDescription = events.value.joinToString("\n") {
                "- ${it.name}: Reward=${it.reward}, Learn=${it.learning}, Network=${it.networking}, EVS=${it.reward + it.learning + it.networking}"
            }

            val advice = GeminiApiClient.generateAdvice(
                prompt = customQuery,
                productivityScore = if (totalCount > 0) (completedCount.toDouble() / totalCount * 100) else 0.0,
                burnoutScore = burnoutScoreVal,
                eventsDescription = eventsDescription.ifBlank { "No events added yet." }
            )
            
            _aiAdviceState.value = AiAdviceUiState.Success(advice)
        }
    }
}
