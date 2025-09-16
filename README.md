# MyWardrobe - Virtual Wardrobe Management App

<div align="center">
  <img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=java&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/Android_Studio-3DDC84?style=for-the-badge&logo=android-studio&logoColor=white" alt="Android Studio">
  <img src="https://img.shields.io/badge/Material_Design-757575?style=for-the-badge&logo=material-design&logoColor=white" alt="Material Design">
</div>

<div align="center">
  <h3>🎯 A modern Android application for managing your personal wardrobe with AI-powered clothing recognition and intelligent organization tools</h3>
  <p><strong>📚 University Project</strong> - Developed as part of academic coursework</p>
</div>

---

## 📱 Overview

MyWardrobe is a comprehensive virtual wardrobe management system that helps users organize their physical wardrobes through an intuitive digital interface. The app combines modern Android development practices with AI-powered image processing to create a seamless wardrobe organization experience.

### 🎯 Key Features

- **🏗️ Customizable Wardrobe Grids**: Create and modify wardrobe layouts from 1x1 to 10x10 cells
- **📸 Smart Clothing Recognition**: AI-powered image analysis using ML Kit Selfie Segmentation
- **🎨 Advanced Image Processing**: Automatic background removal for clean clothing photos
- **📱 Camera Integration**: Take photos directly or import from gallery
- **🔄 Drag & Drop Interface**: Intuitive item movement between wardrobe cells
- **💾 Local Data Storage**: Secure offline storage using Room database
- **📤 Export Functionality**: Save wardrobe layouts as PNG images
- **🎨 Modern UI/UX**: Material Design 3 with smooth animations

---

## 🛠️ Technology Stack

### Core Technologies
- **Language**: Java 11
- **Platform**: Android SDK (API 29+ / Android 10+)
- **Architecture**: MVVM (Model-View-ViewModel) with Repository pattern
- **Build Tool**: Gradle

### Key Libraries & Frameworks
- **UI Framework**: Android Views with ViewBinding
- **Database**: Room with RxJava3 for reactive programming
- **Dependency Injection**: Hilt (Dagger)
- **Image Processing**: CameraX + ML Kit Selfie Segmentation
- **Image Loading**: Glide for efficient caching
- **Navigation**: Android Navigation Component
- **JSON Handling**: Gson for data serialization

### Architecture Components
- **ViewModel & LiveData**: For UI state management
- **Repository Pattern**: For data abstraction
- **Room Database**: For local data persistence
- **RxJava3**: For asynchronous operations

---

## 📁 Project Structure

```
MyWardrobe/
├── MyWardrobe2/                 # Main Android project
│   ├── app/                     # Application module
│   │   ├── src/main/java/       # Source code
│   │   │   └── com/mywardrobe/
│   │   │       ├── data/        # Data layer (entities, DAOs, repositories)
│   │   │       ├── di/          # Dependency injection modules
│   │   │       ├── ui/          # UI layer (activities, fragments, viewmodels)
│   │   │       └── util/        # Utility classes
│   │   ├── src/main/res/        # Resources (layouts, drawables, strings)
│   │   └── build.gradle         # App-level dependencies
│   ├── build.gradle             # Project-level configuration
│   └── Documentation/           # Project documentation
│       ├── PRD.md              # Product Requirements Document
│       ├── TechStack.md        # Technology overview
│       ├── ImplementationPlan.md # Development roadmap
│       └── ProgressTracking.md # Development progress
└── README.md                    # This file
```

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio**: Arctic Fox or later
- **JDK**: Version 11 or higher
- **Android SDK**: API level 29 (Android 10) or higher
- **Gradle**: Version 7.0 or higher

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/MyWardrobe.git
   cd MyWardrobe/MyWardrobe2
   ```

2. **Open in Android Studio**
   - Launch Android Studio
   - Select "Open an existing project"
   - Navigate to the `MyWardrobe2` folder

3. **Sync and Build**
   ```bash
   ./gradlew build
   ```

4. **Run the app**
   ```bash
   ./gradlew installDebug
   ```

---

## 📱 App Features

### 🏗️ Wardrobe Management
- Create custom grid layouts (1x1 to 10x10)
- Merge and split cells for flexible organization
- Save and load wardrobe configurations
- Export wardrobe layouts as images

### 📸 Clothing Management
- **Camera Integration**: Take photos of clothing items
- **Gallery Import**: Select existing photos
- **AI Background Removal**: Automatic background removal using ML Kit
- **Smart Organization**: Assign items to specific wardrobe cells
- **Drag & Drop**: Move items between cells intuitively

### 💾 Data Management
- **Local Storage**: All data stored securely on device
- **Backup & Restore**: Export/import wardrobe data
- **Performance Optimized**: Fast loading with 100+ items

---

## 🧪 Testing

### Running Tests

```bash
# Unit tests
./gradlew test

# Instrumented tests
./gradlew connectedAndroidTest

# All tests
./gradlew test connectedAndroidTest
```

### Test Coverage
- **Unit Tests**: ViewModels, Repositories, Utilities
- **Instrumentation Tests**: Database operations, UI interactions
- **Performance Tests**: Loading time validation (<2s for 100+ items)

---

## 📊 Performance Metrics

- **Min SDK**: API 29 (Android 10)
- **Target SDK**: API 34 (Android 14)
- **APK Size**: <15 MB (optimized with ProGuard)
- **Loading Performance**: <2 seconds for 100+ clothing items
- **Memory Usage**: Optimized with Glide image caching

---

## 🔧 Development

### Building the App

```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease
```

### Code Style
- Follow Android coding conventions
- Use meaningful variable and method names
- Include Javadoc comments for public methods
- Maintain consistent indentation (4 spaces)

---

## 📚 Documentation

- **[Product Requirements Document](MyWardrobe2/PRD.md)**: Detailed feature specifications
- **[Technical Stack](MyWardrobe2/TechStack.md)**: Technology choices and rationale
- **[Implementation Plan](MyWardrobe2/ImplementationPlan.md)**: Development roadmap
- **[Progress Tracking](MyWardrobe2/ProgressTracking.md)**: Development milestones
- **[Bug Tracking](MyWardrobe2/BugTracking.md)**: Known issues and resolutions


---

## 👨‍💻 Author

Lukasz Lapinski
- GitHub: [@LukaszLapinski](https://github.com/LukaszLapinski)
- LinkedIn: [Lukasz Lapinski](https://www.linkedin.com/in/lukasz-lapinski-kielce/)
- Email: lapinski13@gmail.com

---

## 🙏 Acknowledgments

- **Google ML Kit** for AI-powered image segmentation
- **Android Jetpack** for modern development components
- **Material Design** for UI/UX guidelines
- **University of Brighton** for academic support and guidance

---

## 📈 Future Enhancements

- [ ] Cloud synchronization across devices
- [ ] Weather-based outfit suggestions
- [ ] Social sharing features
- [ ] Advanced search and filtering
- [ ] Wearable device integration
- [ ] Machine learning for style recommendations
