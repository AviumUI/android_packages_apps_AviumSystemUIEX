# AviumAppSelector

A reusable Material Design 3 Expressive app selector `android_library` module supporting:

- **Four visual styles** (`AppSelectorStyle`):
  - `FULLSCREEN`: Collapsible `LargeTopAppBar` + AOSP Settings Expressive back button.
  - `FLOATING_BLUR`: Centered rounded floating window with cross-window blur and header badge/close button.
  - `DIALOG`: MD3 Expressive modal dialog with headline header, search bar, app list, and cancel button (also available via `AppSelectorDialog`).
  - `EMBEDDED`: Chrome-less selector body for embedding inside custom Scaffolds, BottomSheets, or Tabs.
- **Three selection behaviors** (`AppSelectionBehavior`):
  - `SinglePick`: Tap any app to immediately pick/launch it.
  - `SingleSelect`: Highlights the currently selected app with a radio button and auto-scrolls to it; tap any app to select it immediately.
  - `MultiSelect`: Selected/All sections with optional max count, drag-to-reorder + accessibility move actions, and either profile-aware `selectionKey` or `packageName` deduplication.
- **Profile-aware**: Main space, Cloned apps, and Private space (with create/unlock/lock cards & live broadcast updates), Hanzi-to-Pinyin sorting, search bar, and scrubbing alphabet rail with floating preview bubble.

## Integration (`Android.bp`)

```bp
android_app {
    name: "MyAviumApp",
    static_libs: [
        "AviumAppSelector",
    ],
}
```

## Usage

### 1. ActivityResultContract (zero boilerplate)

```kotlin
private val appSelectorLauncher = registerForActivityResult(AppSelectorContract()) { result ->
    val keys = result?.selectedKeys ?: return@registerForActivityResult
    // Persist or handle selected keys
}

// Launch fullscreen multi-select with drag reorder:
appSelectorLauncher.launch(
    AppSelectorRequest(
        title = "Select Apps",
        style = AppSelectorStyle.FULLSCREEN,
        maxSelection = 5,
        allowReorder = true,
        initialSelection = currentSelection,
    )
)

// Launch floating blur single-pick window:
appSelectorLauncher.launch(
    AppSelectorRequest(
        title = "Open App",
        style = AppSelectorStyle.FLOATING_BLUR,
        singlePick = true,
    )
)
```

### 2. Subclass `BaseAppSelectorActivity` (custom persistence / launch hooks)

```kotlin
class MyAppSelectionActivity : BaseAppSelectorActivity() {
    override fun provideSelectorConfig() = AppSelectorConfig(
        title = getString(R.string.my_title),
        style = AppSelectorStyle.FULLSCREEN,
        behavior = AppSelectionBehavior.MultiSelect(maxCount = 5, allowReorder = true),
    )

    override fun loadInitialSelection(): List<String> = myStore.load()

    override fun onSelectionChanged(selectedKeys: List<String>) {
        myStore.save(selectedKeys)
    }
}
```

### 3. Direct Compose Embedding (`AppSelectorScreen`)

```kotlin
AppSelectorTheme {
    AppSelectorScreen(
        config = AppSelectorConfig(
            style = AppSelectorStyle.EMBEDDED,
            behavior = AppSelectionBehavior.SinglePick,
        ),
        onAppPicked = { app -> /* handle picked SelectableApp */ },
    )
}
```
