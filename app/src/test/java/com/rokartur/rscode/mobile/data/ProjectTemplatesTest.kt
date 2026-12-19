package com.rokartur.rscode.mobile.data

import com.rokartur.rscode.mobile.editor.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectTemplatesTest {

    @Test
    fun slug_makesSafeFolderIds() {
        assertEquals("my-cool-app", ProjectTemplates.slug("My Cool App!"))
        assertEquals("rscode-2", ProjectTemplates.slug("  RSCode 2  "))
        assertEquals("project", ProjectTemplates.slug("!!!"))
    }

    @Test
    fun everyTemplateHasAReadmeAndRustStarterCompilesAsText() {
        ProjectTemplate.entries.forEach { template ->
            val files = ProjectTemplates.filesFor(template, "Demo")
            assertTrue("${template.name} needs files", files.isNotEmpty())
            assertTrue("${template.name} needs a README", files.keys.any { it.endsWith("README.md") })
            files.forEach { (path, content) ->
                assertFalse("path must be relative: $path", path.startsWith("/"))
                assertFalse("empty file: $path", content.isEmpty())
            }
        }

        val rust = ProjectTemplates.filesFor(ProjectTemplate.RUST, "My Tool")
        val main = rust.getValue("src/main.rs")
        assertTrue(main.contains("My Tool"))
        assertTrue(rust.getValue("Cargo.toml").contains("name = \"my-tool\""))
    }

    @Test
    fun sampleTourHasTheFilesTheUiMentions() {
        val files = ProjectTemplates.sampleTour()
        assertTrue(files.containsKey("README.md"))
        assertTrue(files.containsKey("src/main.rs"))
        assertTrue(files.containsKey("src/todo.rs"))
        assertTrue(files.containsKey("web/index.html"))
        assertTrue(files.containsKey("web/styles.css"))
        assertTrue(files.containsKey("web/app.js"))
        assertTrue(files.keys.all { LanguageId.fromFileName(it) != LanguageId.PLAIN_TEXT })
    }

    @Test
    fun openTab_tracksDirtyStateAndLineColumn() {
        val tab = OpenTab(
            path = "src/main.rs",
            name = "main.rs",
            content = "fn main() {\n    println!(\"hi\");\n}\n",
            savedContent = "fn main() {}\n",
            language = LanguageId.RUST,
            selectionStart = 15,
            selectionEnd = 15
        )
        assertTrue(tab.isDirty)
        assertEquals(2 to 4, tab.lineAndColumn())
        assertFalse(tab.copy(savedContent = tab.content).isDirty)
    }
}
