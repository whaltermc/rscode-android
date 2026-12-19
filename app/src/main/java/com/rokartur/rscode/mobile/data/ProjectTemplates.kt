package com.rokartur.rscode.mobile.data

object ProjectTemplates {

    fun filesFor(template: ProjectTemplate, projectName: String): Map<String, String> {
        val safeName = projectName.ifBlank { "Project" }
        return when (template) {
            ProjectTemplate.EMPTY -> mapOf(
                "README.md" to "# $safeName\n\nWrite your notes and code here.\n"
            )

            ProjectTemplate.WEB -> mapOf(
                "index.html" to """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                      <meta charset="UTF-8" />
                      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                      <title>$safeName</title>
                      <link rel="stylesheet" href="styles.css" />
                    </head>
                    <body>
                      <main class="shell">
                        <p class="eyebrow">RSCode for Android</p>
                        <h1>$safeName</h1>
                        <p>Edit this page, then open it in your browser.</p>
                        <button id="hello">Say hello</button>
                        <p id="output" class="output" aria-live="polite"></p>
                      </main>
                      <script src="app.js"></script>
                    </body>
                    </html>
                """.trimIndent() + "\n",
                "styles.css" to """
                    :root {
                      color-scheme: light dark;
                      --accent: #f3632f;
                      --page: #fff8f5;
                      --ink: #1f1714;
                    }

                    * { box-sizing: border-box; }

                    body {
                      margin: 0;
                      min-height: 100vh;
                      display: grid;
                      place-items: center;
                      font-family: system-ui, sans-serif;
                      background: var(--page);
                      color: var(--ink);
                    }

                    .shell {
                      width: min(100% - 40px, 520px);
                      padding: 32px;
                      border-radius: 28px;
                      background: color-mix(in srgb, var(--accent) 10%, var(--page));
                    }

                    .eyebrow {
                      color: var(--accent);
                      font-weight: 700;
                      letter-spacing: 0.08em;
                      text-transform: uppercase;
                    }

                    button {
                      border: 0;
                      border-radius: 999px;
                      padding: 14px 22px;
                      background: var(--accent);
                      color: white;
                      font: inherit;
                      font-weight: 700;
                    }
                """.trimIndent() + "\n",
                "app.js" to """
                    const button = document.getElementById("hello");
                    const output = document.getElementById("output");

                    button.addEventListener("click", () => {
                      output.textContent = "Hello from $safeName!";
                    });
                """.trimIndent() + "\n",
                "README.md" to """
                    # $safeName

                    A small web starter created in RSCode for Android.

                    ## Files

                    - `index.html` - page markup
                    - `styles.css` - visual design
                    - `app.js` - button behavior
                """.trimIndent() + "\n"
            )

            ProjectTemplate.PYTHON -> mapOf(
                "main.py" to """
                    #!/usr/bin/env python3
                    \"\"\"A small starter script for $safeName.\"\"\"

                    from dataclasses import dataclass


                    @dataclass
                    class Task:
                        title: str
                        done: bool = False


                    def main() -> None:
                        tasks = [
                            Task("Read the README"),
                            Task("Write some code", done=True),
                            Task("Share the result"),
                        ]
                        print("$safeName")
                        for index, task in enumerate(tasks, start=1):
                            mark = "x" if task.done else " "
                            print(f"{index}. [{mark}] {task.title}")


                    if __name__ == "__main__":
                        main()
                """.trimIndent() + "\n",
                "README.md" to """
                    # $safeName

                    Run the script on a computer with Python 3:

                    ```sh
                    python3 main.py
                    ```

                    RSCode for Android lets you edit the file. It does not bundle a Python runtime.
                """.trimIndent() + "\n"
            )

            ProjectTemplate.RUST -> mapOf(
                "Cargo.toml" to """
                    [package]
                    name = "${slug(safeName)}"
                    version = "0.1.0"
                    edition = "2021"

                    [dependencies]
                """.trimIndent() + "\n",
                "src/main.rs" to """
                    #[derive(Debug)]
                    struct Item {
                        name: String,
                        done: bool,
                    }

                    fn main() {
                        let items = vec![
                            Item { name: "Open the project".into(), done: true },
                            Item { name: "Edit src/main.rs".into(), done: false },
                        ];

                        println!("$safeName");
                        for (index, item) in items.iter().enumerate() {
                            let mark = if item.done { "x" } else { " " };
                            println!("{}. [{}] {}", index + 1, mark, item.name);
                        }
                    }
                """.trimIndent() + "\n",
                "README.md" to """
                    # $safeName

                    Build and run on a computer with Rust installed:

                    ```sh
                    cargo run
                    ```

                    RSCode for Android lets you edit the project. It does not bundle a Rust toolchain.
                """.trimIndent() + "\n"
            )

            ProjectTemplate.KOTLIN -> mapOf(
                "src/Main.kt" to """
                    fun main() {
                        val language = "Kotlin"
                        val editor = "RSCode for Android"
                        println("Hello from ${'$'}language on ${'$'}editor!")
                    }
                """.trimIndent() + "\n",
                "build.gradle.kts" to """
                    plugins {
                        kotlin("jvm") version "2.0.21"
                        application
                    }

                    application {
                        mainClass.set("MainKt")
                    }
                """.trimIndent() + "\n",
                "README.md" to """
                    # $safeName

                    A minimal Kotlin/JVM starter. Build it on a computer with Gradle and a JDK.
                """.trimIndent() + "\n"
            )
        }
    }

