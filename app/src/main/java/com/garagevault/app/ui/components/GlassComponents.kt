package com.garagevault.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.garagevault.app.ui.theme.BgGradientBottomDark
import com.garagevault.app.ui.theme.BgGradientBottomLight
import com.garagevault.app.ui.theme.BgGradientMidDark
import com.garagevault.app.ui.theme.BgGradientMidLight
import com.garagevault.app.ui.theme.BgGradientTopDark
import com.garagevault.app.ui.theme.BgGradientTopLight
import com.garagevault.app.ui.theme.GlassBorderDark
import com.garagevault.app.ui.theme.GlassBorderLight
import com.garagevault.app.ui.theme.GlassFillDark
import com.garagevault.app.ui.theme.GlassFillLight
import com.garagevault.app.ui.theme.LogoGradientEnd
import com.garagevault.app.ui.theme.LogoGradientStart

fun vaultBackgroundBrush(darkTheme: Boolean): Brush {
    val colors = if (darkTheme) {
        listOf(BgGradientTopDark, BgGradientMidDark, BgGradientBottomDark)
    } else {
        listOf(BgGradientTopLight, BgGradientMidLight, BgGradientBottomLight)
    }
    return Brush.verticalGradient(colors)
}

fun Modifier.glassSurface(
    darkTheme: Boolean,
    shape: Shape = RoundedCornerShape(18.dp)
): Modifier {
    val fill = if (darkTheme) GlassFillDark else GlassFillLight
    val border = if (darkTheme) GlassBorderDark else GlassBorderLight
    return this
        .clip(shape)
        .background(fill)
        .border(1.dp, border, shape)
}

@Composable
fun LogoGradientBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(11.dp),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(LogoGradientStart, LogoGradientEnd))),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun GlassCircleIconButton(
    modifier: Modifier = Modifier,
    darkTheme: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (darkTheme) GlassFillDark else GlassFillLight)
            .border(1.dp, if (darkTheme) GlassBorderDark else GlassBorderLight, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
