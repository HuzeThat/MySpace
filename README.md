# MySpace — Intelligent Cloud Storage & Backup Manager

**MySpace** is a modern Android cloud storage, file management, and automated backup application. Built with an MVVM architecture, it combines local file organization, encrypted security, media viewing, and cloud synchronization into a clean, responsive Material Design interface.

---

## ✨ Key Features

* **📁 Comprehensive File & Folder Management:** Browse, organize, sort, and manage documents, photos, and videos with both list and grid view modes.
* **☁️ Automated Cloud Backup & Sync:** Schedule background cloud backups using `WorkManager` (`CloudBackupWorker`) and sync metadata in real time via Firebase Firestore.
* **🧹 AI Storage Cleaner:** Analyze device storage with interactive bar and pie charts (`StorageBarChartView`, `StoragePieChartView`) and clean up redundant files.
* **🔒 Privacy & Security:** Built-in passkey/password protection, cryptographic file utilities (`CryptoUtils`), and user authentication (`AuthManager`).
* **🔗 Seamless Sharing & Collaboration:** Generate shareable links, invite collaborators to folders, and share access via QR codes (`QRCodeUtils`).
* **🖼️ Built-in Media & Document Viewers:** Preview photos, videos, and documents directly inside the app (`MediaViewerActivity`, `DocumentViewerActivity`).
* **📱 Adaptive UI:** Supports phones and tablets with responsive layouts (`layout-sw600dp`), navigation rails, and dark/light themes.

---

## 🏗️ Architecture & Tech Stack

This project follows the **MVVM (Model-View-ViewModel)** architectural pattern for clean separation of concerns and lifecycle awareness:

* **Language:** Java & Kotlin (Gradle Kotlin DSL)
* **UI & Navigation:** XML Layouts, Material Components, Jetpack Navigation (`nav_graph.xml`), ViewBinding / LiveData
* **Local Persistence:** Room Database (`AppDatabase`, DAOs, and Entities for offline caching of files, folders, and backup points)
* **Cloud & Backend:** Firebase Authentication, Cloud Firestore (`FirestoreSyncService`), and Cloud Storage (`CloudStorageManager`)
* **Background Processing:** Android Jetpack `WorkManager` (`BackupScheduler`, `CloudBackupWorker`)
* **Custom Visualizations:** Custom Canvas views for storage analytics (`StoragePieChartView`, `StorageBarChartView`)

---

## 📂 Project Structure

```text
MySpace/
├── app/                        # Base application module
└── myspace/                    # Core MySpace feature module
    └── src/main/java/com/example/myspace/
        ├── adapter/            # RecyclerView adapters (Files, Media, Backups)
        ├── data/
        │   ├── database/       # Room database & DAO interfaces
        │   ├── entity/         # Database entities (File, Folder, Backup)
        │   └── repository/     # Data repositories (Single source of truth)
        ├── service/            # Auth, Cloud Storage, Firestore Sync, Cleaner & MediaStore services
        ├── ui/                 # Activities, Fragments & Dialogs (Home, Files, Photos, Backup, Profile)
        ├── util/               # Crypto, QR Code, File, Storage & Permission helpers
        ├── view/               # Custom storage chart views
        ├── viewmodel/          # MVVM ViewModels
        └── worker/             # Background cloud backup workers
```

---

## 🚀 Getting Started

### Prerequisites
* **Android Studio** (Ladybug or newer recommended)
* **JDK 17+**
* **Android SDK** (API 24+ minimum)
* A **Firebase Project** (with Authentication, Firestore, and Storage enabled)

### Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com
   cd MySpace
   ```

2. **Configure Firebase:**
    * Create a project in the [Firebase Console](https://google.com).
    * Register an Android app with your package name (`com.example.myspace`).
    * Download the `google-services.json` file and place it inside the `myspace/` (and/or `app/`) module directory.

3. **Build and Run:**
    * Open the project in Android Studio.
    * Let Gradle sync the dependencies (`libs.versions.toml`).
    * Select the **`myspace`** run configuration and deploy to an emulator or physical Android device.

---

## 🤝 Contributing

Contributions, issues, and feature requests are welcome! Feel free to fork the repository and submit a pull request.

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.