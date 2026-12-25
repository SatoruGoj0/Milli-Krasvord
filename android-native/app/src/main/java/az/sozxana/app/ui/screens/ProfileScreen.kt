package az.sozxana.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.data.AchievementsCatalog
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.components.NeonGradientButton
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState
import az.sozxana.app.viewmodel.AppViewModel

private val AVATAR_COLORS = listOf(0xFF7049F1, 0xFF0B9FD4, 0xFF087B61, 0xFFAD52D6, 0xFF28324E)

@Composable
fun ProfileScreen(
    uiState: AppUiState,
    appViewModel: AppViewModel,
    onOpenAchievements: () -> Unit
) {
    val c = SoxzanaTheme.colors
    val snap = uiState.snapshot
    val records = snap.completions.values.toList()
    val totalScore = records.sumOf { it.bestScore }
    val totalStars = records.sumOf { it.stars }
    val avgTime = if (records.isNotEmpty()) records.sumOf { it.bestTimeSeconds } / records.size else 0
    val fastest = records.minOfOrNull { it.bestTimeSeconds } ?: 0
    val totalMistakes = records.sumOf { it.mistakes }
    val totalWords = records.sumOf { it.totalWords }
    val accuracy = if (totalWords > 0) (100 - (totalMistakes * 100) / (totalWords * 4)).coerceIn(0, 100) else 100

    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Profil və Statistika", fontWeight = FontWeight.Bold, fontSize = 25.sp, letterSpacing = (-0.7).sp, color = c.ink)
        }

        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), borderColor = c.activeClueBorder) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFFA771F5), Color(0xFF3B42AE))))
                            .border(1.5.dp, Color(0xFFBFA9FF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(snap.profile.avatarInitials, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snap.profile.displayName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = c.ink)
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("✦ ${snap.wallet.balance} qızıl", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = c.coinText)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = c.streakText, modifier = Modifier.size(14.dp))
                                Text("${snap.profile.currentStreak} gün", fontSize = 12.5.sp, color = c.streakText)
                            }
                        }
                    }
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Düzəliş et", tint = c.accentCyan)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    ProfileStatCard("Ümumi xal", "$totalScore", Modifier.weight(1f))
                    ProfileStatCard("Bitmiş", "${records.size}", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    ProfileStatCard("Orta vaxt", if (avgTime > 0) AzLocale.formatTimer(avgTime) else "—", Modifier.weight(1f))
                    ProfileStatCard("Ən sürətli", if (fastest > 0) AzLocale.formatTimer(fastest) else "—", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    ProfileStatCard("Dəqiqlik", if (records.isNotEmpty()) "$accuracy%" else "—", Modifier.weight(1f))
                    ProfileStatCard("Ulduzlar", "$totalStars", Modifier.weight(1f))
                }
            }
        }

        item {
            GlassPanel(onClick = onOpenAchievements, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = c.accentCyan, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nailiyyətlər", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = c.ink)
                        Text("${snap.achievements.size} / ${AchievementsCatalog.ALL.size} açılıb", fontSize = 12.sp, color = c.textSecondary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.accentCyan)
                }
            }
        }

        item {
            Text("QIZIL TARİXÇƏSİ", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = c.textSecondary, modifier = Modifier.padding(top = 4.dp))
        }

        items(snap.wallet.transactions.take(15)) { tx ->
            GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), elevation = 2.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.reason, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tx.timestampIso.take(16).replace("T", " "), fontSize = 10.5.sp, color = c.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(if (tx.amount >= 0) "+${tx.amount}" else "${tx.amount}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (tx.amount >= 0) c.success else c.error)
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(snap.profile.displayName) }
        var colorHex by remember { mutableLongStateOf(snap.profile.avatarColorHex) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = c.surface,
            title = { Text("Profilə düzəliş", fontWeight = FontWeight.Bold, color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Göstərilən ad") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AVATAR_COLORS.forEach { col ->
                            val selected = col == colorHex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (selected) 3.dp else 0.dp, c.accentCyan, CircleShape)
                                    .clickable { colorHex = col }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                NeonGradientButton(
                    onClick = {
                        appViewModel.updateProfile(name, colorHex)
                        showEditDialog = false
                    },
                    modifier = Modifier.width(100.dp),
                    height = 40.dp
                ) { Text("Saxla", fontWeight = FontWeight.Bold, color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Ləğv et", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val c = SoxzanaTheme.colors
    GlassPanel(modifier = modifier, shape = RoundedCornerShape(14.dp), elevation = 3.dp) {
        Column(modifier = Modifier.padding(13.dp)) {
            Text(label, fontSize = 11.5.sp, color = c.textSecondary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.ink)
        }
    }
}
