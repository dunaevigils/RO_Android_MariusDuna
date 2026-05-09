# GitBrowse

A small Android app for browsing public GitHub repositories. Built with
Jetpack Compose, Hilt and a clean multi-module architecture in which the
entire data pipeline lives behind a process-isolated SDK.

The user-visible behaviour is intentionally focused:

- A two-column grid of repositories (`RepositoriesScreen`) with the
  owner avatar, name and short description on each card.
- A search field that filters by GitHub language qualifier
  (`language:kotlin`, `language:rust`, ...).
- A sort menu (most stars / recently updated / most forks).
- Pull-to-refresh and tap-to-open behaviour.
- A details screen (`RepositoryDetailScreen`) that ellipsises the repo
  name in the app-bar and shows description, language, stars, forks,
  watchers, open issues, license, topics and a relative "updated"
  timestamp.
- A splash screen that waits for the data pipeline to be ready (with a
  3-second hard timeout so a stuck bind never blocks the UI).
- An offline mode that falls back to the on-disk cache and surfaces a
  "Showing cached results" banner.

## How to build and run

Requirements:

- Android Studio Otter Feature Drop or newer (AGP 9.2.0).
- A real **JDK** (not a JRE) on the Gradle daemon's path. Android Studio's
  bundled JBR works out of the box. See "JDK pinning" below if you hit
  `jlink executable ... does not exist` when building.
- An Android device or emulator running API 31+ (Android 12+).

```bash
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

Run all unit tests in one shot:

```bash
./gradlew :sdk:testDebugUnitTest :app:testDebugUnitTest
```

### Optional: GitHub token

The app uses the public, unauthenticated GitHub REST API. Anonymous
access is rate-limited to 10 search requests per minute, which is fine
for casual use but easy to exhaust during development. To raise the
limit to 5 000 req/hour, drop a personal access token (any classic PAT
with no scopes works for read-only search) into `local.properties`:

```
GITHUB_TOKEN=ghp_your_token_here
```

The token is read at build time, baked into `BuildConfig.GITHUB_TOKEN`
inside the `:sdk` module and added by an OkHttp interceptor as
`Authorization: Bearer <token>`. `local.properties` is git-ignored.

## Project layout

```
GitBrowse/
├── app/                # UI layer, ViewModels, navigation graph,
│   └── …               # MainActivity, splash gating, app-level Hilt.
├── sdk/                # Library module: business logic + IPC + service.
│   └── …               # The :app module talks ONLY to the GitBrowseSdk
│                       # interface (com.duna.gitbrowse.sdk.GitBrowseSdk).
└── agents/             # Project conventions (Hilt, ViewModels, Compose,
                        # Testing) consumed by the contributing agents.
```

### Process model

Two processes:

- **UI process (default).** Runs `MainActivity`, all Composables, all
  ViewModels and the SDK *client* code. Never loads Retrofit, OkHttp or
  DataStore.
- **`:repo` process.** Started lazily by `bindService` to
  `RepoService`. Hosts the entire business layer (Retrofit, DataStore,
  WorkManager). A crash here cannot take down the UI.

Communication between the two is plain `Messenger`. Each request gets a
monotonically-increasing `requestId` that the client uses to correlate
the eventual reply with a `CompletableDeferred`. Wire types are
hand-rolled `Parcelable`s (see `internal/ipc/Parcels.kt`) — we don't
use `kotlin-parcelize` because it doesn't yet integrate with AGP 9's
built-in Kotlin path.

```
┌────────────────────┐                         ┌──────────────────────────┐
│   :app process     │                         │     :repo process        │
│                    │                         │                          │
│ Composable        ─┼──hiltViewModel()───►   │  RepoService             │
│  ▼                │                         │   • Messenger handler    │
│ ViewModel         │                         │   • Coroutine dispatcher │
│  ▼                │                         │   • Hilt @AndroidEntryPoint
│ GitBrowseSdk ◄────┼── Bundle requests ─────►│  RequestDispatcher       │
│   (interface)     │                         │   ▼                      │
│  ▼                │                         │  UseCases                │
│ GitBrowseSdkImpl ◄┼── Parcelable replies ──┤   ▼                      │
│   • RepoServiceClient                       │  GithubRepository        │
│   • bind/unbind                             │   ▼                      │
│   • requestId map                           │  GithubApi (Retrofit)    │
│                    │                         │  RepoCacheDataStore      │
└────────────────────┘                         │  WorkManager (refresh)   │
                                               └──────────────────────────┘
