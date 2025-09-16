# My Wardrobe - Implementation Plan

This document outlines the step-by-step implementation plan for the "My Wardrobe" Android application, focusing on small, testable increments.

**Assumptions:**
*   Tech Stack: As defined in `TechStack.md` (Java, MVVM, Room, Hilt, Glide, CameraX, ML Kit, etc.)
*   Target Platform: Android 10+ (API 29+)

---

## Phase 1: Project Setup & Core Architecture

**Goal:** Establish the basic project structure, dependencies, and architectural pattern.

*   **Step 1.1: Initialize Android Project**
    *   Action: Create a new Android project using Android Studio, select Java, set Minimum SDK to 29.
    *   Test: Build and run the empty template application on an emulator or device.
*   **Step 1.2: Add Core Dependencies**
    *   Action: Add Gradle dependencies for Jetpack (Core, AppCompat, Activity, Fragment, ViewModel, LiveData), Material Components, and ConstraintLayout.
    *   Test: Sync Gradle project, build successfully.
*   **Step 1.3: Setup MVVM Base Structure**
    *   Action: Define base classes or conventions for Activities, Fragments, and ViewModels if desired (optional, but can enforce consistency).
    *   Test: N/A (Structural setup).
*   **Step 1.4: Setup Hilt for Dependency Injection**
    *   Action: Add Hilt Gradle dependencies and plugin. Create an `Application` class annotated with `@HiltAndroidApp`. Annotate `MainActivity` with `@AndroidEntryPoint`.
    *   Test: Build successfully. Create a simple test class, provide it via a Hilt module, inject it into `MainActivity`, and verify it's not null during `onCreate`.
*   **Step 1.5: Setup Room Persistence Library**
    *   Action: Add Room Gradle dependencies (runtime, compiler, ktx). Define an empty `AppDatabase` class extending `RoomDatabase`, annotated with `@Database`. Create a Hilt module to provide the `AppDatabase` instance.
    *   Test: Build successfully. Inject `AppDatabase` into `MainActivity` using Hilt and verify it's not null.

---

## Phase 2: Wardrobe Data Model & Persistence

**Goal:** Define how the wardrobe structure is stored and retrieved locally.

*   **Step 2.1: Define `Cell` Data Entity**
    *   Action: Create a `Cell` data class annotated with `@Entity`. Include fields like `id` (Primary Key), `gridId` (Foreign Key concept), `row`, `col`, `rowSpan`, `colSpan`.
    *   Test: Unit test the entity definition (field validation if any).
*   **Step 2.2: Create Room `CellDao`**
    *   Action: Create a `CellDao` interface annotated with `@Dao`. Define methods: `insertAll(List<Cell>)`, `update(Cell)`, `delete(Cell)`, `getCellsByGridId(int gridId): List<Cell>`, `clearGrid(int gridId)`. Add the `Cell` entity and `CellDao` to the `AppDatabase` definition.
    *   Test: Write instrumentation tests (using an in-memory Room database) to verify each DAO operation (insert, retrieve, update, delete).
*   **Step 2.3: Implement Repository for Wardrobe Grid Data**
    *   Action: Create `WardrobeRepository` interface and its implementation (`WardrobeRepositoryImpl`). Inject `CellDao` via Hilt. Implement methods like `saveGridState(int gridId, List<Cell>)`, `loadGridState(int gridId): List<Cell>`. Handle threading for DB operations (e.g., using RxJava or simple background threads initially).
    *   Test: Unit test the Repository logic, mocking the `CellDao`.
*   **Step 2.4: Implement JSON Serialization/Deserialization for Wardrobe Grid (FR02)**
    *   Action: Add Gson dependency. Create utility functions/service to convert a `List<Cell>` (representing a grid state) to/from a JSON string.
    *   Test: Unit test serialization (List<Cell> to JSON) and deserialization (JSON to List<Cell>) logic with sample grid data.

---

## Phase 3: Basic Wardrobe Grid UI (Read-only)

**Goal:** Display a persisted wardrobe grid structure visually.

*   **Step 3.1: Create `WardrobeViewModel`**
    *   Action: Create a `WardrobeViewModel` extending `ViewModel`, annotated with `@HiltViewModel`. Inject `WardrobeRepository`. Expose `LiveData<List<Cell>>` for the current grid state. Implement a method to load the grid state (e.g., `loadGrid(gridId)`), updating the LiveData.
    *   Test: Unit test ViewModel logic, mocking the Repository. Verify LiveData updates upon loading.
