# API Status Checker

A modern Android application built with Jetpack Compose, Kotlin Coroutines, and MVVM architecture to check API statuses in real time.

<video src="https://github.com/user-attachments/assets/d0b349f1-a4fe-4374-b3c6-c77ad4b70a37" controls="controls" style="max-width: 500px;">
</video>

## 1. Architectural Overview

The project adheres to official Android architecture guidelines (MVVM - Model-View-ViewModel with Unidirectional Data Flow) combined with a fully declarative Jetpack Compose UI.

```mermaid
graph TD
    UI[Jetpack Compose UI\nMainActivity / ApiStatusChecker] -->|Observes StateFlow via collectAsStateWithLifecycle| VM[MainViewModel]
    VM -->|Dispatches Actions / coroutines| IO[Dispatchers.IO\nHttpURLConnection]
    IO -->|Returns Data / Status| VM
    VM -->|Emits PingState| UI
```

## 2. Key Architectural Layers

### A. UI Layer (Jetpack Compose & Material 3)
- **Declarative & Stateless Components:** UI is entirely declarative, structured with Compose layouts (`Column`, `Row`, `Box`, `Spacer`, `OutlinedTextField`, `Button`).
- **Lifecycle-Aware State Collection:** Uses `collectAsStateWithLifecycle()` to efficiently collect state flows while respecting lifecycle states (stopping collection when the app goes to the background).
- **Edge-to-Edge Design:** Leverages `enableEdgeToEdge()` for immersive modern Android UI styling.
- **Scrollable & Adaptive Layouts:** Combines weighted layout allocation (`Modifier.weight(1f)`) with `rememberScrollState()` and `verticalScroll()` to handle variable-length responses gracefully.

### B. ViewModel & Unidirectional Data Flow (UDF)
- **State Sealing (`PingState`):** Uses Kotlin sealed interfaces to model UI states unambiguously:
  ```kotlin
  sealed interface PingState {
      data object Idle : PingState
      data object Loading : PingState
      data class Success(val code: Int, val timeMs: Long, val body: String) : PingState
      data class Failure(val message: String): PingState
  }
  ```
- **Reactive State Flow:** Exposes state via `StateFlow` (`_uiState.asStateFlow()`), ensuring thread-safe, hot state streams that survive configuration changes.

### C. Concurrency & Networking Layer
- **Structured Concurrency:** Uses `viewModelScope.launch` tied directly to the ViewModel's lifecycle, preventing coroutine leaks.
- **Thread Context Switching:** Leverages `withContext(Dispatchers.IO)` to offload blocking network tasks (`HttpURLConnection`) to the IO thread pool, automatically resuming on the Main dispatcher for state updates.

### D. Modern Build & Dependency Management
- **Gradle Version Catalogs (`libs.versions.toml`):** Centralizes dependency versions.
- **Jetpack Compose BOM (`compose-bom`):** Ensures all Compose artifacts stay version-aligned across `implementation`, `androidTestImplementation`, and `debugImplementation` scopes without version drift.
