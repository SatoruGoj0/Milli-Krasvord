package az.sozxana.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.model.KeyboardLayoutStyle
import az.sozxana.app.domain.model.ThemePreference
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState
import az.sozxana.app.viewmodel.AppViewModel

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onResetDone: () -> Unit
) {
    val c = SoxzanaTheme.colors
    val s = uiState.snapshot.settings
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = c.ink)
                }
                Text("Parametrlər", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 25.sp, color = c.ink)
            }
        }

        // Theme selector
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = c.surface, border = BorderStroke(1.dp, c.borderSubtle)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("GÖRÜNÜŞ", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = c.textSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(ThemePreference.LIGHT, "Açıq", Icons.Rounded.LightMode),
                            Triple(ThemePreference.DARK, "Tünd", Icons.Rounded.DarkMode),
                            Triple(ThemePreference.SYSTEM, "Sistem", Icons.Rounded.BrightnessAuto)
                        ).forEach { (pref, label, icon) ->
                            val active = s.theme == pref
                            Surface(
                                onClick = { appViewModel.updateSettings { it.copy(theme = pref) } },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(13.dp),
                                color = if (active) c.gold else c.surfaceMuted,
                                border = BorderStroke(1.dp, if (active) c.goldDeep else c.borderSubtle)
                            ) {
                                Column(modifier = Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(icon, contentDescription = null, tint = if (active) Color(0xFF0E1A2E) else c.ink, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color(0xFF0E1A2E) else c.ink)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gameplay toggles
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = c.surface, border = BorderStroke(1.dp, c.borderSubtle)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    SettingSwitch("Vibrasiya", "Klaviatura basışlarında yüngül titrəmə", s.haptics) { v ->
                        appViewModel.updateSettings { it.copy(haptics = v) }
                    }
                    HorizontalDivider(color = c.borderSubtle)
                    SettingSwitch("Avtomatik növbəti söz", "Söz dolduqda növbəti boş sözə keç", s.autoAdvance) { v ->
                        appViewModel.updateSettings { it.copy(autoAdvance = v) }
                    }
                    HorizontalDivider(color = c.borderSubtle)
                    SettingSwitch("Avtomatik yoxlama", "Hərf yazıldıqda səhvləri dərhal göstər", s.autoCheck) { v ->
                        appViewModel.updateSettings { it.copy(autoCheck = v) }
                    }
                    HorizontalDivider(color = c.borderSubtle)
                    SettingSwitch("Səhvləri göstər", "Yoxlama zamanı yanlış xanaları işarələ", s.showMistakes) { v ->
                        appViewModel.updateSettings { it.copy(showMistakes = v) }
                    }
                    HorizontalDivider(color = c.borderSubtle)
                    SettingSwitch("Böyük şrift", "İnterfeys mətnlərini daha iri göstər", s.largeFont) { v ->
                        appViewModel.updateSettings { it.copy(largeFont = v) }
                    }
                    HorizontalDivider(color = c.borderSubtle)
                    SettingSwitch("Animasiya", "Keçid və zoom animasiyaları", s.animations) { v ->
                        appViewModel.updateSettings { it.copy(animations = v) }
                    }
                }
            }
        }

        // Keyboard layout
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = c.surface, border = BorderStroke(1.dp, c.borderSubtle)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("KLAVİATURA GÖRÜNÜŞÜ", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = c.textSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyboardLayoutStyle.entries.forEach { style ->
                            val active = s.keyboardLayout == style
                            Surface(
                                onClick = { appViewModel.updateSettings { it.copy(keyboardLayout = style) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) c.gold else c.surfaceMuted,
                                border = BorderStroke(1.dp, if (active) c.goldDeep else c.borderSubtle)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(style.labelAz, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = if (active) Color(0xFF0E1A2E) else c.ink)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Rules & Privacy
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = c.surface, border = BorderStroke(1.dp, c.borderSubtle)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text("Oyun qaydaları", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.ink)
                        Text(
                            "Skandinav krossvordunda suallar boz xanaların içində yazılır. Ox işarəsi cavabın başlanğıc xanasını və yönünü göstərir. Kəsişmə xanasına iki dəfə toxunduqda istiqamət dəyişir.",
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                    }
                    Column {
                        Text("Məxfilik", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.ink)
                        Text(
                            "SözXana v2.0 tam nativ və oflayn işləyir: bütün tərəqqiniz və parametrləriniz yalnız telefonunuzun yaddaşında saxlanılır.",
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }

        // Reset data
        item {
            Surface(
                onClick = { showResetConfirm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = c.errorBg
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = c.error, modifier = Modifier.size(19.dp))
                    Text("  Yerli məlumatları sıfırla", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.error)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = c.surface,
            title = { Text("Məlumatları sıfırla?", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold) },
            text = { Text("Bütün tərəqqi, ulduzlar və yaradılmış krossvordlar silinəcək.") },
            confirmButton = {
                Button(
                    onClick = {
                        appViewModel.resetAllData()
                        showResetConfirm = false
                        onResetDone()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = Color.White)
                ) { Text("Bəli, sıfırla", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Ləğv et", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = SoxzanaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = c.ink)
            Text(subtitle, fontSize = 11.5.sp, color = c.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = c.success
            )
        )
    }
}
