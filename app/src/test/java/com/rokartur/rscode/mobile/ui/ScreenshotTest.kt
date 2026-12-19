package com.rokartur.rscode.mobile.ui

import android.os.Looper
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.rokartur.rscode.mobile.ui.screens.HomeScreen
import com.rokartur.rscode.mobile.ui.screens.SettingsScreen
import com.rokartur.rscode.mobile.ui.screens.WorkspaceScreen
import com.rokartur.rscode.mobile.ui.theme.RscodeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

/**
 * Renders real Compose screens on the JVM with Robolectric's native graphics
 * mode. The PNG files double as visual regression references and README previews.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class PhoneScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun viewModel(): AppViewModel =
        AppViewModel(ApplicationProvider.getApplicationContext())

    private fun openTourProject(vm: AppViewModel) {
        composeRule.runOnUiThread { vm.openProject(vm.projects.first { it.sample }) }
        composeRule.waitForCondition {
            vm.currentProject != null && !vm.loadingProject && vm.tree.isNotEmpty()
        }
    }

    @Test
    fun home_dark() {
        val vm = viewModel()
        composeRule.setContent {
            RscodeTheme(darkTheme = true, dynamicColor = false) {
                HomeScreen(vm = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("screenshots/home_dark.png")
    }

    @Test
    fun home_light() {
        val vm = viewModel()
        composeRule.setContent {
            RscodeTheme(darkTheme = false, dynamicColor = false) {
                HomeScreen(vm = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("screenshots/home_light.png")
    }

    @Test
    fun workspace_dark() {
        val vm = viewModel()
        composeRule.setContent {
            RscodeTheme(darkTheme = true, dynamicColor = false) {
                WorkspaceScreen(vm = vm, darkTheme = true, isWide = false)
            }
        }
        openTourProject(vm)
        composeRule.runOnUiThread { vm.openFile("src/main.rs") }
        composeRule.waitForCondition { vm.activeTab?.path == "src/main.rs" }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("screenshots/workspace_dark.png")
    }

    @Test
    fun workspace_light() {
        val vm = viewModel()
        composeRule.setContent {
            RscodeTheme(darkTheme = false, dynamicColor = false) {
                WorkspaceScreen(vm = vm, darkTheme = false, isWide = false)
            }
        }
        openTourProject(vm)
        composeRule.runOnUiThread { vm.openFile("web/index.html") }
        composeRule.waitForCondition { vm.activeTab?.path == "web/index.html" }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("screenshots/workspace_light.png")
    }

    @Test
    fun search_withResults() {
        val vm = viewModel()
        composeRule.setContent {
            RscodeTheme(darkTheme = true, dynamicColor = false) {
                WorkspaceScreen(vm = vm, darkTheme = true, isWide = false)
            }
        }
        openTourProject(vm)
        composeRule.onNodeWithContentDescription("Search").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("todo")
        composeRule.waitForCondition {
            composeRule.onAllNodesWithText("src/todo.rs", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("screenshots/search_dark.png")
    }

    @Test
    fun settings_light() {
        val vm = viewModel()
        composeRule.setContent {
            RscodeTheme(darkTheme = false, dynamicColor = false) {
                SettingsScreen(vm = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("screenshots/settings_light.png")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1100dp-h780dp-land-xhdpi")
class TabletScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun workspace_wide_light() {
        val vm = AppViewModel(ApplicationProvider.getApplicationContext())
        composeRule.setContent {
            RscodeTheme(darkTheme = false, dynamicColor = false) {
                WorkspaceScreen(vm = vm, darkTheme = false, isWide = true)
            }
        }
        composeRule.runOnUiThread { vm.openProject(vm.projects.first { it.sample }) }
        composeRule.waitForCondition {
            vm.currentProject != null && !vm.loadingProject && vm.tree.isNotEmpty()
        }
        composeRule.runOnUiThread { vm.openFile("src/main.rs") }
        composeRule.waitForCondition { vm.activeTab?.path == "src/main.rs" }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("screenshots/workspace_wide_light.png")
    }
}

/**
 * Advances Robolectric's paused main looper while waiting, so coroutines started
 * by the ViewModel can finish their background work and resume on the main thread.
 */
private fun ComposeContentTestRule.waitForCondition(
    timeoutMillis: Long = 12_000,
    condition: () -> Boolean
) {
    val deadline = System.nanoTime() + timeoutMillis * 1_000_000L
    while (!condition()) {
        if (System.nanoTime() > deadline) {
            throw AssertionError("Timed out after ${timeoutMillis}ms waiting for the UI state")
        }
        waitForIdle()
        shadowOf(Looper.getMainLooper()).idleFor(40, TimeUnit.MILLISECONDS)
        Thread.sleep(20)
    }
    waitForIdle()
}
