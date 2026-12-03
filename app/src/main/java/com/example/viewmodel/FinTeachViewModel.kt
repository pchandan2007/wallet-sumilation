package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.Lesson
import com.example.model.QuizQuestion
import com.example.repository.FinTeachRepository
import com.example.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinTeachUiState(
    val lessons: List<Lesson> = emptyList(),
    val completedLessonIds: Set<String> = emptySet(),
    val expandedLessonId: String? = null,
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val isQuizActive: Boolean = false,
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isQuizFinished: Boolean = false
)

class FinTeachViewModel(
    private val finTeachRepository: FinTeachRepository,
    private val prefsRepo: UserPreferencesRepository
) : ViewModel() {

    private val lessons = finTeachRepository.getLessons()
    private val questions = finTeachRepository.getQuizQuestions()

    private val _expandedLessonId = MutableStateFlow<String?>(lessons.firstOrNull()?.id)
    private val _isQuizActive = MutableStateFlow(false)
    private val _currentIndex = MutableStateFlow(0)
    private val _selectedOption = MutableStateFlow<Int?>(null)
    private val _score = MutableStateFlow(0)
    private val _isQuizFinished = MutableStateFlow(false)

    val uiState = combine(
        prefsRepo.preferencesFlow,
        _expandedLessonId,
        _isQuizActive,
        _currentIndex,
        _selectedOption,
        _score,
        _isQuizFinished
    ) { values ->
        val prefs = values[0] as com.example.repository.UserPrefsSnapshot
        val expanded = values[1] as String?
        val quizActive = values[2] as Boolean
        val index = values[3] as Int
        val selected = values[4] as Int?
        val score = values[5] as Int
        val finished = values[6] as Boolean

        FinTeachUiState(
            lessons = lessons,
            completedLessonIds = prefs.completedLessonIds,
            expandedLessonId = expanded,
            quizQuestions = questions,
            isQuizActive = quizActive,
            currentQuestionIndex = index,
            selectedOptionIndex = selected,
            score = score,
            bestScore = prefs.bestQuizScore,
            isQuizFinished = finished
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinTeachUiState(lessons = lessons, quizQuestions = questions)
    )

    fun toggleLessonExpanded(lessonId: String) {
        _expandedLessonId.value = if (_expandedLessonId.value == lessonId) null else lessonId
    }

    fun toggleLessonCompleted(lessonId: String) {
        viewModelScope.launch {
            prefsRepo.toggleLessonCompleted(lessonId)
        }
    }

    fun startQuiz() {
        _isQuizActive.value = true
        _currentIndex.value = 0
        _selectedOption.value = null
        _score.value = 0
        _isQuizFinished.value = false
    }

    fun exitQuiz() {
        _isQuizActive.value = false
        _isQuizFinished.value = false
    }

    fun selectAnswer(optionIndex: Int) {
        if (_selectedOption.value != null) return
        _selectedOption.value = optionIndex
        val currentQ = questions.getOrNull(_currentIndex.value) ?: return
        if (optionIndex == currentQ.correctIndex) {
            _score.value = _score.value + 1
        }
    }

    fun nextQuestion() {
        if (_currentIndex.value + 1 < questions.size) {
            _currentIndex.value = _currentIndex.value + 1
            _selectedOption.value = null
        } else {
            _isQuizFinished.value = true
            viewModelScope.launch {
                prefsRepo.updateBestQuizScore(_score.value)
            }
        }
    }
}

class FinTeachViewModelFactory(
    private val finTeachRepository: FinTeachRepository,
    private val prefsRepo: UserPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return FinTeachViewModel(finTeachRepository, prefsRepo) as T
    }
}
