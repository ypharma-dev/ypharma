package com.younes.ypharma

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/**
 * Wait until the screen under capture has rendered its content, then let the caller capture.
 *
 * Screens that read the local database or the network do that work in a LaunchedEffect, off the main
 * thread, so a settle wait can return while the screen is still showing its loading indicator. A
 * capture taken then is a progress dot saved under a screen's name, which reads downstream as a
 * reviewed screen. That is what happened on 14 Dec 2026 to seven-notifications-light-ar and
 * vr-screen-notifications-rtl: both are one crimson dot at the centre of a 390x2300 frame, because
 * NotificationsScreen reads the reminders database before it consults the test override, so the
 * first notifications capture in a class waits on Room's initialisation and the later ones do not.
 *
 * The gate is content, not elapsed time and not test order: at least two readable text nodes, which
 * is the header plus at least one line of the body. A screen that never gets there fails its test
 * instead of publishing an empty picture.
 */
fun ComposeContentTestRule.waitForRenderedContent(
    name: String,
    timeoutMs: Long = 10_000,
    minTextNodes: Int = 2,
) {
    val deadline = System.currentTimeMillis() + timeoutMs
    var readable = 0
    while (System.currentTimeMillis() < deadline) {
        waitForIdle()
        readable = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes()
            .count { node ->
                node.config.getOrNull(SemanticsProperties.Text)
                    ?.any { it.text.isNotBlank() } == true
            }
        if (readable >= minTextNodes) return
        Thread.sleep(50)
    }
    throw AssertionError(
        "$name never rendered content within ${timeoutMs}ms " +
            "(readable text nodes: $readable, wanted $minTextNodes). " +
            "Refusing to save a capture that would be a loading indicator rather than a screen.",
    )
}
