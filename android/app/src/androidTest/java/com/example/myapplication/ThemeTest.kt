package com.example.myapplication

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeTest {
    @get:Rule val compose = createComposeRule()
    @Test fun defaultForegroundMatchesApprovedDarkBackground() {
        var foreground = Color.Unspecified
        var expected = Color.Unspecified
        compose.setContent {
            MyApplicationTheme {
                val current = LocalContentColor.current
                val readable = MaterialTheme.colorScheme.onBackground
                SideEffect { foreground = current; expected = readable }
            }
        }
        compose.runOnIdle { assertEquals("Default text must remain readable on the approved black background", expected, foreground) }
    }
}
