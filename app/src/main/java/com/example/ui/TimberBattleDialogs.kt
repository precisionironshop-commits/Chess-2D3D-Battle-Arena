package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.AiDifficulty
import com.example.chess.BattleSpeed
import com.example.chess.BoardTheme
import com.example.chess.MilitaryRank
import com.example.chess.ChessPuzzle
import com.example.chess.ChessPuzzles
import com.example.chess.GameMode
import com.example.chess.GameStats
import com.example.chess.GameStatus
import com.example.chess.MatchReviewSummary
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.PuzzleCategory
import com.example.chess.TabletopArena
import com.example.chess.TimeControl
import com.example.chess.TurningPoint
import com.example.ui.theme.BattleAmber
import com.example.ui.theme.BattleCrimson
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WalnutBorder
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutSurface

@Composable
fun BattleShowcaseOverlay(
  onSelectPiece: (PieceType, Boolean, Int) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  var variant by remember { mutableStateOf(0) }
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg.copy(alpha = 0.62f))
      .clickable(onClick = onDismiss)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 460.dp)
        .clickable(enabled = false, onClick = {}),
      shape = RoundedCornerShape(24.dp),
      color = WalnutSurface.copy(alpha = 0.96f),
      border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.55f)),
      tonalElevation = 8.dp,
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.title_battle_showcase),
            style = MaterialTheme.typography.headlineSmall,
            color = BrassGold,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_showcase_button"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_close), tint = ParchmentMuted)
          }
        }
        Text(
          text = "Two signature 3D animations per piece · Theme-matched effects.",
          style = MaterialTheme.typography.bodySmall,
          color = ParchmentMuted,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = variant == 0,
            onClick = { variant = 0 },
            label = { Text("Style 1 · Classic") },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
            modifier = Modifier.testTag("showcase_style_0"),
          )
          FilterChip(
            selected = variant == 1,
            onClick = { variant = 1 },
            label = { Text("Style 2 · Alternate") },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
            modifier = Modifier.testTag("showcase_style_1"),
          )
        }
        Spacer(Modifier.height(12.dp))

        val items = if (variant == 0) {
          listOf(
            Triple(PieceType.PAWN, "Hammer Squish", Icons.Rounded.Gavel),
            Triple(PieceType.KNIGHT, "Lance Joust", Icons.Rounded.Shield),
            Triple(PieceType.ROOK, "Siege Cannon", Icons.Rounded.LocalFireDepartment),
            Triple(PieceType.BISHOP, "Lightning Smite", Icons.Rounded.Bolt),
            Triple(PieceType.QUEEN, "Blade Cyclone", Icons.Rounded.AutoAwesome),
            Triple(PieceType.KING, "Royal Decree", Icons.Rounded.WorkspacePremium),
          )
        } else {
          listOf(
            Triple(PieceType.PAWN, "Shield Bash Toss", Icons.Rounded.Shield),
            Triple(PieceType.KNIGHT, "Warhorse Slam", Icons.Rounded.Whatshot),
            Triple(PieceType.ROOK, "Iron Ram Charge", Icons.Rounded.Gavel),
            Triple(PieceType.BISHOP, "Sunburst Pillar", Icons.Rounded.Bolt),
            Triple(PieceType.QUEEN, "Twin Crescent", Icons.Rounded.AutoAwesome),
            Triple(PieceType.KING, "Crown Shockwave", Icons.Rounded.WorkspacePremium),
          )
        }

        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(items) { (type, moveName, icon) ->
            ShowcaseCard(
              pieceType = type,
              moveName = moveName,
              icon = icon,
              onClick = { onSelectPiece(type, false, variant) },
            )
          }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
          onClick = { onSelectPiece(PieceType.PAWN, true, 0) },
          shape = RoundedCornerShape(16.dp),
          color = BattleCrimson.copy(alpha = 0.25f),
          border = BorderStroke(1.2.dp, BattleAmber),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("showcase_giant_slayer"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Whatshot,
              contentDescription = null,
              tint = BattleAmber,
              modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "Giant Slayer Bonus",
                style = MaterialTheme.typography.titleSmall,
                color = BrassGold,
              )
              Text(
                text = "Pawn vs Queen · Mega-Hammer Squish!",
                style = MaterialTheme.typography.bodySmall,
                color = IvoryText.copy(alpha = 0.88f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ShowcaseCard(
  pieceType: PieceType,
  moveName: String,
  icon: ImageVector,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = WalnutElevated,
    border = BorderStroke(1.dp, WalnutBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("showcase_${pieceType.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = pieceType.displayName,
        tint = BattleAmber,
        modifier = Modifier.size(22.dp),
      )
      Spacer(Modifier.width(10.dp))
      Column {
        Text(text = pieceType.displayName, style = MaterialTheme.typography.titleSmall, color = IvoryText)
        Text(text = moveName, style = MaterialTheme.typography.bodySmall, color = BrassGold)
      }
    }
  }
}

@Composable
fun SettingsStatsOverlay(
  theme: BoardTheme,
  arena: TabletopArena,
  speed: BattleSpeed,
  brightness: Float,
  lightWarmth: Float,
  hapticsEnabled: Boolean,
  autoFlipPassPlay: Boolean,
  stats: GameStats,
  onSelectTheme: (BoardTheme) -> Unit,
  onSelectArena: (TabletopArena) -> Unit,
  onSelectSpeed: (BattleSpeed) -> Unit,
  onBrightnessChange: (Float) -> Unit,
  onWarmthChange: (Float) -> Unit,
  onToggleHaptics: () -> Unit,
  onToggleAutoFlipPassPlay: () -> Unit,
  onResetStats: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg.copy(alpha = 0.65f))
      .clickable(onClick = onDismiss)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 430.dp)
        .clickable(enabled = false, onClick = {}),
      shape = RoundedCornerShape(24.dp),
      color = WalnutSurface.copy(alpha = 0.96f),
      border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.55f)),
      tonalElevation = 8.dp,
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(22.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.title_settings_stats),
            style = MaterialTheme.typography.headlineSmall,
            color = BrassGold,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_settings_stats_button"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_close), tint = ParchmentMuted)
          }
        }

        Spacer(Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.label_theme),
          style = MaterialTheme.typography.labelLarge,
          color = ParchmentMuted,
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          BoardTheme.entries.forEach { t ->
            val unlocked = t.isUnlockedFor(stats.currentRank)
            val selected = t == theme && unlocked
            Surface(
              onClick = { if (unlocked) onSelectTheme(t) },
              enabled = unlocked,
              shape = RoundedCornerShape(14.dp),
              color = if (selected) WalnutElevated else EspressoBg.copy(alpha = 0.45f),
              border = BorderStroke(
                1.2.dp,
                if (selected) BrassGold else if (unlocked) WalnutBorder else WalnutBorder.copy(alpha = 0.45f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .alpha(if (unlocked) 1f else 0.58f)
                .testTag("theme_${t.name.lowercase()}"),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = t.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) BrassGold else if (unlocked) IvoryText else ParchmentMuted,
                  )
                  when {
                    selected -> Text(
                      text = "Active",
                      style = MaterialTheme.typography.labelMedium,
                      color = BrassGold,
                    )
                    !unlocked && t.requiredRank != null -> Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = ParchmentMuted,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = "${t.requiredRank.roman} · ${t.requiredRank.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMuted,
                      )
                    }
                  }
                }
                PieceStyleLineupRow(
                  theme = t,
                  height = 50.dp,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        Text(
          text = "Tabletop Environment",
          style = MaterialTheme.typography.labelLarge,
          color = ParchmentMuted,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TabletopArena.entries.forEach { a ->
            val selected = a == arena
            Surface(
              onClick = { onSelectArena(a) },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) BrassGold else EspressoBg.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, if (selected) BrassGold else WalnutBorder),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("arena_${a.name.lowercase()}"),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                  text = when (a) {
                    TabletopArena.TAVERN -> "Tavern"
                    TabletopArena.COURTYARD -> "Courtyard"
                    TabletopArena.LIBRARY -> "Library"
                  },
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) EspressoBg else IvoryText,
                  maxLines = 1,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(16.dp))
        Text(
          text = "Lighting",
          style = MaterialTheme.typography.labelLarge,
          color = ParchmentMuted,
        )
        Spacer(Modifier.height(8.dp))
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = EspressoBg.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.BrightnessLow, contentDescription = null, tint = ParchmentMuted, modifier = Modifier.size(18.dp))
              Slider(
                value = brightness,
                onValueChange = onBrightnessChange,
                valueRange = 0.55f..1.85f,
                colors = SliderDefaults.colors(
                  thumbColor = BrassGold,
                  activeTrackColor = BrassGold,
                  inactiveTrackColor = WalnutBorder,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("brightness_slider"),
              )
              Icon(Icons.Rounded.WbSunny, contentDescription = stringResource(R.string.cd_brightness_slider), tint = BrassGold, modifier = Modifier.size(18.dp))
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.AcUnit, contentDescription = "Cool light", tint = Color(0xFF90C8FF), modifier = Modifier.size(18.dp))
              Slider(
                value = lightWarmth,
                onValueChange = onWarmthChange,
                valueRange = -1f..1f,
                colors = SliderDefaults.colors(
                  thumbColor = BrassGold,
                  activeTrackColor = Color(0xFFFFB854),
                  inactiveTrackColor = Color(0xFF6DA6E6),
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("warmth_slider"),
              )
              Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Warm light", tint = Color(0xFFFFA84B), modifier = Modifier.size(18.dp))
            }
          }
        }

        Spacer(Modifier.height(16.dp))
        Text(
          text = stringResource(R.string.label_battle_speed),
          style = MaterialTheme.typography.labelLarge,
          color = ParchmentMuted,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          BattleSpeed.entries.forEach { s ->
            FilterChip(
              selected = speed == s,
              onClick = { onSelectSpeed(s) },
              label = { Text(s.label, maxLines = 1) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = BrassGold,
                selectedLabelColor = EspressoBg,
              ),
              modifier = Modifier.testTag("speed_${s.name.lowercase()}"),
            )
          }
        }

        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.label_haptics),
            style = MaterialTheme.typography.titleSmall,
            color = IvoryText,
          )
          Switch(
            checked = hapticsEnabled,
            onCheckedChange = { onToggleHaptics() },
            colors = SwitchDefaults.colors(
              checkedThumbColor = EspressoBg,
              checkedTrackColor = BrassGold,
            ),
            modifier = Modifier.testTag("haptics_switch"),
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.label_auto_flip_pass_play),
            style = MaterialTheme.typography.titleSmall,
            color = IvoryText,
          )
          Switch(
            checked = autoFlipPassPlay,
            onCheckedChange = { onToggleAutoFlipPassPlay() },
            colors = SwitchDefaults.colors(
              checkedThumbColor = EspressoBg,
              checkedTrackColor = BrassGold,
            ),
            modifier = Modifier.testTag("auto_flip_switch"),
          )
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = WalnutBorder.copy(alpha = 0.7f))
        Spacer(Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.label_lifetime_stats),
            style = MaterialTheme.typography.labelLarge,
            color = BrassGold,
          )
          TextButton(
            onClick = onResetStats,
            modifier = Modifier.testTag("reset_stats_button"),
          ) {
            Text(stringResource(R.string.btn_reset_stats), color = ParchmentMuted, style = MaterialTheme.typography.labelMedium)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StatPill("Hard Strk", "${stats.hardWinStreak}/2", Modifier.weight(1f))
          StatPill("W-D-L", "${stats.totalWins}-${stats.drawsAi}-${stats.lossesAi}", Modifier.weight(1.2f))
          StatPill("Puzzles", "${stats.puzzleStreak}/${stats.bestPuzzleStreak}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        RankLadderCard(stats = stats)
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatPill("Bram", stats.winsSquire.toString(), Modifier.weight(1f))
          StatPill("Alden", stats.winsKnight.toString(), Modifier.weight(1f))
          StatPill("Isolde", stats.winsBishop.toString(), Modifier.weight(1f))
          StatPill("Vaelor", stats.winsMaster.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = EspressoBg.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.65f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Captures (${stats.totalCaptures} total)",
              style = MaterialTheme.typography.labelMedium,
              color = ParchmentMuted,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              PieceType.entries.forEach { t ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(t.glyph, fontSize = 18.sp, color = BrassGold)
                  Text(
                    text = "${stats.capturesByPiece[t] ?: 0}",
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = WalnutElevated,
    border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.7f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(text = value, style = MaterialTheme.typography.titleMedium, color = BrassGold)
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
    }
  }
}

@Composable
fun NewMatchOverlay(
  currentMode: GameMode,
  currentColor: PieceColor,
  currentDifficulty: AiDifficulty,
  currentTimeControl: TimeControl,
  autoFlipPassPlay: Boolean,
  stats: GameStats,
  onToggleAutoFlipPassPlay: () -> Unit,
  onStart: (GameMode, PieceColor, AiDifficulty, TimeControl) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  var mode by remember { mutableStateOf(if (currentMode == GameMode.PUZZLE) GameMode.VS_AI else currentMode) }
  var color by remember { mutableStateOf(currentColor) }
  var difficulty by remember { mutableStateOf(currentDifficulty) }
  var timeControl by remember { mutableStateOf(currentTimeControl) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg.copy(alpha = 0.65f))
      .clickable(onClick = onDismiss)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .clickable(enabled = false, onClick = {}),
      shape = RoundedCornerShape(24.dp),
      color = WalnutSurface.copy(alpha = 0.96f),
      border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.55f)),
      tonalElevation = 8.dp,
    ) {
      Column(modifier = Modifier.padding(22.dp).verticalScroll(rememberScrollState())) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.title_new_match),
            style = MaterialTheme.typography.headlineSmall,
            color = BrassGold,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_new_match_button"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_close), tint = ParchmentMuted)
          }
        }

        Spacer(Modifier.height(14.dp))
        Text(text = stringResource(R.string.label_mode), style = MaterialTheme.typography.labelLarge, color = ParchmentMuted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          listOf(GameMode.VS_AI, GameMode.PASS_AND_PLAY).forEach { m ->
            FilterChip(
              selected = mode == m,
              onClick = { mode = m },
              label = { Text(m.label) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
              modifier = Modifier.testTag("mode_${m.name.lowercase()}"),
            )
          }
        }

        Spacer(Modifier.height(14.dp))
        Text(text = stringResource(R.string.label_time_control), style = MaterialTheme.typography.labelLarge, color = ParchmentMuted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TimeControl.entries.forEach { tc ->
            FilterChip(
              selected = timeControl == tc,
              onClick = { timeControl = tc },
              label = { Text(tc.label, maxLines = 1) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
              modifier = Modifier.testTag("tc_${tc.name.lowercase()}"),
            )
          }
        }

        if (mode == GameMode.PASS_AND_PLAY) {
          Spacer(Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.label_auto_flip_pass_play),
              style = MaterialTheme.typography.titleSmall,
              color = IvoryText,
            )
            Switch(
              checked = autoFlipPassPlay,
              onCheckedChange = { onToggleAutoFlipPassPlay() },
              colors = SwitchDefaults.colors(
                checkedThumbColor = EspressoBg,
                checkedTrackColor = BrassGold,
              ),
              modifier = Modifier.testTag("new_match_auto_flip_switch"),
            )
          }
        }

        if (mode == GameMode.VS_AI) {
          Spacer(Modifier.height(14.dp))
          Text(text = stringResource(R.string.label_play_as), style = MaterialTheme.typography.labelLarge, color = ParchmentMuted)
          Spacer(Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PieceColor.entries.forEach { c ->
              FilterChip(
                selected = color == c,
                onClick = { color = c },
                label = { Text(if (c == PieceColor.WHITE) stringResource(R.string.label_white) else stringResource(R.string.label_black)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
                modifier = Modifier.testTag("color_${c.name.lowercase()}"),
              )
            }
          }

          Spacer(Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(text = "Opponents", style = MaterialTheme.typography.labelLarge, color = ParchmentMuted)
            val rank = stats.currentRank
            Text(
              text = "${rank.roman} · ${rank.title}",
              style = MaterialTheme.typography.labelMedium,
              color = BrassGold,
            )
          }
          Spacer(Modifier.height(8.dp))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AiDifficulty.entries.forEach { d ->
              val selected = difficulty == d
              val wins = stats.winsAgainst(d)
              Surface(
                onClick = { difficulty = d },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) WalnutElevated else EspressoBg.copy(alpha = 0.45f),
                border = BorderStroke(1.2.dp, if (selected) BrassGold else WalnutBorder),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("diff_${d.name.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (selected) BrassGold.copy(alpha = 0.24f) else WalnutSurface),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(text = d.glyph, fontSize = 18.sp, color = if (selected) BrassGold else IvoryText)
                    }
                    Column {
                      Text(
                        text = "${d.opponentName} · ${d.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) BrassGold else IvoryText,
                      )
                      Text(
                        text = d.styleTag,
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMuted,
                      )
                    }
                  }
                  if (wins > 0) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = "Defeated $wins times",
                      tint = Color(0xFF66D87B),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(20.dp))
        Button(
          onClick = { onStart(mode, color, difficulty, timeControl) },
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("start_match_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = EspressoBg),
        ) {
          Text(text = stringResource(R.string.btn_start_match), style = MaterialTheme.typography.titleMedium)
        }
      }
    }
  }
}

