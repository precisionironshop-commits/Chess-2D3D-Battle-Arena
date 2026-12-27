package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TimberBattleColorScheme = darkColorScheme(
  primary = BrassGold,
  onPrimary = EspressoBg,
  primaryContainer = WalnutElevated,
  onPrimaryContainer = IvoryText,
  secondary = MapleHighlight,
  onSecondary = EspressoBg,
  secondaryContainer = WalnutSurface,
  onSecondaryContainer = IvoryText,
  tertiary = BattleCrimson,
  onTertiary = IvoryText,
  background = EspressoBg,
  onBackground = IvoryText,
  surface = WalnutSurface,
  onSurface = IvoryText,
  surfaceVariant = WalnutElevated,
  onSurfaceVariant = ParchmentMuted,
  outline = WalnutBorder,
  outlineVariant = WalnutBorder.copy(alpha = 0.55f),
  error = BattleCrimson,
  onError = IvoryText,
)

private val TimberBattleShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TimberBattleTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TimberBattleColorScheme,
    typography = AppTypography,
    shapes = TimberBattleShapes,
    content = content,
  )
}