*   **Step 3.2: Create `WardrobeFragment` Layout (XML)**
    *   Action: Create `fragment_wardrobe.xml`. Add a container (e.g., `FrameLayout` or `ConstraintLayout`) that will hold the dynamically generated cell views.
    *   Test: Preview layout in Android Studio.
*   **Step 3.3: Implement `WardrobeFragment` Observation**
    *   Action: Create `WardrobeFragment`, annotate with `@AndroidEntryPoint`. Get the `WardrobeViewModel` instance. Observe the grid state `LiveData`.
    *   Test: Add logging. In the ViewModel, load a hardcoded/test grid state. Run the app and verify the fragment logs the received cell list.
*   **Step 3.4: Implement Grid Drawing Logic**
    *   Action: In the `WardrobeFragment`'s observer callback, clear previous cell views from the container. Iterate through the received `List<Cell>`. For each cell, create a simple View (e.g., `MaterialCardView` or a custom View), set its background, and add it to the container, positioning/sizing it based on `row`, `col`, `rowSpan`, `colSpan` (likely requires calculations within the container, potentially using `ConstraintLayout` programmatically or a custom `ViewGroup`).
    *   Test: Manually test by loading a known grid state (e.g., a 2x2 grid with one 1x2 merged cell) and verifying it renders correctly on screen.

---

## Phase 4: Wardrobe Grid Editing

**Goal:** Allow users to create, modify (merge/split), and save the grid structure.

*   **Step 4.1: Implement Grid Creation UI (FR01)**
    *   Action: Create a simple UI (e.g., a dialog or separate screen) to input dimensions (1x1 to 10x10). On confirmation, generate the initial `List<Cell>` (all 1x1 cells) and save it using `WardrobeViewModel`/`WardrobeRepository`. Navigate to/refresh the `WardrobeFragment`.
    *   Test: Unit test the grid generation logic. UI test: Create grids of various valid sizes (1x1, 10x10, 5x3), verify they are saved and displayed correctly. Test invalid inputs.
*   **Step 4.2: Implement Cell Selection UI**
    *   Action: Add click listeners to the dynamically created cell views in `WardrobeFragment`. Maintain selection state (e.g., in the ViewModel or Fragment). Visually indicate selected cells (e.g., change border or background). Implement multi-select logic if needed for merging.
    *   Test: UI test: Tap cells, verify visual feedback. Tap multiple cells, verify selection state is tracked correctly.
*   **Step 4.3: Implement Cell Merging Logic**
    *   Action: Add a "Merge" button/option in the UI, enabled when valid adjacent cells are selected. In `WardrobeViewModel`, add a method `mergeCells(List<Cell> selectedCells)`. Implement the logic to calculate the properties of the new merged cell and remove the original cells. Update the state via Repository.
    *   Test: Unit test the core merging logic (input: list of adjacent cells, output: updated list). UI test: Select adjacent cells, tap merge, verify the display updates correctly and the change persists after restarting the app. Test invalid selections (non-adjacent, single cell).
*   **Step 4.4: Implement Cell Splitting Logic**
    *   Action: Add "Split Vertical" / "Split Horizontal" buttons/options, enabled when a single cell with `rowSpan > 1` or `colSpan > 1` is selected. In `WardrobeViewModel`, add `splitCell(Cell cellToSplit, Orientation orientation)`. Implement logic to calculate the properties of the new split cells and replace the original cell. Update the state via Repository.
    *   Test: Unit test the core splitting logic. UI test: Merge some cells, then select the merged cell, tap split, verify display updates and persistence. Test splitting non-splittable cells.
*   **Step 4.5: Implement Grid Reset (Structure Preservation)**
    *   Action: Add a "Reset Contents" button/option. Implement logic in ViewModel/Repository to clear associated clothing items from cells (future step) but *not* modify the `Cell` entities themselves. (For now, this step might just be a placeholder button).
    *   Test: N/A until clothing is implemented. Later: UI test - Add clothes, modify grid, reset, verify clothes are gone but structure remains.

---

## Phase 5: Clothing Data Model & Persistence

**Goal:** Define how clothing items are stored and linked to wardrobe cells.

*   **Step 5.1: Define `ClothingItem` Data Entity**
    *   Action: Create a `ClothingItem` data class annotated with `@Entity`. Include fields like `id` (Primary Key), `name` (String), `imageUri` (String - storing the URI), `assignedCellId` (Int?, Nullable Foreign Key referencing `Cell.id`). Add `indices` for `assignedCellId`.
    *   Test: Unit test the entity definition.
