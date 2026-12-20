package com.josephmiller.cloudroadmap

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** What the Security+ days look like on the WTD tab. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h1900dp-xxhdpi")
class SecPlusShotTest {
    @get:Rule val rule = createComposeRule()

    private fun shot(day: String, name: String, prep: (Roadmap, LocalDate) -> Unit = { _, _ -> }) {
        val t = LocalDate.parse(day)
        val r = Roadmap(); r.applyOneTimeFixes(t)
        r.checkin[t.toString()] = 4; r.sleep[t.toString()] = 470
        prep(r, t)
        rule.setContent { androidx.compose.runtime.CompositionLocalProvider(LocalDay provides t) { RoadmapTheme { AppContent(r, 0, {}, {}) } } }
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    @Test fun tuesday() = shot("2026-12-29", "sp-1-tue-dec29")
    @Test fun saturdayHalfDone() = shot("2027-01-02", "sp-2-sat-jan2") { r, t ->
        SecPlus.tasks(SecPlus.byN(1)).take(2).forEach { r.toggleTask(it, t) }
    }
}
