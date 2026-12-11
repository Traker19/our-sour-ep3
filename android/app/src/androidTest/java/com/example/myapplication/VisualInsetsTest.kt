package com.example.myapplication

import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.local.RecetaEntity
import com.example.myapplication.data.remote.DoseDto
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.view.RecipeDetailScreen
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private fun visualCapture(name: String) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val phase = InstrumentationRegistry.getArguments().getString("visualPhase") ?: "green"
    // Shell-owned shared location survives Gradle's removal of its test installation.
    android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(
        "mkdir -p /sdcard/Pictures/ep3-visual"
    )).use { it.readBytes() }
    android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(
        "screencap -p /sdcard/Pictures/ep3-visual/$phase-$name.png"
    )).use { stream ->
        val error = stream.readBytes().toString(Charsets.UTF_8)
        check(error.isBlank()) { "Screenshot failed: $error" }
    }
}

/** Exercises the actual activity/root without entering credentials or replacing its content. */
@RunWith(AndroidJUnit4::class)
class VisualInsetsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun actualScreenViewportStaysOutsideSystemBars() {
        compose.waitUntil(15000) { compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        visualCapture("actual-main")
        val viewport = compose.onAllNodes(hasScrollAction()).onFirst().fetchSemanticsNode().boundsInRoot
        compose.runOnIdle {
            val decor = compose.activity.window.decorView
            val insets = requireNotNull(ViewCompat.getRootWindowInsets(decor))
                .getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            android.util.Log.i("EP3Visual", "viewport=$viewport decor=${decor.width}x${decor.height} systemBars=$insets")
            assertTrue("System bar inset must exist for this regression", insets.top > 0)
            assertTrue("Scrollable viewport top=${viewport.top} overlaps status bar bottom=${insets.top}",
                viewport.top >= insets.top - 1)
            assertTrue("Scrollable viewport bottom=${viewport.bottom} overlaps navigation bar at ${decor.height - insets.bottom}",
                viewport.bottom <= decor.height - insets.bottom + 1)
        }
    }
}

/** Deliberately small 360dp-tall content viewport; no backend, login, cart or purchase. */
@RunWith(AndroidJUnit4::class)
class RecipeScrollTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun finalDetailButtonCanBeScrolledFullyIntoViewAndActivatedOnSmallViewport() {
        var returned = 0
        val doses = (1L..8L).map { DoseDto(it, "Ingrediente ficticio SIN ALCOHOL $it", 20.0, "ml", null) }
        compose.activityRule.scenario.onActivity { it.enableEdgeToEdge() }
        compose.setContent {
            MyApplicationTheme {
                Box(Modifier.background(Color(0xFF101010)).safeDrawingPadding()) {
                    Box(Modifier.fillMaxWidth().height(360.dp)) {
                        RecipeDetailScreen("Mocktail ficticio SIN ALCOHOL",
                            RecetaEntity(999, "Mocktail ficticio SIN ALCOHOL", "",
                                (1..8).joinToString(";") { "Mezclar ingredientes ficticios sin alcohol, paso $it." }),
                            onProductosClick = {}, dosificacion = doses, faltantes = emptyList(),
                            onVolverClick = { returned++ })
                    }
                }
            }
        }
        compose.onNodeWithText("DETALLE DE RECETA").assertIsDisplayed()
        visualCapture("detail-small-top")
        val button = compose.onNodeWithText("Volver a recetas")
        button.performScrollTo().assertIsDisplayed()
        val viewport = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        val bounds = button.fetchSemanticsNode().boundsInRoot
        assertTrue("Final button must be fully inside scroll viewport: $bounds vs $viewport",
            bounds.top >= viewport.top && bounds.bottom <= viewport.bottom)
        visualCapture("detail-small-bottom")
        button.performClick()
        compose.runOnIdle { assertEquals(1, returned) }
    }
}
