# RSCode for Android

A native Android code editor with a **real Rust core** and a **VS Code style workspace UI**. Kotlin and Jetpack Compose draw the interface; editing, find and replace, workspace search and syntax highlighting run in Rust (`rust/rscode-core`), cross-compiled with the Android NDK and called through JNI. The app has no network permission and sends no telemetry.

> **What this port is.** The upstream [RSCode](https://github.com/rokartur/rscode) is a desktop Rust/GPUI application. It reads a VS Code checkout and runs VS Code's extension host on Bun/Node, and it has no Android target. This project keeps the two things that define RSCode — Rust at the core and VS Code's layout — in a mobile-sized scope: a native Rust core library (`librscode_core.so`) plus a VS Code style Compose UI. It does **not** run the GPUI desktop shell, VS Code extensions, the extension host, a real terminal or compilers.

| Welcome (Dark+) | Workspace with a Rust file |
| --- | --- |
| ![Welcome page in dark theme](app/screenshots/home_dark.png) | ![VS Code style workspace with src/main.rs open](app/screenshots/workspace_dark.png) |
| **Workspace (Light+)** | **Search in the side bar** |
| ![Workspace in light theme](app/screenshots/workspace_light.png) | ![Side bar search with highlighted matches](app/screenshots/search_dark.png) |
| **Tablet layout** | **Settings panel** |
| ![Wide layout with Explorer and editor side by side](app/screenshots/workspace_wide_light.png) | ![Settings in the side bar](app/screenshots/settings_light.png) |

More render: [light welcome page](app/screenshots/home_light.png). The screenshots were rendered from the Compose UI on the JVM with Robolectric native graphics. I did not run the APK on a physical device or an Android emulator in this environment.

## Features

### Native Rust core

- Crate [`rust/rscode-core`](rust/rscode-core) builds `librscode_core.so` with JNI entry points for `com.rokartur.rscode.mobile.editor.RustCore`.
- **Editing engine in Rust:** find next and previous (with wrap), find from a position, count matches, replace next, replace all, toggle line comment, duplicate lines, indent and unindent lines, line indent lookup and smart typing (auto-close brackets and quotes, skip an existing closing bracket, keep indentation on a new line).
- **Syntax tokenizer in Rust:** the same token rules for 14 languages — Kotlin, Rust, JavaScript, TypeScript, Python, HTML, CSS, JSON, Markdown, Shell, TOML, YAML, Java and C/C++ — ported to `fancy-regex` so look-ahead rules work. Offsets are UTF-16 code units, the same indexing Kotlin strings use.
- **Workspace search:** literal project search calls the Rust `findFrom` operation for each match. Regular expression search still uses Kotlin `Regex` to validate and run user patterns.
- All indices cross JNI as UTF-16 offsets, so non-ASCII text, emoji and selections map correctly.
- Kotlin keeps a fallback implementation of the editing engine and tokenizer for builds without the native library. The status bar and Settings show `Rust core` when the library is loaded.
- The `.so` files are built from source and are not committed. Android builds cross-compile for `arm64-v8a`, `armeabi-v7a`, `x86_64` and `x86`; JVM tests load a host build of the same crate so the tests exercise real Rust code.

### VS Code style interface

- **Title bar** with project name, back action, Save with dirty badge, overflow menu and — on tablets — a centred command-centre style box.
- **Activity bar** on the left: Explorer, Search, Console, Commands, theme toggle and Settings, with the active item marked by a blue accent line.
- **Side bar** (308 dp on wide screens) with an uppercase section header and close button. It hosts Explorer, Search, Console, Commands and Settings.
- **Tabs** in the VS Code style: square tabs, blue top border on the active tab, file-type icon, dirty dot and close button.
- **Editor** with the VS Code Dark+ palette (default) and Light+ palette: `#1e1e1e` editor, `#252526` side bar and tabs, `#333333` activity bar, `#007acc` status bar, `#569cd6` keywords, `#ce9178` strings, `#dcdcaa` functions, `#6a9955` comments. Material You dynamic color is no longer used.
- **Status bar** in blue: Rust core indicator (tap opens Console), cursor line and column, spaces, UTF-8 and language.
- On phones the side bar slides over the editor with a dimmed backdrop; tabs, editor and the keyboard symbol bar stay usable without a bottom navigation bar.
- On tablets and wide windows (840 dp or wider) the activity bar, side bar and editor sit side by side, and the side bar can be closed to give the editor the full width.
- Android back closes the find sheet, then the side panel, then asks to save unsaved files before closing the project.
- Edge-to-edge system bars, status-bar inset handling, 48 dp activity bar targets and a symbol bar above the soft keyboard.

### Projects and files

- **Welcome page** in the VS Code style: start links (New Project…, Open Folder…, Open Rust Tour when the sample is absent) and a recent-project list with per-item menu.
- **Rust first:** the default template and the first template card are **Rust CLI** (Cargo manifest, `src/main.rs`, README). Other templates: Web app, Python script, Kotlin starter and Empty project.
- Built-in **RSCode Tour** sample project on first launch with `src/main.rs`, `src/todo.rs`, `Cargo.toml`, `web/index.html`, `web/styles.css`, `web/app.js` and a README.
- **Open folder** from device storage through Android's Storage Access Framework. RSCode reads and writes that folder in place. The permission is kept across restarts when the provider allows it.
- **Explorer** with filter, file-type icons, collapsible folders, dirty-file dots and per-item menus: new file or folder here, rename and delete.
- Project actions: open, delete (internal projects), remove from RSCode (device folders are not touched), project info and refresh.
- Open tabs and the active tab are restored when you reopen a project. Internal projects are stored in the app's private folder.

### Editor

- Tabbed editing with add, switch and close actions. Dirty tabs ask before closing and before leaving a project.
- Syntax highlighting for 14 languages plus plain text, powered by the Rust tokenizer.
- Line numbers, current-line number highlight, adjustable font size (12–22 pt), tab size (2, 4 or 8 spaces) and word wrap.
- Auto-closing brackets and quotes, skipping over an existing closing bracket, and smart indentation on a new line inside a block (Rust engine).
- Undo and redo with typing bursts grouped into single steps. Duplicate line and toggle line comment are in the command palette.
- **Find and replace** on the active file: next, previous, match case, replace one and replace all (Rust engine).
- **Symbol bar** above the soft keyboard with coding keys, Tab, undo and redo. It appears only while the keyboard is open and can be turned off in Settings.
- Hardware keyboard shortcuts: `Ctrl+S` saves all, `Ctrl+F` opens find and replace, and `Tab` inserts spaces to the next tab stop.

### Search, commands and quick console

- **Search side panel** and **Search in project**: case-sensitive search, regular expression search, match counts per file, highlighted snippets and tap-to-open at the matching line. Search reads files up to 512 KB and shows up to 300 matches.
- **Command palette** with 19 actions: save all, find and replace, go to file, search, new file or folder, word wrap, font size, switch theme, line numbers, undo and redo, duplicate line, toggle comment, close tab, console, refresh and close project.
- **Built-in console** with `help`, `ls`, `tree`, `cat`, `open`, `new`, `pwd`, `stats`, `echo`, `date` and `clear`. It reads and writes project files. It does not start a shell process, so it is not a terminal replacement.

### Settings

- Theme: System, Light or Dark. Dark is the default.
- Font size, tab size, word wrap, line numbers, auto-close brackets and the symbol bar.
- About section with the app version, upstream link and the live Rust core version (`rscode-core 0.1.0`) or a fallback warning.

## Architecture

```
app/src/main/java/com/rokartur/rscode/mobile/
├── MainActivity.kt              Edge-to-edge activity and Compose entry point
├── data/
│   ├── Models.kt                Projects, files, tabs, search matches, settings (Dark default)
│   ├── ProjectTemplates.kt      Starter templates (Rust first) and the RSCode Tour sample
│   ├── ProjectStore.kt          SharedPreferences storage for projects and sessions
│   ├── SettingsStore.kt         SharedPreferences storage for settings
│   └── WorkspaceRepository.kt   Internal files and Storage Access Framework access
├── editor/
│   ├── Language.kt              File type detection and language metadata
│   ├── RustCore.kt              JNI declarations and typed wrappers for librscode_core.so
│   ├── SyntaxTokenizer.kt       Rust tokenizer first, Kotlin fallback without the .so
│   └── EditorEngine.kt          Rust engine first, Kotlin fallback without the .so
└── ui/
    ├── RscodeApp.kt             Theme, welcome/workspace switch and snackbars
    ├── AppViewModel.kt          State, project and tab operations, search, console
    ├── theme/                   VS Code Dark+/Light+ color schemes and editor palettes
    ├── components/              Editor, explorer, search, console, commands, dialogs
    ├── sheets/                  Find and replace bottom sheet
    └── screens/                 Home (welcome), Workspace (VS Code chrome), Settings

rust/rscode-core/
├── Cargo.toml                   cdylib + rlib, depends on jni and fancy-regex
└── src/
    ├── lib.rs                   JNI entry points for RustCore
    ├── engine.rs                UTF-16 editing engine + unit tests
    └── tokenizer.rs             Syntax tokenizer for 14 languages + unit tests
```

Key design points:

- `AppViewModel` owns project, tab, tree, console and settings state. Compose screens read it through snapshot state.
- `WorkspaceRepository` is the only code that touches the file system. Paths are project-relative and validated so they cannot leave the project folder. Internal projects use app-private storage. Device folders use `DocumentFile` from AndroidX.
- `RustCore.available` controls the switch: when `System.loadLibrary("rscode_core")` succeeds, `EditorEngine` and `SyntaxTokenizer` call native methods; otherwise they use the Kotlin fallback. The UI never crashes when the library is missing.
- `buildRustHost` in `app/build.gradle.kts` builds the host library before JVM tests and adds its folder to `java.library.path`. `buildRustAndroid` runs `cargo ndk` for the four Android ABIs before `preBuild` and writes to `app/src/main/jniLibs/<abi>/`.
- The editor is a Compose `BasicTextField` with a syntax-highlighting visual transformation, a line-number gutter and external scroll states. Files larger than 1.5 MB are not opened. The skipped folders are `.git`, `.gradle`, `.idea`, `node_modules`, `build`, `target`, `dist`, `__pycache__`, `.dart_tool` and `.next`.

## Build and install

Requirements:

- JDK 17
- Android SDK Platform 35, Build-Tools 35.0.0 and Platform-Tools
- Android NDK `27.2.12479018` (any recent NDK works when `ANDROID_NDK_HOME` points to it)
- Rust stable with targets `aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`, `i686-linux-android`
- `cargo-ndk` 4.1.2 on `PATH`

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android i686-linux-android
cargo install cargo-ndk --locked          # or download the release binary
export ANDROID_HOME=/path/to/android-sdk
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/27.2.12479018"

cargo test --manifest-path rust/rscode-core/Cargo.toml
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Gradle builds the native library automatically: the host `.so` for JVM tests and the four Android `.so` files for the APK. The build needs `cargo` and `cargo-ndk` on `PATH`.

The app supports Android 8.0 (API 26) and newer and targets Android 15 (API 35). The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. It is signed with the debug key and is not a Play Store release build.

### Continuous integration

The workflow in [.github/workflows/android.yml](.github/workflows/android.yml) runs on every push to `main`, on pull requests to `main`, and on manual runs from the **Actions** tab. It does these steps:

1. Installs Rust stable with the four Android targets and `cargo-ndk` 4.1.2.
2. Installs the Android SDK packages including NDK `27.2.12479018` and sets `ANDROID_NDK_HOME`.
3. Runs the Rust unit tests (`cargo test`).
4. Runs the JVM unit and screenshot tests, which build the host Rust library and load it through JNI.
5. Builds the debug APK with the four `librscode_core.so` files.
6. Checks that the APK contains all four `lib/<abi>/librscode_core.so` entries.
7. Uploads the APK, the test report and the rendered screenshots as workflow artifacts.

To download a build, open the successful run in the **Actions** tab and download the `rscode-android-debug-apk` artifact.

### Tests

```sh
cargo test --manifest-path rust/rscode-core/Cargo.toml
./gradlew :app:testDebugUnitTest
```

- 17 Rust unit tests cover the editing engine (find, replace, comments, duplicate, typing, indent) and the tokenizer (Rust, JSON, Markdown, HTML, CSS, UTF-16 offsets).
- 28 JVM tests cover the Rust JNI bridge (load + version + tokenizer + engine), editing engine, smart typing, syntax highlighting, language detection, templates and tab state.
- 7 Robolectric/Roborazzi screenshot tests render the dark and light welcome page, dark and light workspaces, side bar search, Settings and the tablet layout. They write PNG files to `app/screenshots/`.

On a machine with 4 GB of RAM, run the tests and `assembleDebug` as separate Gradle commands. Running both in one invocation can run out of memory.

## Scope and known limits

- No GPUI desktop shell, VS Code extension host, extensions or extension gallery.
- No real terminal, compiler, runtime, debugger or Git source-control panel. Templates contain runnable code for a computer, but the Android app only edits them. The Rust core does not run the user's Rust code.
- No AI features, accounts, cloud sync or networking. The app has no `INTERNET` permission.
- Folder access through Storage Access Framework depends on the provider. Some providers do not keep write permission or do not support every file operation. External trees are capped at 1,500 items and 10 folder levels so the UI stays responsive.
- Deleting an internal project removes its files from the app's private storage. Closing a dirty tab, deleting a file or leaving a project with unsaved edits asks for confirmation. Removing an external project from the Welcome page does not change files on the device.

## Credits and license

This Android app is an independent companion to [rokartur/rscode](https://github.com/rokartur/rscode). The Rust core and UI here are new code. RSCode's name, icon concept and sample product ideas come from the upstream project by Artur Rok.

- Upstream RSCode is Apache-2.0. See [LICENSE.txt](LICENSE.txt) and [NOTICE.txt](NOTICE.txt).
- Not affiliated with Microsoft. Visual Studio Code is a trademark of Microsoft.