*   **Step 5.2: Create Room `ClothingItemDao`**
    *   Action: Create `ClothingItemDao` interface (`@Dao`). Define methods: `insert(ClothingItem)`, `update(ClothingItem)`, `delete(ClothingItem)`, `getClothingItem(int id): ClothingItem`, `getAllClothing(): List<ClothingItem>`, `getClothingInCell(int cellId): List<ClothingItem>`, `getUnassignedClothing(): List<ClothingItem>`, `updateCellAssignment(int clothingId, Integer cellId)`. Update `AppDatabase` definition.
    *   Test: Write instrumentation tests for DAO operations using an in-memory DB.
*   **Step 5.3: Implement Repository for Clothing Data**
    *   Action: Create `ClothingRepository` interface and implementation. Inject `ClothingItemDao`. Implement methods mirroring DAO operations, handling threading.
    *   Test: Unit test Repository logic, mocking DAO.

---

## Phase 6: Adding Clothes

**Goal:** Allow users to add clothing items via camera or gallery, including background removal.

*   **Step 6.1: Setup CameraX & Permissions**
    *   Action: Add CameraX dependencies. Request `CAMERA` permission using `ActivityResultLauncher`. Implement basic camera preview display in a dedicated Activity/Fragment.
    *   Test: Run app, grant permission, verify camera preview appears.
*   **Step 6.2: Implement Photo Capture (CameraX)**
    *   Action: Add a capture button to the camera preview UI. Use CameraX `ImageCapture` use case to take a picture. Save the captured image file to app-specific internal storage (using `FileProvider` if exposing URI).
    *   Test: Take a photo, verify the image file exists in the app's storage directory using Device File Explorer.
*   **Step 6.3: Implement Gallery Image Selection**
    *   Action: Add a "Select from Gallery" button. Use `ActivityResultLauncher` with `Intent.ACTION_GET_CONTENT` (type "image/*"). In the result callback, get the image URI. Copy the image stream to a new file in app-specific internal storage for consistency.
    *   Test: Select an image from the gallery, verify a copy exists in the app's storage.
*   **Step 6.4: Setup ML Kit Selfie Segmentation**
    *   Action: Add `com.google.mlkit:segmentation-selfie` dependency. Initialize `Segmenter` options (e.g., `STREAM_MODE`).
    *   Test: Build successfully.
*   **Step 6.5: Implement Background Removal Logic (FR05)**
    *   Action: Create a processing utility/service. Input: Image URI (from camera/gallery). Load image into `InputImage`. Process with the ML Kit `Segmenter`. Get the confidence mask. Create a new Bitmap, iterating pixel by pixel: if the mask confidence for a pixel is high, copy the original pixel; otherwise, set it to transparent (or a solid color). Save the resulting Bitmap to a new file in app storage. Handle potential errors.
    *   Test: Unit test with sample images/masks if feasible. Integration test: Capture/select an image, trigger processing, verify the output image has the background removed/transparent (check via Device File Explorer).
*   **Step 6.6: Create "Add Clothing Item" UI**
    *   Action: Create an Activity/Fragment. Include an `ImageView` for preview, `EditText` for name, buttons for "Take Photo", "Select Gallery", "Save". Trigger camera/gallery intents (Steps 6.2, 6.3). On image return, trigger background removal (Step 6.5). Display the processed preview image.
    *   Test: UI test: Navigate through the flow - take photo/select gallery, see preview update after processing, enter name.
*   **Step 6.7: Implement Save Clothing Item Logic**
    *   Action: Create `AddClothingViewModel`. Inject `ClothingRepository`. Add a `saveClothing(name, processedImageUri)` method. In the UI, call this method on "Save" click. The ViewModel creates a `ClothingItem` entity (with `assignedCellId = null`) and saves it via the Repository. Close the "Add Clothing" screen on success.
    *   Test: UI test: Add a new item, save it. Verify by querying the database directly (via test code or DB inspector) or by implementing a temporary list view of all clothing items.

---

## Phase 7: Displaying & Assigning Clothes

**Goal:** Show clothing thumbnails in the grid, allow assignment and movement between cells.

*   **Step 7.1: Add Glide Dependency**
    *   Action: Add Glide Gradle dependencies (core, compiler).
    *   Test: Sync Gradle.
