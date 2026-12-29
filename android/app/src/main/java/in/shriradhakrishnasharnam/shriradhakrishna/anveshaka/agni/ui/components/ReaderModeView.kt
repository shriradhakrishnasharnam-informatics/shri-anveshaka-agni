/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.components

import android.speech.tts.TextToSpeech
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.R
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.BrowserSettings
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ReaderArticle
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ReaderFont
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ReaderTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderModeView(
    article: ReaderArticle,
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showControls by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val lang = when (settings.languageTag) {
                    "hi" -> Locale("hi", "IN")
                    "sa" -> Locale("sa", "IN")
                    else -> Locale.getDefault()
                }
                runCatching { tts?.setLanguage(lang) }
            }
        }
        tts = engine
        onDispose {
            runCatching { engine.stop(); engine.shutdown() }
            tts = null
        }
    }

    val activeTheme = if (settings.grayscaleMode) ReaderTheme.GRAYSCALE else settings.readerTheme
    val bgColor = when (activeTheme) {
        ReaderTheme.LIGHT -> Color(0xFFFFFFFF)
        ReaderTheme.SEPIA -> Color(0xFFF6EFE2)
        ReaderTheme.DARK -> Color(0xFF141110)
        ReaderTheme.GRAYSCALE -> Color(0xFFFAFAFA)
    }
    val fgColor = when (activeTheme) {
        ReaderTheme.LIGHT -> Color(0xFF1D1512)
        ReaderTheme.SEPIA -> Color(0xFF31261B)
        ReaderTheme.DARK -> Color(0xFFF3EAE2)
        ReaderTheme.GRAYSCALE -> Color(0xFF000000)
    }
    val mutedColor = fgColor.copy(alpha = 0.68f)

    val composeFont = when (settings.readerFont) {
        ReaderFont.SERIF, ReaderFont.DEVANAGARI -> FontFamily.Serif
        ReaderFont.SANS -> FontFamily.SansSerif
    }

    val androidTypeface = when (settings.readerFont) {
        ReaderFont.SERIF, ReaderFont.DEVANAGARI -> android.graphics.Typeface.SERIF
        ReaderFont.SANS -> android.graphics.Typeface.SANS_SERIF
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Top minimal reader bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.exit_reader), tint = fgColor)
            }
            Text(
                "${article.siteName.ifBlank { "Reader" }} • ${article.readingTimeMinutes} min",
                color = mutedColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row {
                IconButton(onClick = {
                    val e = tts
                    if (speaking) {
                        runCatching { e?.stop() }
                        speaking = false
                    } else if (e != null) {
                        val toRead = "${article.title}. ${article.textContent.take(3800)}"
                        runCatching { e.speak(toRead, TextToSpeech.QUEUE_FLUSH, null, "agni_reader") }
                        speaking = true
                    }
                }) {
                    Icon(
                        if (speaking) Icons.Outlined.Stop else Icons.Outlined.VolumeUp,
                        contentDescription = stringResource(R.string.reader_read_aloud),
                        tint = fgColor
                    )
                }
                IconButton(onClick = { showControls = !showControls }) {
                    Icon(Icons.Outlined.TextFormat, stringResource(R.string.reader_appearance), tint = fgColor)
                }
            }
        }
        HorizontalDivider(color = fgColor.copy(alpha = 0.14f))

        if (showControls) {
            Surface(color = fgColor.copy(alpha = 0.06f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderTheme.entries.forEach { t ->
                            FilterChip(
                                selected = settings.readerTheme == t,
                                onClick = { onUpdateSettings { it.copy(readerTheme = t) } },
                                label = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderFont.entries.forEach { f ->
                            FilterChip(
                                selected = settings.readerFont == f,
                                onClick = { onUpdateSettings { it.copy(readerFont = f) } },
                                label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Text("Font Size: ${settings.readerFontSizeSp}sp", color = fgColor, fontSize = 12.sp)
                    Slider(
                        value = settings.readerFontSizeSp.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(readerFontSizeSp = v.toInt()) } },
                        valueRange = 14f..28f
                    )
                    Text("Column Width: ${settings.readerMaxWidthDp}dp", color = fgColor, fontSize = 12.sp)
                    Slider(
                        value = settings.readerMaxWidthDp.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(readerMaxWidthDp = v.toInt()) } },
                        valueRange = 460f..1000f
                    )
                }
            }
            HorizontalDivider(color = fgColor.copy(alpha = 0.14f))
        }

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = settings.readerMaxWidthDp.dp).fillMaxWidth()) {
                Text(
                    article.title,
                    color = fgColor,
                    fontFamily = composeFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (settings.readerFontSizeSp + 8).sp,
                    lineHeight = (settings.readerFontSizeSp + 16).sp
                )
                if (article.byline.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(article.byline, color = mutedColor, fontSize = 13.sp)
                }
                Spacer(Modifier.height(16.dp))
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        TextView(ctx).apply {
                            setTextIsSelectable(true)
                        }
                    },
                    update = { tv ->
                        tv.setTextColor(fgColor.toArgb())
                        tv.setLinkTextColor(if (activeTheme == ReaderTheme.DARK) 0xFFFFAB70.toInt() else 0xFFB71C1C.toInt())
                        tv.textSize = settings.readerFontSizeSp.toFloat()
                        tv.typeface = androidTypeface
                        tv.setLineSpacing(0f, settings.readerLineHeightMultiplier)
                        tv.text = HtmlCompat.fromHtml(article.contentHtml, HtmlCompat.FROM_HTML_MODE_COMPACT)
                    }
                )
                Spacer(Modifier.height(48.dp))
            }
        }
    }
}
