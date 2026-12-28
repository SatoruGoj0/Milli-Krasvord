package az.sozxana.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.ui.theme.NotoSansFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Native 32-letter Azerbaijani virtual keyboard styled in Aurora Light & Neon Glass Dark
 * with fresh state-safe callbacks and tuned HyperOS/Android haptic feedback.
 */
@Composable
fun AzerbaijaniKeyboard(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    hapticsEnabled: Boolean,
    compact: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = SoxzanaTheme.colors
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentOnKey by rememberUpdatedState(onKey)
    val currentOnBackspace by rememberUpdatedState(onBackspace)
    val keyHeight = if (compact) 39.dp else 45.dp
    val fontSize = if (compact) 14.5.sp else 16.sp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.kbBg)
            .border(width = 0.7.dp, color = palette.navBorder)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            AzLocale.KEYBOARD_ROWS[0].forEach { letter ->
                AzKeyButton(
                    letter = letter,
                    enabled = enabled,
                    fontSize = fontSize,
                    keyHeight = keyHeight,
                    modifier = Modifier.weight(1f),
                    onTap = {
                        HapticManager.keyTap(context, view, currentHaptics)
                        currentOnKey(letter)
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AzLocale.KEYBOARD_ROWS[1].forEach { letter ->
                AzKeyButton(
                    letter = letter,
                    enabled = enabled,
                    fontSize = fontSize,
                    keyHeight = keyHeight,
                    modifier = Modifier.weight(1f),
                    onTap = {
                        HapticManager.keyTap(context, view, currentHaptics)
                        currentOnKey(letter)
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AzLocale.KEYBOARD_ROWS[2].forEach { letter ->
                AzKeyButton(
                    letter = letter,
                    enabled = enabled,
                    fontSize = fontSize,
                    keyHeight = keyHeight,
                    modifier = Modifier.weight(1f),
                    onTap = {
                        HapticManager.keyTap(context, view, currentHaptics)
                        currentOnKey(letter)
                    }
                )
            }

            var bsPressed by remember { mutableStateOf(false) }
            val bsScale by animateFloatAsState(if (bsPressed) 0.93f else 1f, label = "bsScale")

            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(keyHeight)
                    .scale(bsScale)
                    .shadow(2.dp, RoundedCornerShape(8.dp), ambientColor = palette.kbKeyShadow, spotColor = palette.kbKeyShadow)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (bsPressed) Brush.linearGradient(listOf(palette.ctaStart, palette.ctaEnd))
                        else Brush.verticalGradient(listOf(palette.kbSpecialBg, palette.kbKeyBottom))
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (bsPressed) palette.currentRing else palette.kbKeyBorder,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectTapGestures(
                            onPress = {
                                bsPressed = true
                                HapticManager.deleteTick(context, view, currentHaptics)
                                currentOnBackspace()
                                val job = scope.launch {
                                    delay(360L)
                                    while (true) {
                                        HapticManager.deleteTick(context, view, currentHaptics)
                                        currentOnBackspace()
                                        delay(68L)
                                    }
                                }
                                tryAwaitRelease()
                                job.cancel()
                                bsPressed = false
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Sil",
                    tint = if (bsPressed) Color.White else palette.accentCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun AzKeyButton(
    letter: String,
    enabled: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keyHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val palette = SoxzanaTheme.colors
    val latestOnTap by rememberUpdatedState(onTap)
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "keyScale")

    Box(
        modifier = modifier
            .height(keyHeight)
            .zIndex(if (pressed) 10f else 0f)
            .pointerInput(enabled, letter) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        latestOnTap()
                        tryAwaitRelease()
                        pressed = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight)
                .scale(scale)
                .shadow(
                    elevation = if (pressed) 0.dp else 2.dp,
                    shape = RoundedCornerShape(8.dp),
                    ambientColor = palette.kbKeyShadow,
                    spotColor = palette.kbKeyShadow
                )
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (pressed) Brush.linearGradient(listOf(palette.currentStart, palette.currentEnd))
                    else Brush.verticalGradient(listOf(palette.kbKeyTop, palette.kbKeyBottom))
                )
                .border(
                    width = if (pressed) 1.2.dp else 0.8.dp,
                    color = if (pressed) palette.currentRing else palette.kbKeyBorder,
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = letter,
                fontFamily = NotoSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSize,
                color = if (pressed) palette.currentText else palette.ink
            )
        }

        // Glowing floating pressed-key popup
        if (pressed) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, -135) }
                    .size(width = 42.dp, height = 50.dp)
                    .shadow(10.dp, RoundedCornerShape(11.dp), ambientColor = palette.currentRing, spotColor = palette.currentRing)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.surface)
                    .border(1.5.dp, palette.currentRing, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    fontFamily = NotoSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = palette.ink
                )
            }
        }
    }
}