*   **Step 7.2: Display Clothing Thumbnails in Cells**
    *   Action: Modify `WardrobeViewModel` to also load clothing items per cell (`Map<Int, List<ClothingItem>>` or similar). Modify `WardrobeFragment`'s grid drawing logic (Step 3.4). For each cell view, check if clothing items are associated. If yes, use Glide to load the first item's `imageUri` into an `ImageView` within the cell view. Handle placeholders and errors.
    *   Test: Manually assign a saved clothing item's `assignedCellId` in the DB. Run the app, verify the thumbnail appears in the correct cell.
*   **Step 7.3: Implement UI for Assigning Clothes to Cells**
    *   Action: Create a way to view unassigned clothes (e.g., a bottom sheet or separate list). Implement logic: Tap an unassigned item, then tap a target cell, OR tap an empty cell, then select from a list of unassigned items. Update the `ClothingItem.assignedCellId` via `ClothingViewModel`/`ClothingRepository`. Refresh the wardrobe view.
    *   Test: UI test: Add an item (it's unassigned), assign it to a cell, verify thumbnail appears and data persists.
*   **Step 7.4: Implement Drag and Drop for Moving Clothes**
    *   Action: Use Android's Drag and Drop framework. Make the `ImageView` holding the clothing thumbnail draggable (start drag operation on long press, passing clothing item ID). Make the cell views drop targets. Handle `ACTION_DROP`: get clothing ID, get target cell ID, update `ClothingItem.assignedCellId` via ViewModel/Repository. Handle dragging out of the grid to unassign (`assignedCellId = null`).
    *   Test: UI test: Drag item from cell A to cell B, verify display and persistence. Drag item from cell to outside the grid area, verify it becomes unassigned. Drag an unassigned item (if displayed separately) onto a cell.
*   **Step 7.5: Implement Clothing Details View**
    *   Action: Create `ClothingDetailActivity/Fragment`. Receive `clothingId` via Intent/Arguments. Load `ClothingItem` via ViewModel/Repository. Display fullscreen image (Glide), Name. Calculate and display Location Path (e.g., "Row X, Col Y") by finding the `Cell` associated with `assignedCellId` (requires loading grid structure too). Navigate to this view on tapping a clothing thumbnail in the grid.
    *   Test: UI test: Tap a thumbnail in the grid, verify the details screen shows the correct image, name, and calculated location path. Test with unassigned items (no location path).

---

## Phase 8: Export, Performance & Final Touches

**Goal:** Implement remaining features, optimize, test thoroughly.

*   **Step 8.1: Implement Wardrobe Preview Export (PNG) (FR03 - Low)**
    *   Action: Add an "Export PNG" button. Implement logic to get a Bitmap representation of the wardrobe grid container view. Save the Bitmap as a PNG file to shared storage using `MediaStore` API (handle storage permissions for relevant Android versions).
    *   Test: Tap export, grant permissions if needed, verify PNG file is created in Pictures/Downloads and accurately represents the current grid view.
*   **Step 8.2: Implement Loading Performance Test (<2s / 100+ items)**
    *   Action: Write a test script or manually add 100+ `ClothingItem` entries and associate them with cells in a moderately complex grid (e.g., 5x5 with merges/splits). Measure the time from `WardrobeFragment` `onViewCreated` to the grid being fully rendered with thumbnails (e.g., using `System.currentTimeMillis` or `Trace`). Ensure data loading happens off the main thread (verify RxJava/threading implementation).
    *   Test: Run the performance test. If >2s, use Android Profiler to identify bottlenecks (DB queries, image loading, view inflation/drawing) and optimize. Re-test.
*   **Step 8.3: Compatibility Testing (Android 10+)**
    *   Action: Test all core features on emulators/devices running API 29, 30, 31, 33+ (or representative versions). Pay attention to permission handling, storage access, and UI rendering differences.
    *   Test: Execute main use cases (add item, edit grid, move item, export) on target API levels.
*   **Step 8.4: Check & Optimize APK Size (<15 MB)**
    *   Action: Enable Proguard/R8 (`minifyEnabled true`, `shrinkResources true`) for release builds. Build a release APK/AAB. Use "Analyze APK" in Android Studio. Identify large dependencies or unused resources. Apply stricter Proguard rules if needed.
    *   Test: Measure release APK size. Iterate on shrinking if necessary.
*   **Step 8.5: Final Testing & Refinement**
    *   Action: Perform comprehensive manual testing of all features, edge cases, and error conditions (no network, low storage, invalid inputs). Fix any remaining bugs. Add Javadoc/comments where needed. Refine UI/UX based on testing feedback.
    *   Test: Execute a full regression test suite (manual or automated).

--- 