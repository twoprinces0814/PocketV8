package com.example.pocketv8.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pocketv8.R
import com.example.pocketv8.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

/** One selectable engine sound. [color] tints its carousel card. */
private data class Preset(val nameRes: Int, val emoji: String, val color: Color)

private val PRESETS = listOf(
    Preset(R.string.preset_name_0, "🏎️", Color(0xFFFF5252)),
    Preset(R.string.preset_name_1, "🔥", Color(0xFFFFAB40)),
    Preset(R.string.preset_name_2, "🚜", Color(0xFF69F0AE)),
    Preset(R.string.preset_name_3, "🤖", Color(0xFF40C4FF)),
    Preset(R.string.preset_name_4, "🏁", Color(0xFFB388FF)),
)

@Composable
fun PocketV8Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(), content = content)
}

@Composable
fun MainScreen(viewModel: MainViewModel, onAbout: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    // Infinite pager so the carousel loops seamlessly (first's left neighbour = last).
    val pageCount = Int.MAX_VALUE
    val startPage = PRESETS.size * 1000  // large middle -> both directions scroll far
    val pagerState = rememberPagerState(initialPage = startPage + state.presetId) { pageCount }
    val scope = rememberCoroutineScope()

    // The carousel is the single source of truth for the preset; push settled page
    // to the (real-time) audio engine.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            viewModel.selectPreset(((page % PRESETS.size) + PRESETS.size) % PRESETS.size)
        }
    }

    fun go(delta: Int) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + delta) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)  // avoid status bar (top) & nav bar (bottom)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Title + subtitle (centered), with an About button pinned to the top-end.
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onAbout, modifier = Modifier.align(Alignment.TopEnd)) {
                Text(stringResource(R.string.action_about))
            }
        }

        Spacer(Modifier.height(20.dp))

        // --- 横向选曲栏 (carousel: center highlight, neighbours peek on both sides) ---
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            val cardW = maxWidth * 0.58f
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                pageSize = PageSize.Fixed(cardW),
                pageSpacing = 12.dp,
                contentPadding = PaddingValues(horizontal = (maxWidth - cardW) / 2),
            ) { page ->
                val preset = PRESETS[((page % PRESETS.size) + PRESETS.size) % PRESETS.size]
                // Distance of this page from the current one (0 = center).
                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                val frac = abs(offset).coerceIn(0f, 1f)
                PresetCard(
                    preset = preset,
                    isCenter = page == pagerState.currentPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(1f - 0.16f * frac)
                        .alpha(1f - 0.5f * frac)
                )
            }

            CarouselArrow(Icons.AutoMirrored.Filled.KeyboardArrowLeft, Alignment.CenterStart, stringResource(R.string.action_previous)) { go(-1) }
            CarouselArrow(Icons.AutoMirrored.Filled.KeyboardArrowRight, Alignment.CenterEnd, stringResource(R.string.action_next)) { go(+1) }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.hint_swipe_preset),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.weight(1f))

        // --- Speed / throttle readout ---
        SpeedGauge(speed = state.speed, throttle = state.throttle, running = state.isRunning)

        Spacer(Modifier.height(16.dp))

        // --- Start / Stop ---
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { viewModel.start() },
                enabled = !state.isRunning,
                modifier = Modifier.weight(1f).height(56.dp)
            ) { Text(stringResource(R.string.action_start), fontSize = 18.sp) }

            Button(
                onClick = { viewModel.stop() },
                enabled = state.isRunning,
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text(stringResource(R.string.action_stop), fontSize = 18.sp) }
        }

        Spacer(Modifier.height(16.dp))

        // --- Banner ad placeholder (AdMob slot reserved here) ---
        BannerPlaceholder()
    }
}

@Composable
private fun PresetCard(preset: Preset, isCenter: Boolean, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = preset.color.copy(alpha = if (isCenter) 0.95f else 0.55f)
        ),
        elevation = CardDefaults.cardElevation(if (isCenter) 12.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(preset.emoji, fontSize = 40.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(preset.nameRes),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color.Black
            )
        }
    }
}

@Composable
private fun BoxScope.CarouselArrow(
    icon: ImageVector,
    align: Alignment,
    contentDescription: String,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.align(align).size(44.dp)
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}

@Composable
private fun SpeedGauge(speed: Float, throttle: Float, running: Boolean) {
    val speedFormat = stringResource(R.string.speed_format)
    val idle = stringResource(R.string.speed_idle)
    val throttleFormat = stringResource(R.string.throttle_format)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (running) String.format(Locale.US, speedFormat, speed) else idle,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            String.format(Locale.US, throttleFormat, (throttle * 100).toInt()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { throttle.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(0.7f).height(8.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun BannerPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(R.string.banner_placeholder),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
