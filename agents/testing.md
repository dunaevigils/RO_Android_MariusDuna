# Testing

## Rules

- Unit tests for ViewModels and business logic
- UI tests for critical user flows
- Use Dagger Hilt for testing with mocked dependencies
- Mock external dependencies (e.g., remote APIs), but avoid mocking internal business logic. The "mock everything except the class under test" approach is discouraged
- For repository tests, consider implementing a fake repository
- Write the test first — start with a failing test before writing new code. It should only pass once the feature is implemented or the bug is fixed
- Test through the public API — for us, this usually means testing at the ViewModel level. ViewModel APIs are more stable than internals, which allows internal refactors without breaking unrelated tests
- Test behavior, not implementation — focus on inputs and outputs, not internal variables or bookkeeping
- Follow the behavior flow — given a ViewModel, when an action occurs, then a ViewState is produced
- Start from the assertion — define the expected outcome first. Working backward from the assertion often clarifies the implementation

## Example

```kotlin
@ExperimentalCoroutinesApi
class FeatureViewModelTest {
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()
    
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    
    private val repository = FakeFeatureRepository()
    
    private lateinit var viewModel: FeatureViewModel
    
    @Before
    fun setup() {
        viewModel = FeatureViewModel(repository)
    }
    
    @Test
    fun `GIVEN repository has data WHEN loading feature THEN state is Success with data`() = runTest {
        val testData = TestData()
        repository.setData(testData)

        viewModel.loadData()
        
        val state = viewModel.uiState.value
        assertThat(state).isInstanceOf(FeatureUiState.Success::class.java)
        assertThat((state as FeatureUiState.Success).data).isEqualTo(testData)
    }
}
```