@Composable
fun PuzzlesOverlay(
  solvedIds: Set<String>,
  currentStreak: Int,
  bestStreak: Int,
  onSelectPuzzle: (ChessPuzzle) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  var selectedCategory by remember { mutableStateOf(PuzzleCategory.ALL) }
  val visiblePuzzles = remember(selectedCategory) {
    if (selectedCategory == PuzzleCategory.ALL) ChessPuzzles.all
    else ChessPuzzles.all.filter { it.category == selectedCategory }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg.copy(alpha = 0.65f))
      .clickable(onClick = onDismiss)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 440.dp)
        .clickable(enabled = false, onClick = {}),
      shape = RoundedCornerShape(24.dp),
      color = WalnutSurface.copy(alpha = 0.96f),
      border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.55f)),
      tonalElevation = 8.dp,
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Extension, contentDescription = null, tint = BrassGold, modifier = Modifier.size(22.dp))
            Text(
              text = stringResource(R.string.title_puzzles),
              style = MaterialTheme.typography.headlineSmall,
              color = BrassGold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_puzzles_button"),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_close), tint = ParchmentMuted)
          }
        }
        Text(
          text = "Solved ${solvedIds.size}/${ChessPuzzles.all.size} · Streak $currentStreak (Best $bestStreak)",
          style = MaterialTheme.typography.bodySmall,
          color = ParchmentMuted,
        )
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PuzzleCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(if (cat == PuzzleCategory.ALL) "All" else "M${cat.ordinal}", maxLines = 1) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = EspressoBg),
              modifier = Modifier.testTag("puzzle_cat_${cat.name.lowercase()}"),
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          visiblePuzzles.forEach { p ->
            val solved = p.id in solvedIds
            Surface(
              onClick = { onSelectPuzzle(p) },
              shape = RoundedCornerShape(14.dp),
              color = if (solved) WalnutElevated else EspressoBg.copy(alpha = 0.48f),
              border = BorderStroke(1.dp, if (solved) Color(0xFF66D87B).copy(alpha = 0.72f) else WalnutBorder),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("puzzle_${p.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(text = p.title, style = MaterialTheme.typography.titleSmall, color = IvoryText)
                  Text(text = p.goal, style = MaterialTheme.typography.bodySmall, color = BrassGold)
                }
                if (solved) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Solved",
                    tint = Color(0xFF66D87B),
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun PromotionPickerOverlay(
  color: PieceColor,
  onSelect: (PieceType) -> Unit,
  onCancel: () -> Unit,
) {
  BackHandler(onBack = onCancel)
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg.copy(alpha = 0.65f))
      .clickable(onClick = onCancel)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = WalnutSurface,
      border = BorderStroke(1.5.dp, BrassGold),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 380.dp)
        .clickable(enabled = false, onClick = {}),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(text = stringResource(R.string.title_promote_pawn), style = MaterialTheme.typography.headlineSmall, color = BrassGold)
        Spacer(Modifier.height(16.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
            Surface(
              onClick = { onSelect(type) },
              shape = RoundedCornerShape(14.dp),
              color = WalnutElevated,
              border = BorderStroke(1.dp, WalnutBorder),
              modifier = Modifier
                .size(68.dp)
                .testTag("promote_${type.name.lowercase()}"),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = type.glyph,
                  fontSize = 30.sp,
                  color = if (color == PieceColor.WHITE) IvoryText else Color(0xFF9E7B5B),
                )
                Text(text = type.displayName, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun GameOverOverlay(
  status: GameStatus,
  loserTurn: PieceColor,
  currentRank: MilitaryRank? = null,
  promotedToRank: MilitaryRank? = null,
  newlyUnlockedSets: List<String> = emptyList(),
  nextRankHint: String? = null,
  matchReview: MatchReviewSummary? = null,
  turningPoint: TurningPoint? = null,
  onJumpToTurningPoint: (() -> Unit)? = null,
  canReviewMoves: Boolean = true,
  onPlayAgain: () -> Unit,
  onReviewMoves: () -> Unit,
  onMainMenu: () -> Unit,
) {
  val headline = when (status) {
    GameStatus.CHECKMATE, GameStatus.TIMEOUT, GameStatus.RESIGNED ->
      if (loserTurn == PieceColor.BLACK) stringResource(R.string.label_white_wins) else stringResource(R.string.label_black_wins)
    GameStatus.STALEMATE -> stringResource(R.string.label_stalemate)
    else -> stringResource(R.string.label_draw)
  }
  val sub = when (status) {
    GameStatus.CHECKMATE -> stringResource(R.string.label_checkmate)
    GameStatus.TIMEOUT -> stringResource(R.string.label_timeout)
    GameStatus.RESIGNED -> stringResource(R.string.label_resigned)
    GameStatus.DRAW_INSUFFICIENT -> "Insufficient material"
    GameStatus.DRAW_FIFTY_MOVE -> "50-move rule"
    GameStatus.DRAW_REPETITION -> "Threefold repetition"
    else -> "No legal moves"
  }

  val isWin = status == GameStatus.CHECKMATE || status == GameStatus.TIMEOUT || status == GameStatus.RESIGNED

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg.copy(alpha = 0.45f))
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = WalnutSurface.copy(alpha = 0.96f),
      border = BorderStroke(2.dp, if (isWin) BrassGold else WalnutBorder),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 380.dp),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = sub,
          style = MaterialTheme.typography.labelLarge,
          color = if (isWin) BattleCrimson else ParchmentMuted,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = headline,
          style = MaterialTheme.typography.displayMedium,
          color = BrassGold,
          textAlign = TextAlign.Center,
        )
        if (currentRank != null) {
          Spacer(Modifier.height(10.dp))
          val promoted = promotedToRank != null
          val badgeText = if (promotedToRank != null) {
            "PROMOTED · ${promotedToRank.roman} ${promotedToRank.title}"
          } else {
            "Rank ${currentRank.roman} · ${currentRank.title}"
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = EspressoBg.copy(alpha = 0.6f),
            border = BorderStroke(
              1.dp,
              if (promoted) Color(0xFF66D87B).copy(alpha = 0.75f) else BrassGold.copy(alpha = 0.5f),
            ),
            modifier = Modifier.testTag("gameover_rank_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = if (currentRank == MilitaryRank.LORD_COMMANDER) Icons.Rounded.WorkspacePremium else Icons.Rounded.Shield,
                contentDescription = null,
                tint = if (promoted) Color(0xFF66D87B) else BrassGold,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelLarge,
                color = if (promoted) Color(0xFF66D87B) else BrassGold,
              )
            }
          }
          if (newlyUnlockedSets.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Unlocked set: ${newlyUnlockedSets.joinToString(", ")}",
              style = MaterialTheme.typography.labelMedium,
              color = BrassGold,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )
          }
          if (!nextRankHint.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = nextRankHint,
              style = MaterialTheme.typography.labelSmall,
              color = ParchmentMuted,
              textAlign = TextAlign.Center,
            )
          }
        }
        if (matchReview != null) {
          Spacer(Modifier.height(12.dp))
          MatchReviewCard(review = matchReview)
        }
        if (turningPoint != null && onJumpToTurningPoint != null) {
          Spacer(Modifier.height(8.dp))
          Surface(
            onClick = onJumpToTurningPoint,
            shape = RoundedCornerShape(10.dp),
            color = WalnutElevated,
            border = BorderStroke(1.dp, BattleAmber.copy(alpha = 0.65f)),
            modifier = Modifier.testTag("gameover_turning_point_chip"),
          ) {
            val dot = if (turningPoint.color == PieceColor.WHITE) "." else "..."
            Text(
              text = "Key swing: ${turningPoint.moveNumber}$dot${turningPoint.notation} (${turningPoint.swingPawnsLabel})",
              style = MaterialTheme.typography.labelMedium,
              color = BrassGold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
        Spacer(Modifier.height(18.dp))
        Button(
          onClick = onPlayAgain,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("play_again_button"),
          colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = EspressoBg),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(stringResource(R.string.btn_play_again), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onReviewMoves,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("gameover_review_button"),
          border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text(
            if (canReviewMoves) stringResource(R.string.btn_review_moves) else "View Board",
            color = BrassGold,
          )
        }
        Spacer(Modifier.height(6.dp))
        TextButton(
          onClick = onMainMenu,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("gameover_main_menu_button"),
        ) {
          Text(stringResource(R.string.btn_main_menu), color = IvoryText)
        }
      }
    }
  }
}

