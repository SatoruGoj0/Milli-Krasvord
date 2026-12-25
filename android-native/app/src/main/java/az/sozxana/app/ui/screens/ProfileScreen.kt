package az.sozxana.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.data.AchievementsCatalog
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState
import az.sozxana.app.viewmodel.AppViewModel

private val AVATAR_COLORS = listOf(0xFF0E1A2E, 0xFF0A7A54, 0xFFB45309, 0xFF1D4ED8, 0xFF7C2D12)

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
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Profil və Statistika", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 25.sp, color = c.ink)
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.borderSubtle),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(Color(snap.profile.avatarColorHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            snap.profile.avatarInitials,
                            fontFamily = NotoSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = c.gold
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snap.profile.displayName, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = c.ink)
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = Color(0xFFD9A300), modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("${snap.wallet.balance} qızıl", fontSize = 12.5.sp, color = c.textSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFE67E00), modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("${snap.profile.currentStreak} gün", fontSize = 12.5.sp, color = c.textSecondary)
                            }
                        }
                    }
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Düzəliş et", tint = c.textSecondary)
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
            Surface(
                onClick = onOpenAchievements,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.borderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFD9A300), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Nailiyyətlər", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = c.ink)
                        Text("${snap.achievements.size} / ${AchievementsCatalog.ALL.size} açılıb", fontSize = 12.sp, color = c.textSecondary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.textSecondary)
                }
            }
        }

        item {
            Text("Qızıl tarixçəsi", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.ink, modifier = Modifier.padding(top = 4.dp))
        }

        items(snap.wallet.transactions.take(15)) { tx ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.borderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.reason, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tx.timestampIso.take(16).replace("T", " "), fontSize = 10.5.sp, color = c.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (tx.amount >= 0) "+${tx.amount}" else "${tx.amount}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (tx.amount >= 0) c.success else c.error
                    )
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
            title = { Text("Profilə düzəliş", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Göstərilən ad") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AVATAR_COLORS.forEach { col ->
                            val selected = col == colorHex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (selected) 3.dp else 0.dp, c.gold, CircleShape)
                                    .clickable { colorHex = col }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        appViewModel.updateProfile(name, colorHex)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.gold, contentColor = Color(0xFF0E1A2E))
                ) { Text("Saxla", fontWeight = FontWeight.Bold) }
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Text(label, fontSize = 11.5.sp, color = c.textSecondary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.ink)
        }
    }
}