```

### Module responsibilities

#### `:sdk`

Public surface (everything else is `internal`):

- `GitBrowseSdk` — suspending interface returning `SdkResult<T>`.
- `model.Repo`, `model.RepoDetail`, `model.RepoPage`,
  `model.SortOption`, `model.ConnectionState`, `model.SdkError`.
- `GitBrowseSdk.create(context)` factory.

Internal layout:

```
sdk/src/main/java/com/duna/gitbrowse/sdk/
├── GitBrowseSdk.kt            # public interface + factory
├── model/                     # public domain models
└── internal/
    ├── client/                # GitBrowseSdkImpl + RepoServiceClient
    ├── data/
    │   ├── cache/             # DataStore-backed JSON cache
    │   ├── remote/            # Retrofit GithubApi + DTOs + mappers
    │   ├── repository/        # GithubRepositoryImpl
    │   └── work/              # RefreshFirstPageWorker
    ├── di/                    # Hilt modules (Network, Cache, Domain)
    ├── domain/                # Repository + DataResult + use cases
    ├── ipc/                   # IpcContract + Parcelable wire types
    └── service/               # RepoService + RequestDispatcher
```

#### `:app`

```
app/src/main/java/com/duna/gitbrowse/
├── app/                       # MainActivity, GitBrowseApp, Navigation
├── di/                        # SdkBindingModule (Hilt @Provides for the SDK)
└── ui/
    ├── common/                # Shared Loading/Error/Empty composables
    ├── detail/                # Detail screen + ViewModel (+ sections, components)
    ├── repositories/          # List screen + ViewModel (+ sections, components)
    └── theme/                 # Material 3 + dynamic colour fallback
