package az.sozxana.app.ui.components

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.content.Context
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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

private fun performKeyTick(context: Context, enabled: Boolean) {
    if (!enabled) return
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}

/**
 * Native 32-letter Azerbaijani virtual keyboard (no W, zero Android IME).
 * Features:
 * - Floating Gboard-style pressed-key preview bubble above the key
 * - Crisp hardware haptic ticks & scale press feedback
 * - Accelerating long-press backspace delete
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
    val scope = rememberCoroutineScope()
    val keyHeight = if (compact) 40.dp else 46.dp
    val fontSize = if (compact) 15.sp else 16.5.sp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.kbBg)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: 12 keys (Q Ü E R T Y U İ O P Ö Ğ)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            AzLocale.KEYBOARD_ROWS[0].forEach { letter ->
                AzKeyButton(
                    letter = letter,
                    enabled = enabled,
                    fontSize = fontSize,
                    modifier = Modifier
                        .weight(1f)
                        .height(keyHeight),
                    onTap = {
                        performKeyTick(context, hapticsEnabled)
                        onKey(letter)
                    }
                )
            }
        }

        // Row 2: 11 keys (A S D F G H J K L I Ə)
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
                    modifier = Modifier
                        .weight(1f)
                        .height(keyHeight),
                    onTap = {
                        performKeyTick(context, hapticsEnabled)
                        onKey(letter)
                    }
                )
            }
        }

        // Row 3: 9 keys + accelerating long-press Backspace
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
                    modifier = Modifier
                        .weight(1f)
                        .height(keyHeight),
                    onTap = {
                        performKeyTick(context, hapticsEnabled)
                        onKey(letter)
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
                    .shadow(1.5.dp, RoundedCornerShape(8.dp), ambientColor = palette.kbKeyShadow)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (bsPressed) palette.gold else palette.kbSpecialKey)
                    .border(0.7.dp, palette.kbKeyBorder, RoundedCornerShape(8.dp))
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        detectTapGestures(
                            onPress = {
                                bsPressed = true
                                performKeyTick(context, hapticsEnabled)
                                onBackspace()
                                val job = scope.launch {
                                    delay(360L)
                                    while (true) {
                                        onBackspace()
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
                    tint = if (bsPressed) Color(0xFF0E1A2E) else palette.ink,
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
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val palette = SoxzanaTheme.colors
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "keyScale")

    Box(
        modifier = modifier
            .zIndex(if (pressed) 10f else 0f)
            .pointerInput(enabled, letter) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onTap()
                        tryAwaitRelease()
                        pressed = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Keycap surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .scale(scale)
                .shadow(
                    elevation = if (pressed) 0.dp else 1.5.dp,
                    shape = RoundedCornerShape(8.dp),
                    ambientColor = palette.kbKeyShadow,
                    spotColor = palette.kbKeyShadow
                )
                .clip(RoundedCornerShape(8.dp))
                .background(if (pressed) palette.gold else palette.kbKey)
                .border(
                    width = 0.7.dp,
                    color = if (pressed) palette.goldDeep else palette.kbKeyBorder,
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = letter,
                fontFamily = NotoSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSize,
                color = if (pressed) Color(0xFF0E1A2E) else palette.ink
            )
        }

        // Native floating key preview popup above thumb
        if (pressed) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, -135) }
                    .size(width = 42.dp, height = 50.dp)
                    .shadow(8.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface)
                    .border(1.5.dp, palette.gold, RoundedCornerShape(10.dp)),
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
