# Compose UI

## Rules

- Always include `@Preview` functions for composable screens and components
- Extract reusable components into separate files
- Follow the component hierarchy: Screen → Sections → Components
- Use the design system components from `/common/compose-ui` when possible

## Example

```kotlin
@Composable
fun FeatureScreen(
    viewModel: FeatureViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    val uiState by viewModel.uiState.collectAsState()
    
    when (uiState) {
        is FeatureViewModel.FeatureUiState.Loading -> LoadingIndicator()
        is FeatureViewModel.FeatureUiState.Success -> SuccessContent(
            data = (uiState as FeatureViewModel.FeatureUiState.Success).data
        )
        is FeatureViewModel.FeatureUiState.Error -> ErrorMessage(
            message = (uiState as FeatureViewModel.FeatureUiState.Error).message
        )
    }
}

@Preview
@Composable
fun FeatureScreenPreview() {
    // Preview implementation
}
```
