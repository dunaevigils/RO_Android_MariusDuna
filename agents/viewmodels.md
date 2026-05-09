# ViewModels

## Rules

- Expose state as `StateFlow` objects
- Use sealed classes for UI states (Loading, Success, Error)
- Handle errors gracefully and expose them through state
- Use coroutines for asynchronous operations

## Example

```kotlin
class FeatureViewModel @Inject constructor(
    private val repository: FeatureRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<FeatureUiState>(FeatureUiState.Loading)
    val uiState: StateFlow<FeatureUiState> = _uiState
    
    fun loadData() {
        viewModelScope.launch {
            try {
                val result = repository.getData()
                _uiState.value = FeatureUiState.Success(result)
            } catch (e: Exception) {
                _uiState.value = FeatureUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
    
    sealed class FeatureUiState {
        object Loading : FeatureUiState()
        data class Success(val data: Data) : FeatureUiState()
        data class Error(val message: String) : FeatureUiState()
    }
}
```
