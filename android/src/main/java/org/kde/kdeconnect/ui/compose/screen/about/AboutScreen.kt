/*
 * SPDX-FileCopyrightText: 2026 Tanish Ranjan <tanishranjan4@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.about

import android.content.ClipData
import android.content.ClipboardManager
import android.os.SystemClock
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import org.kde.kdeconnect.extensions.safeDrawingBottomPadding
import org.kde.kdeconnect.ui.about.AboutData
import org.kde.kdeconnect.ui.about.AboutPerson
import org.kde.kdeconnect.ui.about.applicationAboutData
import org.kde.kdeconnect.ui.compose.KdeTheme
import androidx.compose.ui.draw.clip
import org.kde.kdeconnect.ui.compose.components.KdeThemePreviews
import org.kde.kdeconnect_tp.R

@Composable
fun AboutScreen(
    aboutData: AboutData,
    onEasterEggTriggered: () -> Unit,
    onReportBugClicked: () -> Unit,
    onDonateClicked: () -> Unit,
    onSourceCodeClicked: () -> Unit,
    onLicensesClicked: () -> Unit,
    onAboutKdeClicked: () -> Unit,
    onWebsiteClicked: () -> Unit
) {
    val bottomPadding = safeDrawingBottomPadding()

    // GlassLink: no cards. The text floats on the backdrop, so every colour is set from the theme
    // (outside a card, text would otherwise default to black).
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(32.dp),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = 24.dp,
                bottom = bottomPadding.calculateBottomPadding() + 16.dp
            )
        ) {
            item {
                AppHeader(
                    aboutData = aboutData,
                    onEasterEggTriggered = onEasterEggTriggered
                )
            }

            // No row of KDE links (report bug, donate, …); the author first, then KDE's.
            aboutData.mainAuthor?.let { author ->
                item { MainAuthorSection(author = author) }
            }

            item {
                AuthorsSection(aboutData = aboutData)
            }

            // The GPL asks interactive programs to show their licence notices, so keep one quiet link.
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.TextButton(onClick = onLicensesClicked) {
                        Text(stringResource(R.string.glasslink_open_source_licenses), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** A section's heading: small, in the accent colour. */
@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

/** The app's icon, name and version, centred. Tapping copies the version. */
@Composable
private fun AppHeader(
    aboutData: AboutData,
    onEasterEggTriggered: () -> Unit
) {
    var tapCount by remember { mutableIntStateOf(0) }
    var firstTapMillis by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable {
                val clipboard = context.getSystemService<ClipboardManager>()!!
                clipboard.setPrimaryClip(ClipData.newPlainText("Version", aboutData.versionName))
                Toast.makeText(context, R.string.clipboard_toast, Toast.LENGTH_SHORT).show()

                val currentMillis = SystemClock.elapsedRealtime()
                if (firstTapMillis == null) {
                    firstTapMillis = currentMillis
                }

                tapCount++

                if (tapCount == 3) {
                    if (currentMillis - firstTapMillis!! <= 500) {
                        onEasterEggTriggered()
                    }
                    tapCount = 0
                    firstTapMillis = null
                } else if (currentMillis - firstTapMillis!! > 500) {
                    tapCount = 1
                    firstTapMillis = currentMillis
                }
            }
            .padding(vertical = 16.dp)
    ) {
        Image(
            painter = painterResource(id = aboutData.icon),
            contentDescription = null,
            modifier = Modifier.size(84.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(aboutData.name),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(id = R.string.version, aboutData.versionName),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** GlassLink's author, in a section of its own; the name opens their site. */
@Composable
private fun MainAuthorSection(author: AboutPerson) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeading(stringResource(id = R.string.glasslink_author))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = author.webAddress != null) {
                    author.webAddress?.let {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(it)))
                    }
                }
                .padding(vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = author.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (author.webAddress != null) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_outward_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp).size(18.dp)
                    )
                }
            }
            if (author.task != null) {
                Text(
                    text = stringResource(id = author.task),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AuthorsSection(aboutData: AboutData) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeading(stringResource(id = R.string.glasslink_kde_authors))
        aboutData.authors.forEach { author ->
            AuthorItemRow(author = author)
        }
        aboutData.authorsFooterText?.let { footerResId ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = footerResId),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AuthorItemRow(author: AboutPerson) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
    ) {
        Text(
            text = author.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (author.task != null) {
            Text(
                text = stringResource(id = author.task),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@KdeThemePreviews
@Composable
private fun AboutScreenPreview() {
    val sampleAboutData = applicationAboutData
    KdeTheme(context = LocalContext.current) {
        Surface {
            AboutScreen(
                aboutData = sampleAboutData,
                onEasterEggTriggered = {},
                onReportBugClicked = {},
                onDonateClicked = {},
                onSourceCodeClicked = {},
                onLicensesClicked = {},
                onAboutKdeClicked = {},
                onWebsiteClicked = {}
            )
        }
    }
}