@Composable
private fun RankLadderCard(stats: GameStats) {
  val current = stats.currentRank
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = EspressoBg.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.65f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("stats_rank_ladder_card"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Military Ranks",
          style = MaterialTheme.typography.labelMedium,
          color = ParchmentMuted,
        )
        Text(
          text = "${current.roman} · ${current.title}",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = BrassGold,
        )
      }
      MilitaryRank.entries.forEach { rank ->
        val isCurrent = rank == current
        val unlocked = rank.tier <= current.tier
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isCurrent) BrassGold.copy(alpha = 0.14f) else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = rank.roman,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (isCurrent) BrassGold else if (unlocked) IvoryText else ParchmentMuted.copy(alpha = 0.6f),
              modifier = Modifier.width(24.dp),
            )
            Column {
              val rewardSet = BoardTheme.entries.firstOrNull { it.requiredRank == rank }
              Text(
                text = rank.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (isCurrent) BrassGold else if (unlocked) IvoryText else ParchmentMuted.copy(alpha = 0.7f),
              )
              Text(
                text = if (rewardSet != null) "${rank.requirement} · Unlocks ${rewardSet.label}" else rank.requirement,
                style = MaterialTheme.typography.labelSmall,
                color = if (rewardSet != null && unlocked) BrassGold.copy(alpha = 0.9f) else ParchmentMuted.copy(alpha = if (unlocked) 0.85f else 0.6f),
              )
            }
          }
          if (unlocked) {
            Icon(
              imageVector = if (rank == MilitaryRank.LORD_COMMANDER) Icons.Rounded.WorkspacePremium else Icons.Rounded.CheckCircle,
              contentDescription = "Unlocked",
              tint = if (isCurrent) BrassGold else Color(0xFF66D87B),
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MatchReviewCard(review: MatchReviewSummary) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = EspressoBg.copy(alpha = 0.56f),
    border = BorderStroke(1.dp, WalnutBorder.copy(alpha = 0.8f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("gameover_accuracy_card"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "ACCURACY",
          style = MaterialTheme.typography.labelSmall,
          color = ParchmentMuted,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp,
        )
        Text(
          text = "White vs Black",
          style = MaterialTheme.typography.labelSmall,
          color = ParchmentMuted.copy(alpha = 0.78f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AccuracyMeter("White", review.whiteAccuracy, IvoryText, Modifier.weight(1f))
        AccuracyMeter("Black", review.blackAccuracy, Color(0xFFD1A473), Modifier.weight(1f))
      }
      HorizontalDivider(color = WalnutBorder.copy(alpha = 0.45f))
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        QualityCountRow("★ Best", review.whiteBest, review.blackBest, Color(0xFF66D87B))
        QualityCountRow("?! Inacc.", review.whiteInaccuracies, review.blackInaccuracies, Color(0xFFF3D16B))
        QualityCountRow("? Mist.", review.whiteMistakes, review.blackMistakes, Color(0xFFEFA854))
        QualityCountRow("?? Blund.", review.whiteBlunders, review.blackBlunders, Color(0xFFEF6C64))
      }
    }
  }
}

@Composable
private fun AccuracyMeter(label: String, accuracy: Float, accent: Color, modifier: Modifier = Modifier) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = ParchmentMuted)
      Text(
        text = "%.1f%%".format(accuracy),
        style = MaterialTheme.typography.titleSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(WalnutElevated),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth((accuracy / 100f).coerceIn(0f, 1f))
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp))
          .background(accent),
      )
    }
  }
}

