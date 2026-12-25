package az.sozxana.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme

@Composable
fun SoxzanaLogo(
    fontSize: TextUnit = 24.sp,
    dotSize: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = "SözXana",
            fontFamily = NotoSerifFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = (-0.5).sp,
            color = c.ink,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .size(dotSize)
                .background(c.gold)
        )
    }
}
