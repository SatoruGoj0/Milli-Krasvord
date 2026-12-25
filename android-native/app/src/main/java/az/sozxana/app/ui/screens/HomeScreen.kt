package az.sozxana.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.ui.components.SoxzanaLogo
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onPlay: (puzzleId: String, mode: GameMode) -> Unit,
    onOpenLevels: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenConstructor: () -> Unit
) {
    val c = SoxzanaTheme.colors
    val snap = uiState.snapshot
    val allPuzzles = uiState.allPuzzles
    val todayBaku = AzLocale.formatBakuDate()
    val dailyDone = todayBaku in snap.dailyHistory

    val activeSession = snap.lastActivePuzzleId
        ?.let { snap.sessions[it] }
        ?.takeIf { !it.isCompleted }
        ?: snap.sessions.values.firstOrNull { !it.isCompleted }

    val activePuzzle = activeSession?.let { sess -> allPuzzles.firstOrNull { it.id == sess.puzzleId } }
    val activeProgress = if (activePuzzle != null && activeSession != null) {
        CrosswordEngine.calculateProgress(activePuzzle, activeSession)
    } else null

    val nextUnsolved = allPuzzles.firstOrNull { it.id !in snap.completions } ?: allPuzzles.firstOrNull()
    val totalStars = snap.completions.values.sumOf { it.stars }
    val completedCount = snap.completions.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SoxzanaLogo(fontSize = 27.sp, dotSize = 8.dp)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenProfile,
                        shape = CircleShape,
                        color = c.surface,
                        border = BorderStroke(1.dp, c.borderSubtle),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = Color(0xFFD9A300),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${snap.wallet.balance}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.ink
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = c.surface,
                        border = BorderStroke(1.dp, c.borderSubtle),
                        shadowElevation = 1.dp
                    ) {
                        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Parametrlər",
                                tint = c.ink,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // Flagship Hero Card (Davam et / Oyuna başla)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = if (c.isDark) Color(0xFF1A2334) else Color(0xFF0E1A2E),
                shadowElevation = 4.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle decorative crossword grid watermark
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(136.dp)
                    ) {
                        val step = size.width / 4f
                        val gridColor = Color.White.copy(alpha = 0.055f)
                        for (r in 0..3) {
                            for (col in 0..3) {
                                if ((r + col) % 2 == 0) {
                                    drawRect(
                                        color = if (r == 0 && col == 2) Color(0x28FFD000) else gridColor,
                                        topLeft = Offset(col * step + 2f, r * step + 2f),
                                        size = Size(step - 4f, step - 4f)
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(c.gold)
                            )
                            Text(
                                text = if (activeSession != null) "YARIMÇIQ OYUN" else "HAZIRSINIZ?",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = Color(0xFFD0DAE9)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = activePuzzle?.title ?: nextUnsolved?.title ?: "SözXana",
                            fontFamily = NotoSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (activePuzzle != null) {
                                "${activePuzzle.rows}×${activePuzzle.columns} • ${activePuzzle.words.size} söz • ${activePuzzle.difficulty.labelAz}"
                            } else if (nextUnsolved != null) {
                                "${nextUnsolved.rows}×${nextUnsolved.columns} • ${nextUnsolved.words.size} söz • ${nextUnsolved.difficulty.labelAz}"
                            } else "Yeni krossvordlar yüklənir...",
                            fontSize = 12.5.sp,
                            color = Color(0xFFB5C2D6)
                        )

                        if (activeProgress != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tamamlanma", fontSize = 11.5.sp, color = Color(0xFFB5C2D6))
                                Text("${activeProgress.fillPercent}%", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = c.gold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { activeProgress.fillPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = c.gold,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                if (activePuzzle != null && activeSession != null) {
                                    onPlay(activePuzzle.id, activeSession.mode)
                                } else if (nextUnsolved != null) {
                                    onPlay(nextUnsolved.id, GameMode.CLASSIC)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.gold,
                                contentColor = Color(0xFF0E1A2E)
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(21.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (activeSession != null) "Davam et" else "Oyuna başla",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Compact Editorial Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChip(
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = Color(0xFFE67E00),
                    value = "${snap.profile.currentStreak}",
                    label = "Seriya",
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    icon = Icons.Rounded.Star,
                    iconTint = Color(0xFFD9A300),
                    value = "$totalStars",
                    label = "Ulduz",
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    icon = Icons.Rounded.CheckCircle,
                    iconTint = c.success,
                    value = "$completedCount/${allPuzzles.size}",
                    label = "Bitmiş",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Crossword Spotlight Card
        item {
            Surface(
                onClick = onOpenDaily,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (dailyDone) c.successBg else c.surface,
                border = BorderStroke(1.dp, if (dailyDone) c.success else c.borderSubtle),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (dailyDone) c.success else c.activeWord),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (dailyDone) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = if (dailyDone) Color.White else Color(0xFF0E1A2E),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Günün krossvordu",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.ink
                        )
                        Text(
                            text = if (dailyDone) "Bu gün tamamlandı • ${AzLocale.formatBakuReadableDate()}"
                            else "${AzLocale.formatBakuReadableDate()} • +50 qızıl",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (dailyDone) Color.Transparent else c.gold)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (dailyDone) "Hazır" else "Oyna",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dailyDone) c.success else Color(0xFF0E1A2E)
                        )
                    }
                }
            }
        }

        // Section Label
        item {
            Text(
                text = "Oyun rejimləri",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = c.textSecondary,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp)
            )
        }

        // 2x2 Mode Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeCard(
                        icon = Icons.Rounded.GridView,
                        title = "Səviyyələr",
                        subtitle = "${allPuzzles.size} krossvord",
                        onClick = onOpenLevels,
                        modifier = Modifier.weight(1f)
                    )
                    ModeCard(
                        icon = Icons.Rounded.MenuBook,
                        title = "Kateqoriyalar",
                        subtitle = "20 mövzu",
                        onClick = onOpenCategories,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeCard(
                        icon = Icons.Rounded.Timer,
                        title = "Vaxtla yarış",
                        subtitle = "Gerisayım",
                        onClick = { nextUnsolved?.let { onPlay(it.id, GameMode.TIME_ATTACK) } },
                        modifier = Modifier.weight(1f)
                    )
                    ModeCard(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "Nailiyyətlər",
                        subtitle = "${snap.achievements.size}/8 nişan",
                        onClick = onOpenAchievements,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Native Constructor & Question Bank Card
        item {
            Surface(
                onClick = onOpenConstructor,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = c.surface,
                border = BorderStroke(1.dp, c.borderSubtle),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.surfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Construction,
                            contentDescription = null,
                            tint = c.ink,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Konstruktor və Sual bazası",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.ink
                        )
                        Text(
                            text = "${uiState.questions.size} sual • Şablon axtarışı (B_K_)",
                            fontSize = 11.5.sp,
                            color = c.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = c.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }
}

@Composable
private fun StatChip(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.borderSubtle),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
                Text(
                    text = value,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = label, fontSize = 11.sp, color = c.textSecondary)
        }
    }
}

@Composable
private fun ModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.borderSubtle),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(c.surfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Text(subtitle, fontSize = 11.5.sp, color = c.textSecondary)
        }
    }
}
