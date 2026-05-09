# Dependency Injection

## Rules

- Hilt is used for dependency injection
- Each feature module has its own `di` package with module classes
- Use `@Module` + `@InstallIn` to define and scope Hilt modules
- All `@Provides` functions MUST have an explicit return type
- `SingletonComponent` modules should be modular, providing replaceable units of functionality
- All objects provided in `SingletonComponent` MUST be marked `@Singleton`
- All objects provided in `SingletonComponent` MUST be constructed in a Hilt module, not with `@Inject` constructors
- Activities and Fragments: use `@AndroidEntryPoint` annotation
- ViewModels: use `@HiltViewModel` + `@Inject` constructor
- In `@AndroidEntryPoint` activities/fragments: obtain ViewModels via `by viewModels()` delegate
- In `@AndroidEntryPoint` activities/fragments: all other dependencies use field injection with `@Inject`

## Example

```kotlin
// Module contribution
@Module
@InstallIn(SingletonScope::class)
class FeatureModule {
    @Provides
    @Singleton
    fun provideFeatureRepository(apiService: FeatureApiService, database: AppDatabase): FeatureRepository {
        return FeatureRepositoryImpl(apiService, database)
    }
}

@HiltViewModel
class FeatureViewModel @Inject constructor(
    private val repository: FeatureRepository
) : ViewModel() {
    // ViewModel implementation
}

@AndroidEntryPoint
class MyActivity: AppCompatActivity() {
    private val viewModel: FeatureViewModel by viewModels()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }
}
```
