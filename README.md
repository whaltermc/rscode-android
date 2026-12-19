# RSCode for Android

A native Android code editor that brings the RSCode workflow to phones and tablets. It is built with Kotlin, Jetpack Compose and Material 3. It has no network permission and sends no telemetry.

> **What this port is.** The upstream [RSCode](https://github.com/rokartur/rscode) is a desktop Rust/GPUI application. It reads a VS Code checkout and runs VS Code's extension host on Bun/Node. It has no Android target. This project is an independent Android companion that ported the parts that make sense on a touch screen: projects, a file explorer, tabs, a syntax-highlighted editor, workspace search, find and replace, a command palette and quick commands. It does **not** run the Rust engine, VS Code extensions, a real shell or compilers.

| Projects | Editor |
| --- | --- |
| ![Projects screen](app/screenshots/home_light.png) | ![Editor with a Rust file open](app/screenshots/workspace_light.png) |
| **Search** | **Settings** |
| ![Search results with highlighted matches](app/screenshots/search_light.png) | ![Settings screen](app/screenshots/settings_light.png) |

More renders: [dark editor](app/screenshots/workspace_dark.png) · [tablet layout](app/screenshots/workspace_wide_light.png). The screenshots were rendered from the Compose UI on the JVM with Robolectric native graphics. I did not run the APK on a physical device or an Android emulator in this environment.

## Features

### Projects and files

- **Projects tab** with a recent-project card, quick actions and a built-in **RSCode Tour** sample project on first launch.
- **New project** from five templates: Empty, Web app, Python script, Rust CLI and Kotlin starter.
- **Open folder** from device storage through Android's Storage Access Framework. RSCode reads and writes that folder in place. The permission is kept across restarts when the provider allows it.
- **Explorer** with a file filter, file-type icons, collapsible folders, dirty-file dots and per-item menus: new file or folder here, rename and delete.
- Project actions: open, delete (internal projects), remove from RSCode (device folders are not touched), project info and refresh.
- Open tabs and the active tab are restored when you reopen a project. Internal projects are stored in the app's private folder.

### Editor

- Tabbed editing with add, switch and close actions. Dirty tabs ask before closing and before leaving a project.
- Syntax highlighting for 14 languages: Kotlin, Rust, JavaScript, TypeScript, Python, HTML, CSS, JSON, Markdown, Shell, TOML, YAML, Java and C/C++. Plain text is also supported.
- Line numbers, current-line number highlight, adjustable font size (12–22 pt), tab size (2, 4 or 8 spaces) and word wrap.
- Auto-closing brackets and quotes, skipping over an existing closing bracket, and smart indentation on a new line inside a block.
- Undo and redo with typing bursts grouped into single steps. Duplicate line and toggle line comment are in the command palette.
- **Find and replace** on the active file: next, previous, match case, replace one and replace all.
- **Symbol bar** above the soft keyboard with coding keys, Tab, undo and redo. It appears only while the keyboard is open and can be turned off in Settings.
- Hardware keyboard shortcuts: `Ctrl+S` saves all, `Ctrl+F` opens find and replace, and `Tab` inserts spaces to the next tab stop.
- Status bar with language, cursor line and column, tab size and UTF-8.

### Search, commands and quick console

- **Search tab** and **Search in project** sheet: case-sensitive search, regular expression search, match counts per file, highlighted snippets and tap-to-open at the matching line. Search reads files up to 512 KB and shows up to 300 matches.
- **Command palette** with 19 actions: save all, find and replace, go to file, search, new file or folder, word wrap, font size, switch theme, line numbers, undo and redo, duplicate line, toggle comment, close tab, console, refresh and close project.
- **Built-in console** with `help`, `ls`, `tree`, `cat`, `open`, `new`, `pwd`, `stats`, `echo`, `date` and `clear`. It reads and writes project files. It does not start a shell process, so it is not a terminal replacement.

### Android-first interface

- Material 3 with rounded cards, tonal surfaces, large touch rows and edge-to-edge system bars.
- **Dynamic color** (Material You) on Android 12 and newer, on by default. Turn it off in Settings to use the RSCode orange palette.
- System, Light and Dark themes.
- Phones use a **bottom navigation bar** and **modal bottom sheets** for Explorer, Search, Console and Commands. The bottom bar hides while the keyboard is open so the editor and symbol bar get the space.
- Tablets and wide windows (840 dp or wider) use a **navigation rail** and a **two-pane workspace** with the tool of your choice beside the editor.
- Android back is handled by the app: from Search or Settings it returns to Projects, and from a project it asks to save unsaved files.
- The launcher icon is a vector adaptive icon with a monochrome layer for themed icons.

### Settings

- Theme: System, Light or Dark.
- Material You colors on or off (greyed out before Android 12).
- Font size, tab size, word wrap, line numbers, auto-close brackets and the symbol bar.

## Architecture

```
app/src/main/java/com/rokartur/rscode/mobile/
├── MainActivity.kt              Edge-to-edge activity and Compose entry point
├── data/
│   ├── Models.kt                Projects, files, tabs, search matches, settings
│   ├── ProjectTemplates.kt      Starter templates and the RSCode Tour sample
│   ├── ProjectStore.kt          SharedPreferences storage for projects and sessions
│   ├── SettingsStore.kt         SharedPreferences storage for settings
│   └── WorkspaceRepository.kt   Internal files and Storage Access Framework access
├── editor/
│   ├── Language.kt              File type detection and language metadata
│   ├── SyntaxTokenizer.kt       Dependency-free tokenizer for 14 languages
│   └── EditorEngine.kt          Find, replace, comment, duplicate, indent, smart typing
└── ui/
    ├── RscodeApp.kt             Theme, root tabs, adaptive navigation, snackbars
    ├── AppViewModel.kt          State, project and tab operations, search, console
    ├── theme/                   Material 3 color schemes and editor palettes
    ├── components/              Editor, explorer, search, console, commands, dialogs
    ├── sheets/                  Find and replace bottom sheet
    └── screens/                 Home, Workspace, Search and Settings
```

Key design points:

- `AppViewModel` owns project, tab, tree, console and settings state. Compose screens read it through snapshot state.
- `WorkspaceRepository` is the only code that touches the file system. Paths are project-relative and validated so they cannot leave the project folder. Internal projects use app-private storage. Device folders use `DocumentFile` from AndroidX.
- `EditorEngine` and `SyntaxTokenizer` are plain Kotlin with no Android dependency, so they are tested on the JVM.
- The editor is a Compose `BasicTextField` with a syntax-highlighting visual transformation, a line-number gutter and external scroll states. Files larger than 1.5 MB are not opened. The skipped folders are `.git`, `.gradle`, `.idea`, `node_modules`, `build`, `target`, `dist`, `__pycache__`, `.dart_tool` and `.next`.

## Build and install

Requirements:

- JDK 17
- Android SDK Platform 35 and Build-Tools 35.0.0
- `ANDROID_HOME` set, or a `local.properties` with `sdk.dir=...`

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The app supports Android 8.0 (API 26) and newer and targets Android 15 (API 35).

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It is signed with the debug key and is not a Play Store release build. There is no release keystore in this repository.

### Continuous integration

The workflow in [.github/workflows/android.yml](.github/workflows/android.yml) runs on every push to `main`, on pull requests to `main`, and on manual runs from the **Actions** tab. It does three things:

1. Runs the unit and screenshot tests.
2. Builds the debug APK.
3. Uploads the APK, the test report and the rendered screenshots as workflow artifacts.

To download a build, open the successful run in the **Actions** tab and download the `rscode-android-debug-apk` artifact.

### Tests

```sh
./gradlew :app:testDebugUnitTest
```

- 26 plain JVM tests cover the editing engine, smart typing, syntax highlighting, language detection, templates and tab state.
- 6 Robolectric/Roborazzi screenshot tests render Home, the editor in light and dark themes, Search with results, Settings and the tablet layout. They write PNG files to `app/screenshots/`.

On a machine with 4 GB of RAM, run the tests and `assembleDebug` as separate Gradle commands. Running both in one invocation can run out of memory.

## Scope and known limits

- No real terminal, compiler, runtime, debugger or Git source-control panel. Templates contain runnable code for a computer, but the Android app only edits them.
- No VS Code extensions, extension host or extension gallery.
- No AI features, accounts, cloud sync or networking. The app has no `INTERNET` permission.
- Folder access through Storage Access Framework depends on the provider. Some providers do not keep write permission or do not support every file operation. External trees are capped at 1,500 items and 10 folder levels so the UI stays responsive.
- Deleting an internal project removes its files from the app's private storage. Closing a dirty tab, deleting a file or leaving a project with unsaved edits asks for confirmation. Removing an external project from the Home screen does not change files on the device.

## Credits and license

This Android app is an independent companion to [rokartur/rscode](https://github.com/rokartur/rscode). All app code and UI here are new. RSCode's name, icon concept and sample product ideas come from the upstream project by Artur Rok.

- Upstream RSCode is Apache-2.0. See [LICENSE.txt](LICENSE.txt) and [NOTICE.txt](NOTICE.txt).
- Not affiliated with Microsoft. Visual Studio Code is a trademark of Microsoft.
