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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.data.AchievementsCatalog
import az.sozxana.app.domain.model.AchievementIcon
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState

@Composable
fun AchievementsScreen(
    uiState: AppUiState,
    onBack: () -> Unit
) {
    val c = SoxzanaTheme.colors
    val unlocked = uiState.snapshot.achievements

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = c.ink)
                }
                Column {
                    Text("Nailiyyətlər", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.ink)
                    Text("${unlocked.size} / ${AchievementsCatalog.ALL.size} nişan qazanılıb", fontSize = 12.sp, color = c.textSecondary)
                }
            }
        }

        items(AchievementsCatalog.ALL) { ach ->
            val isUnlocked = ach.id in unlocked
            val icon = when (ach.icon) {
                AchievementIcon.FOOTPRINTS -> Icons.Rounded.DirectionsWalk
                AchievementIcon.CROWN -> Icons.Rounded.WorkspacePremium
                AchievementIcon.ZAP -> Icons.Rounded.Bolt
                AchievementIcon.EYE -> Icons.Rounded.Visibility
                AchievementIcon.SHIELD -> Icons.Rounded.Shield
                AchievementIcon.FLAME -> Icons.Rounded.LocalFireDepartment
                AchievementIcon.BOOK -> Icons.Rounded.MenuBook
                AchievementIcon.STAR -> Icons.Rounded.Star
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isUnlocked) 1f else 0.72f),
                shape = RoundedCornerShape(18.dp),
                color = c.surface,
                border = BorderStroke(1.dp, if (isUnlocked) c.success else c.borderSubtle),
                shadowElevation = if (isUnlocked) 2.dp else 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isUnlocked) c.gold else c.surfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = if (isUnlocked) Color(0xFF0E1A2E) else c.textSecondary, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ach.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = c.ink)
                        Text(ach.description, fontSize = 12.sp, color = c.textSecondary)
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isUnlocked) c.successBg else c.surfaceMuted
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = if (isUnlocked) c.success else c.textSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                if (isUnlocked) "Alınıb" else "+${ach.rewardCoins}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isUnlocked) c.success else c.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
