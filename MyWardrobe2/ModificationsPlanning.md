# Wardrobe Redesign - Modifications Planning

This document outlines the planned changes to implement the new multi-wardrobe design.

## I. Data Model Changes

- [X] **1. Create `Wardrobe` Entity:**
    *   Define `Wardrobe.java` in `com.mywardrobe.data.db.entity`.
    *   Fields: `id` (int, PK, autoGenerate), `name` (String), `backgroundImageUri` (String).
    *   Annotate with `@Entity(tableName = "wardrobes")`.
- [X] **2. Update `Cell` Entity:**
    *   Use `wardrobeId` field.
    *   Update `@ColumnInfo(name = "wardrobe_id")`.
    *   Add `@ForeignKey` to `Cell` entity definition linking `wardrobe_id` to `Wardrobe(id)`.
    *   Update `@Index` on `Cell` to use `wardrobe_id`.
    *   Moved to `com.mywardrobe.data.db.entity`.
- [X] **3. Update `ClothingItem` Entity:**
    *   **Decision:** Option A (Implicit link via Cell) chosen.
    *   No schema changes needed.
    *   Moved to `com.mywardrobe.data.db.entity`.
- [X] **4. Update `AppDatabase`:**
    *   Add `Wardrobe.class` to the `@Database` entities array.
    *   Add `public abstract WardrobeDao wardrobeDao();`.
    *   Increment database version number.
    *   Corrected entity imports.
    *   **TODO:** Implement necessary `Migration` if upgrading existing installs (not critical for initial dev).
- [X] **5. Create `WardrobeDao`:**
    *   Define `WardrobeDao.java` in `com.mywardrobe.data.db`.
    *   Annotate with `@Dao`.
    *   Add methods: `insert(Wardrobe)`, `getWardrobeById(int id)`, `getAllWardrobes()`.

## II. DAO/Repository Changes

- [X] **1. Implement `WardrobeDao` Methods.** (Methods added to interface).
- [X] **2. Create `WardrobeRepository` Extension:**
    *   Add methods to `WardrobeRepository` interface for `Wardrobe` operations (`addWardrobe`, `getWardrobeById`, `getAllWardrobes`).
    *   Update `WardrobeRepositoryImpl` to implement these, injecting `WardrobeDao`.
- [X] **3. Update Existing Repository Methods:**
    *   Modify methods in `WardrobeRepository` and `WardrobeRepositoryImpl` to accept/use `wardrobeId` (`saveGridState`, `loadGridState`, `clearGrid`).
    *   Update `CellDao` queries/methods to use `wardrobe_id`.
    *   **(New)** Add methods to `ClothingRepository`/`Impl`/`DAO` to fetch/search clothes within a specific wardrobe (`getClothingItemsForWardrobe`, `searchClothingByNameInWardrobe`).

## III. UI/Navigation Changes

- [X] **1. Create Start Screen (`StartActivity` / `StartFragment`):**
    *   [X] Layout (`fragment_start.xml`): `Spinner`, `Button`, `TextView`.
    *   [X] Fragment (`StartFragment.java`): Handles UI, observes ViewModel, uses `NavController`.
    *   [X] ViewModel (`StartViewModel.java`): Fetches wardrobes, exposes `LiveData`, handles navigation events.
    *   [X] Adapter (`ArrayAdapter<String>`): Used in fragment.
- [ ] **2. Create Add Wardrobe Screen (`AddWardrobeActivity` / `AddWardrobeFragment`):**
    *   [X] Layout (`fragment_add_wardrobe.xml`): `EditText`, `ImageView`, Buttons (Select/Take Photo, Save).
    *   [X] Fragment (`AddWardrobeFragment.java`): Handles UI, basic listeners/observers, ViewModel connection, image selection/capture logic.
    *   [X] ViewModel (`AddWardrobeViewModel.java`): Manages state, basic save logic, image URI handling.
    *   [ ] **Grid Definition UI:** Requires significant design. Needs custom view development.
- [ ] **3. Refactor Main Wardrobe Screen (`WardrobeFragment` -> `WardrobeViewFragment`?):**
    *   [ ] Rename `WardrobeFragment.java` and `fragment_wardrobe.xml`.
    *   [ ] Modify fragment to accept `wardrobeId` as an argument.
    *   [ ] Update Layout (`fragment_wardrobe_view.xml`): `CoordinatorLayout`, Background `ImageView`, Grid `ConstraintLayout`, Search `View`, Clothing `RecyclerView`.
    *   [ ] Update Fragment (`WardrobeViewFragment.java`): Load wardrobe data/background, update `drawGrid` logic, implement `RecyclerView` (Adapter, LayoutManager), fetch/display wardrobe-specific clothes, implement search listener, observe filtered list, implement cell tap -> bottom sheet, implement list tap -> highlight cell, adapt menus, implement add/delete UI.
    *   [ ] Update ViewModel (`WardrobeViewModel.java`): Adapt `loadWardrobeView` for `wardrobeId`, load `Wardrobe` details, `Cell`s, all `ClothingItem`s for wardrobe, add search query `LiveData`, implement filtering, expose relevant `LiveData`, handle new interactions.
- [X] **4. Update Navigation:**
    *   [X] Modify `MainActivity` layout to host `NavHostFragment`.
    *   [X] Define navigation graph (`nav_graph.xml`): `StartFragment` -> `WardrobeFragment` (passing `wardrobeId`), `StartFragment` -> `AddWardrobeFragment`. (Note: `WardrobeFragment` destination still uses old class name).
- [ ] **5. Update Add/Detail Screens:**
    *   [ ] `AddClothingActivity`/`Fragment`: Needs `wardrobeId` passed to it. Update `AddClothingViewModel.saveClothing` to associate the item with the wardrobe.
    *   [ ] `ClothingDetailActivity`/`Fragment`: May need `wardrobeId` for context.

## IV. ViewModel Changes

- [X] **1. Implement `StartViewModel`:** Basic implementation done.
- [X] **2. Implement `AddWardrobeViewModel`:** Basic implementation with image handling done.
- [ ] **3. Refactor `WardrobeViewModel`:** Adapt to `wardrobeId`, load background, load wardrobe-specific clothes list, add search query `LiveData` and filtering logic, handle new UI interactions.
- [ ] **4. Update `AddClothingViewModel`:** Accept and use `wardrobeId`.
- [ ] **5. Update `ClothingDetailViewModel`:** Potentially accept/use `wardrobeId`.

## V. Dependency Injection (Hilt)

- [X] **1. Update `DatabaseModule`:** Provider for `WardrobeDao` added/verified.
- [X] **2. Update `RepositoryModule`:** Provider for `WardrobeRepository` added/verified.
- [X] **3. Annotate New ViewModels:** `@HiltViewModel` and `@Inject` constructor added to `StartViewModel`, `AddWardrobeViewModel`.

## VI. Outstanding Questions/Decisions

*   Exact UI/UX for defining grid overlay on the background image?
*   Exact UI/UX for displaying clothes when a cell is tapped?
*   Exact UI/UX for adding/deleting clothes in the `WardrobeViewFragment`?
