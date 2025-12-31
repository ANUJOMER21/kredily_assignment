# 📍 Location Tracking Android Application

📱 [Download APK](https://drive.google.com/file/d/1j2QjCKTanvKA4KhTiD_25zAym73WvWaj/view?usp=share_link)

## ✨ Features

- **Continuous Location Tracking** - Background location updates using foreground service
- **Offline-First Architecture** - All locations stored locally, syncs when online
- **Automatic Sync** - FIFO-based sync mechanism when network becomes available
- **Reliable Background Operation** - WorkManager ensures sync completion even after app is closed
- **Data Validation** - Validates coordinates, accuracy, and filters duplicate locations
- **Real-time UI** - Live tracking status, pending sync count, and network connectivity indicator

## 🛠️ Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3
- **Architecture:** Clean Architecture (Data/Domain/UI layers)
- **Local Database:** Room Database
- **Backend:** Firebase Realtime Database
- **Location Services:** Google Play Services Location API
- **Background Tasks:** WorkManager
- **Dependency Injection:** Koin
- **Coroutines & Flow:** For asynchronous operations

## 📋 Requirements

- **Min SDK:** 24 (Android 7.0)
- **Target SDK:** 36
- **Java:** 11
- **Firebase:** Realtime Database configured

## 🚀 Getting Started

### Prerequisites

1. Android Studio (latest version)
2. Firebase project with Realtime Database enabled
3. `google-services.json` file placed in `app/` directory

### Setup

1. Add your `google-services.json` to the `app/` directory
3. Update `LocationConfig.EMPLOYEE_ID` if needed (default: `"EMP001"`)
4. Sync Gradle files
5. Build and run the app

### Permissions

The app requires the following permissions (handled at runtime):
- `ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION`
- `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_LOCATION`
- `ACCESS_NETWORK_STATE`

## 📁 Project Structure

```
com.kredily.assignment/
│
├── 📦 data/                          # Data Layer
│   ├── dao/
│   │   └── LocationDao.kt           # Room DAO - queries for CRUD & sync operations
│   ├── database/
│   │   └── AppDatabase.kt           # Room database configuration
│   ├── local/
│   │   └── LocationEntity.kt        # Room entity (id, lat, lng, accuracy, speed, timestamp, isSynced)
│   ├── mappers/
│   │   └── LocationMapper.kt        # Entity ↔ Domain model conversions
│   └── remote/firebase/
│       ├── RealtimeDatabaseLocationDataSource.kt  # Firebase upload implementation
│       └── FirebaseLocationMapper.kt              # Entity → Firebase map conversion
│
├── 🎯 domain/                        # Business Logic Layer
│   ├── model/
│   │   └── LocationModel.kt         # Domain model (pure Kotlin data class)
│   ├── repository/
│   │   ├── LocationRepository.kt    # Repository interface
│   │   └── LocationRepositoryImpl.kt # Repository implementation (validation, sync logic)
│   └── usecase/
│       ├── SaveLocationUseCase.kt    # Save location use case
│       └── SyncPendingLocationsUseCase.kt  # Sync pending locations use case
│
├── 🔧 service/
│   └── LocationTrackingService.kt    # Foreground service for continuous location tracking
│
├── 🌐 network/
│   └── NetworkMonitor.kt             # Network connectivity monitoring (NetworkCallback)
│
├── ⚙️ worker/
│   └── LocationSyncWorker.kt         # WorkManager worker for background sync
│
├── 🎨 ui/                            # UI Layer (Jetpack Compose)
│   ├── Screen/
│   │   ├── MainActivity.kt           # Main activity with Compose UI
│   │   ├── TrackingViewModel.kt      # ViewModel for UI state management
│   │   └── LocationHistoryScreen.kt  # Location history screen composable
│   └── theme/
│       ├── Color.kt                  # Material 3 color definitions
│       ├── Theme.kt                  # App theme configuration
│       └── Type.kt                   # Typography definitions
│
├── 🛠️ util/                          # Utilities & Helpers
│   ├── LocationConfig.kt             # Configuration constants (intervals, batch size, etc.)
│   ├── LocationValidator.kt          # Location data validation
│   ├── DuplicateLocationDetector.kt  # Duplicate detection (haversine distance)
│   ├── SyncScheduler.kt              # WorkManager sync scheduling
│   ├── LocationNotification.kt       # Foreground service notification builder
│   ├── ServiceStateManager.kt        # Service state persistence
│   ├── DataCleanup.kt                # Old data cleanup utility
│   └── FirebaseInitializer.kt        # Firebase initialization helper
│
├── 💉 di/                            # Dependency Injection (Koin)
│   ├── databaseModule.kt             # Room database & DAO setup
│   ├── firebaseModule.kt             # Firebase configuration
│   ├── networkModule.kt              # NetworkMonitor setup
│   ├── repositoryModule.kt           # Repository bindings
│   ├── useCaseModule.kt              # Use case bindings
│   └── viewModelModule.kt            # ViewModel bindings
│
├── MainApplication.kt                 # Application class (Koin init, network monitoring)
└── MainActivity.kt                    # Entry point (Compose UI setup)
```

### Layer Responsibilities

- **Data Layer** (`data/`): Handles all data operations - Room database, Firebase API, data transformations
- **Domain Layer** (`domain/`): Contains business logic, domain models, repository contracts, and use cases
- **UI Layer** (`ui/`): Jetpack Compose screens, ViewModels, and theming
- **Service Layer** (`service/`): Background location tracking service
- **Infrastructure** (`network/`, `worker/`, `util/`, `di/`): Supporting components for networking, background tasks, utilities, and dependency injection

## 🏗️ Architecture

### Location Collection Flow

1. User starts tracking → `MainActivity` starts `LocationTrackingService`
2. Service requests location updates via `FusedLocationProviderClient`
3. Location updates arrive via `LocationCallback`
4. `SaveLocationUseCase` validates location and checks for duplicates
5. `LocationRepository` saves to Room database with `isSynced = false`
6. If online, attempts immediate sync; otherwise queues for later

### Sync Flow

1. `NetworkMonitor` detects network connectivity via `NetworkCallback`
2. `MainApplication` observes network state changes
3. When network becomes available → `SyncScheduler` enqueues WorkManager job
4. `LocationSyncWorker` fetches pending locations in FIFO order (`ORDER BY timestamp ASC`)
5. Uploads locations in batches (100 records) to Firebase
6. On success → `markAsSynced()` updates database
7. On batch failure → falls back to individual record sync
8. WorkManager handles retries with exponential backoff

## 💾 Offline Storage

Room database stores location data with the following schema:

```kotlin
@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val speed: Float?,
    val timestamp: Long,
    val isSynced: Boolean = false
)
```

**Key Points:**
- New locations saved with `isSynced = false`
- Pending locations queried with `WHERE isSynced = 0 ORDER BY timestamp ASC` (FIFO)
- After successful upload, `markAsSynced()` sets `isSynced = 1`
- Cleanup removes synced records older than 30 days
- Uses `OnConflictStrategy.ABORT` to prevent duplicates

## 🔄 Sync Mechanism

### Network Detection

- `NetworkMonitor` uses `ConnectivityManager.NetworkCallback`
- Listens to `onAvailable()`, `onLost()`, `onCapabilitiesChanged()` events
- Exposes `isOnline` StateFlow observed by `MainApplication`

### Sync Execution

- WorkManager job scheduled with `NetworkType.CONNECTED` constraint
- `LocationSyncWorker` processes all pending records in batches (100)
- FIFO order enforced via `ORDER BY timestamp ASC`
- Firebase `updateChildren()` for atomic batch writes
- Batch failures trigger individual record sync for partial success

### Retry Behavior

- Exponential backoff (30s initial delay, max 10 attempts)
- `Result.retry()` for transient failures
- `Result.failure()` after max retries or permanent failures
- Continues until all pending records are processed

## 🔋 Background Reliability

**Foreground Service:**
- `LocationTrackingService` declared with `foregroundServiceType="location"`
- `startForeground()` with persistent notification
- Returns `START_STICKY` - system restarts service if killed
- Location updates continue in background via `LocationCallback`

**Database & Threading:**
- Operations on `Dispatchers.IO` (non-blocking)
- Uses `SupervisorJob()` so one failure doesn't cancel others

**WorkManager Sync:**
- Persists work requests (survives app kills)
- Respects system constraints (battery, network)
- Auto-retries with backoff
- Network constraint prevents wasted battery

## 🌐 API Contract

**Endpoint:** Firebase Realtime Database  
**Path:** `locations/{employeeId}`  
**Method:** `updateChildren()` (PATCH operation)

**Request Structure:**
```
locations/{employeeId}/{firebaseGeneratedKey}
  - latitude: Double
  - longitude: Double
  - accuracy: Float
  - speed: Float? (nullable)
  - timestamp: Long
```

**Sample Payload:**
```json
{
  "locations": {
    "EMP001": {
      "-Nx1y2z3a4b5c": {
        "latitude": 37.7749,
        "longitude": -122.4194,
        "accuracy": 15.5,
        "speed": 5.2,
        "timestamp": 1704067200000
      }
    }
  }
}
```

**Success:** Records marked as synced in local database  
**Failure:** Retries on transient failures; stops on permanent failures  
**Employee ID:** Must match `^[A-Z0-9]+$` (currently `"EMP001"` in `LocationConfig.EMPLOYEE_ID`)

## ⚙️ Configuration

Key configuration constants in `LocationConfig`:

- `UPDATE_INTERVAL_MS` - Location update interval (default: 10 seconds)
- `EMPLOYEE_ID` - Employee identifier for Firebase (default: `"EMP001"`)
- `MAX_SYNC_BATCH_SIZE` - Batch size for sync operations (default: 100)
- `MAX_SYNC_RETRY_ATTEMPTS` - Maximum retry attempts (default: 10)
- `SYNCED_DATA_RETENTION_DAYS` - Data retention period (default: 30 days)