@Composable
private fun QualityCountRow(label: String, whiteCount: Int, blackCount: Int, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = whiteCount.toString(),
      style = MaterialTheme.typography.labelMedium,
      color = IvoryText,
      modifier = Modifier.width(28.dp),
      textAlign = TextAlign.Start,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      fontWeight = FontWeight.SemiBold,
      textAlign = TextAlign.Center,
    )
    Text(
      text = blackCount.toString(),
      style = MaterialTheme.typography.labelMedium,
      color = ParchmentMuted,
      modifier = Modifier.width(28.dp),
      textAlign = TextAlign.End,
    )
  }
}

@Composable
fun ResignConfirmOverlay(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(EspressoBg.copy(alpha = 0.62f))
      .clickable(onClick = onDismiss)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = WalnutSurface.copy(alpha = 0.96f),
      border = BorderStroke(1.5.dp, BattleCrimson.copy(alpha = 0.85f)),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 340.dp)
        .clickable(enabled = false, onClick = {}),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = stringResource(R.string.title_resign_confirm),
          style = MaterialTheme.typography.headlineSmall,
          color = BrassGold,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.body_resign_confirm),
          style = MaterialTheme.typography.bodyMedium,
          color = ParchmentMuted,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("resign_cancel_button"),
            border = BorderStroke(1.dp, WalnutBorder),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(stringResource(R.string.btn_keep_playing), color = IvoryText, maxLines = 1)
          }
          Button(
            onClick = onConfirm,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("resign_confirm_button"),
            colors = ButtonDefaults.buttonColors(containerColor = BattleCrimson, contentColor = IvoryText),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(stringResource(R.string.btn_resign), maxLines = 1)
          }
        }
      }
    }
  }
}