```

### Caching strategy

`RepoCacheDataStore` is a thin wrapper over a single `DataStore<CacheSnapshot>`
file containing two maps:

- `pages: Map<PageKey, CachedPage>` keyed on `language|sort|page`.
- `details: Map<String, CachedRepoDetail>` keyed on `owner/name`.

Each cached entry carries `cachedAtEpochSeconds`. The repository
considers a page fresh for 5 minutes; outside that window it tries the
network and only falls back to cache on failure. Detail fetches always
hit the network when possible but return the cache on `IOException`.

The end result: second app launches show the previous list instantly,
and the offline experience is a normal browsing experience with an
"Showing cached results" banner.

### Background refresh

`RefreshFirstPageWorker` is a `@HiltWorker` enqueued by the service on
its first start (every 30 minutes, network-required, idempotent via
`ExistingPeriodicWorkPolicy.KEEP`). It revalidates the first page so
the cache stays warm even when the app isn't open.

WorkManager is configured by the service implementing
`Configuration.Provider`; the default startup initialiser is removed
from the manifest so WorkManager only spins up inside `:repo`.

### Pagination

Manual: the ViewModel asks the SDK for `page = N`, the SDK returns a
`RepoPage(items, page, nextPage, totalCount)`. When the grid scrolls
within six rows of the end, the ViewModel calls `onLoadMore()` which
requests `page = N + 1`. The SDK (and the GitHub Search API) cap out at
1 000 results — `nextPage` becomes `null` once we hit that ceiling.

### Splash gating

`MainActivity.installSplashScreen()` keeps the system splash visible
until either:

1. `sdk.connectionState.value == ConnectionState.Connected`, or
2. 3 000 ms have elapsed since `onCreate`.

The hard timeout means a misbehaving service can't keep the user on
the splash forever; if the SDK then still isn't ready, the
`RepositoriesScreen` will surface its own `Error` state with a
"Try again" button.

## Testing

Two unit-test suites:

- **`:sdk/src/test`** — JVM unit tests over the data layer:
  - `GithubRepositoryImplTest` (cache hit / miss / network fallback /
    HTTP 403 handling) using a real `RepoCacheDataStore` over an
    in-memory fake DataStore and a mocked `GithubApi`.
  - `QueryBuilderTest`, `RemoteMappersTest`, `CacheMappersTest`,
    `UseCasesTest` — pure-Kotlin checks of the small helpers.
  - `ParcelsTest` — Robolectric round-trip of every `Parcelable` wire
    type through a real `android.os.Parcel`.

- **`:app/src/test`** — ViewModel tests driven by a `FakeGitBrowseSdk`:
  - `RepositoriesViewModelTest` exercises Loading → Success / Error,
    pagination, sort changes and cache-banner behaviour.
  - `RepositoryDetailViewModelTest` exercises Loading → Success / Error
    (under Robolectric so navigation-testing's `Uri.encode` works).

Per the project conventions in `agents/testing.md`, tests use **fakes**
for our own collaborators and only fall back to mocks at external
boundaries (`GithubApi`).

## Key decisions and trade-offs

- **Why a separate process?** Isolating Retrofit, DataStore and the
  background workers in `:repo` keeps the UI process small and makes a
  hard crash in the data pipeline survivable. The cost is the IPC
  marshalling layer; the benefit is realistic prod separation between
  business and presentation.
- **Why an SDK module?** Putting the bound service, Messenger client
  and domain layer behind a single `GitBrowseSdk` interface means the
  `:app` module never sees the IPC boilerplate. If the team later
  wants to back the SDK with a different transport (gRPC, in-process
  callable, etc.) only the SDK has to change.
- **Why hand-rolled `Parcelable`?** `kotlin-parcelize` has known
  integration issues with AGP 9 built-in Kotlin (Aug 2025–early 2026
  releases). With four wire types the bookkeeping cost was manageable
  and made the build configuration clean.
- **Why `@Provides` for everything (not `@Inject` constructors)?** The
  agent rule in `agents/dependency-injection.md` is that every
  dependency in `SingletonComponent` is constructed in a Hilt module —
  this keeps the graph explicit and discoverable.
- **Why kotlinx-serialization JSON for the cache, not Proto?** Two
  small maps; JSON is what we already use for Retrofit; the cache file
  stays human-readable for debugging. If data shape ever grows we can
  swap to Proto without touching callers.
- **Pagination over IPC**, not Paging 3. Paging 3's `PagingData` flow
  is awkward to ferry across a Messenger boundary; manual pagination
  with `nextPage` cursors is much simpler and matches GitHub's API.

### Areas I'd improve given more time

- **Reuse the Repo summary on the detail screen.** Today the detail
  screen waits for the network/cache fetch to render anything. We
  could thread the tapped `Repo` through the nav arg (or a shared
  ViewModel) so the header renders instantly while the rest of the
  fields enrich asynchronously.
- **Shared element transition** between the grid card and the detail
  header, now that `androidx.compose.animation.SharedTransitionScope`
  is stable.
- **Macro-benchmark + Baseline Profile** for the cold-start path so we
  can quantify the splash gate budget rather than handwave it at
  3 seconds.
- **Migrate to Kotlin 2.3 / KSP 2.3.x** so we can drop the
  `android.disallowKotlinSourceSets=false` workaround and use
  `kotlin-parcelize` instead of hand-written `Parcelable`s.
- **More integration coverage** of `RepoServiceClient` (bind /
  unbind / disconnect / rebind paths) using `Robolectric.buildService`.
