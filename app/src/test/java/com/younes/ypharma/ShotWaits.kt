package com.younes.ypharma

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/**
 * Wait until the screen under capture has rendered its own content, then let the caller capture.
 *
 * Screens that read the local database or the network do that work in a LaunchedEffect, off the main
 * thread, so a settle wait can return while the screen is still showing its loading indicator. A
 * capture taken then is a progress dot saved under a screen's name, which reads downstream as a
 * reviewed screen. That is what happened on 14 Dec 2026 to seven-notifications-light-ar and
 * vr-screen-notifications-rtl: both are one crimson dot at the centre of a 390x2300 frame, because
 * NotificationsScreen reads the reminders database before it consults the test override, so the
 * first notifications capture in a class waits on Room's initialisation and the later ones do not.
 *
 * Counting text nodes alone is not enough: the curved header and the five bottom-nav labels are text
 * too, so a loading screen already shows six of them and would pass any small threshold. The gate
 * therefore counts only text that sits in the body band, below the header and above the bottom nav,
 * which is the only place a screen's own content can appear.
 *
 * The gate is content, not elapsed time and not test order. A screen that never gets there fails its
 * test instead of publishing an empty picture.
 */
fun ComposeContentTestRule.waitForRenderedContent(
    name: String,
    timeoutMs: Long = 10_000,
    headerBandPx: Float = 150f,
    bottomBandPx: Float = 190f,
) {
    val deadline = System.currentTimeMillis() + timeoutMs
    var lastBodyText = 0
    while (System.currentTimeMillis() < deadline) {
        waitForIdle()
        val root = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
        val rootBottom = root.maxOfOrNull { it.boundsInRoot.bottom } ?: 0f
        val bodyText = root.count { node ->
            val hasText = node.config.getOrNull(SemanticsProperties.Text)
                ?.any { it.text.isNotBlank() } == true
            val centre = (node.boundsInRoot.top + node.boundsInRoot.bottom) / 2f
            hasText && centre > headerBandPx && centre < rootBottom - bottomBandPx
        }
        if (bodyText >= 1) return
        lastBodyText = bodyText
        Thread.sleep(50)
    }
    throw AssertionError(
        "$name never rendered body content within ${timeoutMs}ms " +
            "(text nodes in the body band: $lastBodyText, wanted 1). " +
            "Refusing to save a capture that would be a header and a loading indicator rather than a screen.",
    )
}
