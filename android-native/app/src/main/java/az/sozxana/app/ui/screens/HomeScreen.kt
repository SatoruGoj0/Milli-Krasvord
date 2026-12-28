package az.sozxana.app.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.ThemePreference
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.components.NeonGradientButton
import az.sozxana.app.ui.components.NeonOrbitalMedallion
import az.sozxana.app.ui.components.NeonProgressBar
import az.sozxana.app.ui.components.SoxzanaLogo
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState

@Composable
fun HomeScreen(
    uiState: AppUiState,
    onPlay: (puzzleId: String, mode: GameMode) -> Unit,
    onToggleTheme: () -> Unit,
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
        ?.takeIf { !it.isCompleted && uiState.isPuzzleIdUnlocked(it.puzzleId) }
        ?: snap.sessions.values.firstOrNull { !it.isCompleted && uiState.isPuzzleIdUnlocked(it.puzzleId) }

    val activePuzzle = activeSession?.let { sess -> allPuzzles.firstOrNull { it.id == sess.puzzleId } }
    val activeProgress = if (activePuzzle != null) {
        CrosswordEngine.calculateProgress(activePuzzle, activeSession)
    } else null

    val nextUnsolved = uiState.currentFrontierLevel()
    val totalStars = snap.completions.values.sumOf { it.stars }
    val completedCount = uiState.builtInPuzzles.count { it.id in snap.completions }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Glass Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SoxzanaLogo(fontSize = 19.sp, crestSize = 38.dp, showSubtitle = true)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Coin pill matching HTML .balance / .coin
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.panelStart)
                            .border(1.dp, c.panelBorder, CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(c.coinBg)
                                .border(1.dp, c.coinBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✦", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c.coinText)
                        }
                        Text(
                            text = "${snap.wallet.balance}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.coinText
                        )
                    }

                    // 1-tap Aurora Light ↔ Neon Dark toggle
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c.panelStart)
                            .border(1.dp, c.panelBorder, CircleShape)
                            .clickable(onClick = onToggleTheme),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (c.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Tema dəyiş",
                            tint = c.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c.panelStart)
                            .border(1.dp, c.panelBorder, CircleShape)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Parametrlər",
                            tint = c.ink,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Signature Neon/Aurora Hero Banner (matching .hero + .medallion)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = if (c.isDark) Color(0x99080B19) else Color(0x38737EAF),
                        spotColor = if (c.isDark) Color(0x99080B19) else Color(0x38737EAF)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(c.heroStart, c.heroMid, c.heroEnd),
                            start = Offset(0f, 0f),
                            end = Offset(1100f, 700f)
                        )
                    )
                    .border(1.dp, c.heroBorder, RoundedCornerShape(22.dp))
            ) {
                // Hero radial glows + faint grid mesh
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(c.heroGlowA, Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.45f),
                            radius = size.maxDimension * 0.56f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(c.heroGlowB, Color.Transparent),
                            center = Offset(size.width * 0.96f, size.height * 0.95f),
                            radius = size.maxDimension * 0.42f
                        )
                    )
                    val step = 26.dp.toPx()
                    val meshColor = if (c.isDark) Color(0x16B2A7FF) else Color(0x289282E3)
                    var gx = step
                    while (gx < size.width) {
                        drawLine(meshColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < size.height) {
                        drawLine(meshColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += step
                    }
                }

                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "✦  AZƏRBAYCAN · SKANDİNAV",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = if (c.isDark) Color(0xFFBFAAFF) else Color(0xFF7055BA)
                            )
                            Spacer(modifier = Modifier.height(7.dp))

                            val heroTitle = buildAnnotatedString {
                                withStyle(SpanStyle(color = if (c.isDark) Color.White else Color(0xFF24254E))) {
                                    append("Zəkanı\n")
                                }
                                withStyle(
                                    SpanStyle(
                                        brush = Brush.linearGradient(
                                            colors = if (c.isDark) listOf(Color(0xFFB79AFF), Color(0xFF65E8FF))
                                            else listOf(Color(0xFF8144D8), Color(0xFF4359D9), Color(0xFF087F9C))
                                        )
                                    )
                                ) {
                                    append("işıqlandır.")
                                }
                            }
                            Text(
                                text = heroTitle,
                                fontSize = 31.sp,
                                lineHeight = 33.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.3).sp
                            )

                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                text = activePuzzle?.title ?: nextUnsolved?.title ?: "Sözləri kəşf et, xal qazan.",
                                fontSize = 12.5.sp,
                                color = if (c.isDark) Color(0xFFBEC6E5) else Color(0xFF59658A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        NeonOrbitalMedallion(
                            modifier = Modifier.size(116.dp),
                            animate = snap.settings.animations
                        )
                    }

                    if (activeProgress != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Cari tərəqqi", fontSize = 11.sp, color = c.textSecondary)
                            Text("${activeProgress.fillPercent}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.accentCyan)
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        NeonProgressBar(progress = activeProgress.fillPercent / 100f, height = 6.dp)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    NeonGradientButton(
                        onClick = {
                            if (activePuzzle != null) {
                                onPlay(activePuzzle.id, activeSession.mode)
                            } else if (nextUnsolved != null) {
                                onPlay(nextUnsolved.id, GameMode.CLASSIC)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        height = 49.dp
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeSession != null) "Davam et" else "Oyuna başla",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 3-column Glass Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                GlassStatTile(Icons.Rounded.LocalFireDepartment, c.streakText, "${snap.profile.currentStreak} gün", "Seriya", Modifier.weight(1f))
                GlassStatTile(Icons.Rounded.Star, Color(0xFFFFC857), "$totalStars", "Ulduz", Modifier.weight(1f))
                GlassStatTile(Icons.Rounded.CheckCircle, c.success, "$completedCount/${uiState.builtInPuzzles.size}", "Bitmiş", Modifier.weight(1f))
            }
        }

        // Daily Crossword Glass Spotlight
        item {
            GlassPanel(
                onClick = onOpenDaily,
                borderColor = if (dailyDone) c.success.copy(alpha = 0.65f) else c.activeClueBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = if (dailyDone) listOf(c.success, c.success.copy(alpha = 0.7f))
                                    else listOf(c.ctaStart, c.ctaEnd)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (dailyDone) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = if (dailyDone && c.isDark) Color(0xFF0B1F1B) else Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Günün krossvordu",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.ink
                        )
                        Text(
                            text = if (dailyDone) "Bu gün tamamlanıb ✓" else "${AzLocale.formatBakuReadableDate()} • +50 qızıl",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (dailyDone) c.successBg else c.coinBg)
                            .border(1.dp, if (dailyDone) c.success.copy(alpha = 0.45f) else c.coinBorder, CircleShape)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (dailyDone) "Hazır" else "Oyna",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dailyDone) c.success else c.coinText
                        )
                    }
                }
            }
        }

        // Section Label
        item {
            Text(
                text = "OYUN ZALI",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp,
                color = c.textSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }

        // 2x2 Glass Mode Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassModeCard(Icons.Rounded.GridView, "Səviyyələr", "${uiState.builtInPuzzles.size} səviyyə", onOpenLevels, Modifier.weight(1f))
                    GlassModeCard(Icons.AutoMirrored.Rounded.MenuBook, "Kateqoriyalar", "20 mövzu", onOpenCategories, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassModeCard(Icons.Rounded.Timer, "Vaxtla yarış", "Gerisayım", { nextUnsolved?.let { onPlay(it.id, GameMode.TIME_ATTACK) } }, Modifier.weight(1f))
                    GlassModeCard(Icons.Rounded.EmojiEvents, "Nailiyyətlər", "${snap.achievements.size}/8 nişan", onOpenAchievements, Modifier.weight(1f))
                }
            }
        }

        // Constructor Glass Card
        item {
            GlassPanel(
                onClick = onOpenConstructor,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.surfaceMuted)
                            .border(1.dp, c.panelBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Construction, contentDescription = null, tint = c.accentViolet, modifier = Modifier.size(19.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Konstruktor və Sual bazası", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        Text("${uiState.questions.size} sual • Şablon axtarışı (B_K_)", fontSize = 11.5.sp, color = c.textSecondary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = c.accentCyan, modifier = Modifier.size(18.dp))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }
}

@Composable
private fun GlassStatTile(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    GlassPanel(modifier = modifier, shape = RoundedCornerShape(15.dp), elevation = 3.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Text(value, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = c.ink)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, fontSize = 10.5.sp, color = c.textSecondary)
        }
    }
}

@Composable
private fun GlassModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    GlassPanel(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(18.dp), elevation = 4.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.linearGradient(
                            colors = if (c.isDark) listOf(Color(0x557049DB), Color(0x40263C66))
                            else listOf(Color(0xFFE9DFFF), Color(0xFFE1F7FF))
                        )
                    )
                    .border(1.dp, c.activeClueBorder, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (c.isDark) c.accentCyan else c.accentViolet, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(11.dp))
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Text(subtitle, fontSize = 11.5.sp, color = c.textSecondary)
        }
    }
}