    fun sampleTour(): Map<String, String> = mapOf(
        "README.md" to """
            # RSCode Tour

            Welcome to **RSCode for Android**. This sample project shows the VS Code style workspace and the native Rust core on a phone or tablet.

            ## Try these steps

            1. Open `src/main.rs` and edit the greeting.
            2. Press **Save** in the title bar.
            3. Open **Search** in the activity bar and find `todo` across the project.
            4. Open **Console** in the activity bar and run `stats`.

            ## How it works

            Editing, smart typing, find and replace, workspace search and syntax highlighting run in the native Rust core (`librscode_core.so`), built with the Android NDK.

            ## Included files

            - `src/main.rs` - a small Rust task list
            - `src/todo.rs` - data types and helper methods
            - `web/index.html` - a mobile-friendly page
            - `Cargo.toml` - package metadata

            > Tip: the symbol bar above the keyboard inserts braces, brackets and indentation quickly.
        """.trimIndent() + "\n",
        "src/main.rs" to """
            mod todo;

            use todo::{Priority, TodoList};

            fn main() {
                let mut list = TodoList::new("RSCode Tour");
                list.add("Open the sample project", Priority::High);
                list.add("Edit src/main.rs", Priority::Normal);
                list.add("Search for remaining work", Priority::Low);
                list.complete(0);

                println!("{}", list.title());
                for (index, item) in list.items().iter().enumerate() {
                    let check = if item.done { "x" } else { " " };
                    println!("{}. [{}] {}", index + 1, check, item.title);
                }

                println!("\n{} of {} tasks done", list.completed(), list.len());
            }
        """.trimIndent() + "\n",
        "src/todo.rs" to """
            #[derive(Clone, Copy, Debug, PartialEq, Eq)]
            pub enum Priority {
                Low,
                Normal,
                High,
            }

            #[derive(Debug)]
            pub struct Todo {
                pub title: String,
                pub priority: Priority,
                pub done: bool,
            }

            pub struct TodoList {
                title: String,
                items: Vec<Todo>,
            }

            impl TodoList {
                pub fn new(title: &str) -> Self {
                    Self {
                        title: title.to_string(),
                        items: Vec::new(),
                    }
                }

                pub fn title(&self) -> &str {
                    &self.title
                }

                pub fn add(&mut self, title: &str, priority: Priority) {
                    self.items.push(Todo {
                        title: title.to_string(),
                        priority,
                        done: false,
                    });
                }

                pub fn complete(&mut self, index: usize) {
                    if let Some(item) = self.items.get_mut(index) {
                        item.done = true;
                    }
                }

                pub fn completed(&self) -> usize {
                    self.items.iter().filter(|item| item.done).count()
                }

                pub fn len(&self) -> usize {
                    self.items.len()
                }

                pub fn items(&self) -> &[Todo] {
                    &self.items
                }
            }
        """.trimIndent() + "\n",
        "Cargo.toml" to """
            [package]
            name = "rscode-tour"
            version = "0.1.0"
            edition = "2021"

            [dependencies]
        """.trimIndent() + "\n",
        "web/index.html" to """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>RSCode Tour</title>
              <link rel="stylesheet" href="styles.css" />
            </head>
            <body>
              <main class="card">
                <p class="kicker">RSCode for Android</p>
                <h1>Code anywhere.</h1>
                <p>A compact editor built for touch, with VS Code style chrome, a Rust core and a keyboard symbol bar.</p>
                <button id="counter">Taps: 0</button>
              </main>
              <script src="app.js"></script>
            </body>
            </html>
        """.trimIndent() + "\n",
        "web/styles.css" to """
            :root {
              color-scheme: dark;
              --orange: #f3632f;
              --ink: #17110f;
              --paper: #fff8f4;
            }

            * { box-sizing: border-box; }

            body {
              margin: 0;
              min-height: 100vh;
              display: grid;
              place-items: center;
              padding: 24px;
              font-family: system-ui, sans-serif;
              background: var(--ink);
              color: var(--paper);
            }

            .card {
              width: min(100%, 440px);
              padding: 32px;
              border-radius: 32px;
              background: linear-gradient(145deg, #2a1a14, #17110f);
              border: 1px solid rgba(255, 255, 255, 0.12);
            }

            .kicker {
              margin: 0 0 12px;
              color: var(--orange);
              font-weight: 700;
              letter-spacing: 0.1em;
              text-transform: uppercase;
            }

            h1 {
              margin: 0 0 12px;
              font-size: clamp(2rem, 8vw, 3.25rem);
              line-height: 1;
            }

            button {
              margin-top: 16px;
              padding: 14px 24px;
              border: 0;
              border-radius: 999px;
              background: var(--orange);
              color: white;
              font: inherit;
              font-weight: 700;
            }
        """.trimIndent() + "\n",
        "web/app.js" to """
            let taps = 0;
            const button = document.getElementById("counter");

            button.addEventListener("click", () => {
              taps += 1;
              button.textContent = `Taps: ${'$'}{taps}`;
            });
        """.trimIndent() + "\n"
    )

    fun slug(value: String): String {
        val slug = value.lowercase()
            .map { if (it.isLetterOrDigit()) it else '-' }
            .joinToString("")
            .trim('-')
            .replace(Regex("-+"), "-")
        return slug.ifBlank { "project" }
    }
}
