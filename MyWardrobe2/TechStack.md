# My Wardrobe - Tech Stack (Android/Java)

This document outlines the proposed technology stack for the "My Wardrobe" Android application, developed using Java.

## Core Technologies

*   **Programming Language:** Java
*   **Platform:** Android SDK (Targeting API Level 29+ / Android 10+)
*   **Build Tool:** Gradle

## Architecture & UI

*   **Architecture Pattern:** Model-View-ViewModel (MVVM)
    *   Leverages Android Jetpack components for lifecycle awareness and UI state management.
*   **UI Toolkit:**
    *   Android XML Layouts
    *   Activities & Fragments
    *   RecyclerView / GridView (For displaying clothes and potentially the grid itself)
    *   Custom Views (For the interactive wardrobe grid editor)
    *   Android Drag and Drop Framework
*   **UI State Management:** Android ViewModel & LiveData
    *   Ensures UI state survives configuration changes and data flows reactively.

## Data Management

*   **Local Database:** Room Persistence Library
    *   Provides an abstraction layer over SQLite for robust local data storage (wardrobe structure, clothing details, cell assignments).
*   **JSON Handling:** Gson
    *   For parsing/serializing the wardrobe model for saving/exporting as specified in PRD (FR02).

## Image Handling

*   **Image Loading & Caching:** Glide
    *   Efficiently loads, caches, and displays images (thumbnails, fullscreen photos).
*   **Camera Integration:** CameraX API
    *   Modern API for accessing camera features (FR05 - Adding clothes via photo).
*   **Gallery Integration:** Android Storage Access Framework / Intent (`ACTION_GET_CONTENT` / `ACTION_OPEN_DOCUMENT`)
    *   For selecting images from the device gallery (FR05).

## Background Processing & Concurrency

*   **Asynchronous Operations:** RxJava 3
    *   Manages background threads for database operations, image processing, and other long-running tasks to keep the UI responsive.

## Machine Learning

*   **Background Removal:** ML Kit Selfie Segmentation
    *   Integrates Google's ML capabilities for automatic background removal from clothing photos (FR05).

## Dependency Injection

*   **DI Framework:** Hilt (or Dagger 2)
    *   Manages dependencies throughout the application, improving testability and maintainability. Hilt is recommended for ease of use in Android.

## Justification

This stack leverages modern Android development practices and Jetpack libraries while adhering to the Java language constraint.
*   **MVVM, ViewModel, LiveData:** Promotes a structured, testable, and maintainable codebase.
*   **Room:** Simplifies database interactions.
*   **Glide:** Optimizes image loading performance.
*   **CameraX & ML Kit:** Directly address specific functional requirements (FR05).
*   **RxJava:** Handles asynchronous tasks effectively in a Java context.
*   **Hilt:** Simplifies dependency injection setup.
*   **Compatibility & Size:** Chosen libraries are well-maintained, widely used, and generally efficient, helping meet the non-functional requirements (Compatibility Android 10+, APK Size < 15MB). 