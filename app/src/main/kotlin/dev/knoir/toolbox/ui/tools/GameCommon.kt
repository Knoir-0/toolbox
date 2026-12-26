package dev.knoir.toolbox.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.knoir.toolbox.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Shared opponent mode for Toolbox board games (Chess, Checkers, Tic-Tac-Toe).
 */
enum class BoardGameMode(val label: String) {
  VS_BOT("vs Bot"),
  TWO_PLAYER("2 Players"),
}

/**
 * Shared AI difficulty tiers for Toolbox board games.
 */
enum class BoardGameDifficulty(val label: String) {
  EASY("Easy"),
  MEDIUM("Medium"),
  HARD("Hard");

  fun next(): BoardGameDifficulty = when (this) {
    EASY -> MEDIUM
    MEDIUM -> HARD
    HARD -> EASY
  }
}

/**
 * Compact 3-column scoreboard card used across Games tools to display wins, draws, and active-turn accents.
 */
@Composable
internal fun GameScoreboardRow(
  leftLabel: String,
  leftScore: Int,
  leftActive: Boolean,
  leftAccent: Color,
  centerLabel: String,
  centerScore: Int,
  rightLabel: String,
  rightScore: Int,
  rightActive: Boolean,
  rightAccent: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    GameScoreTile(
      label = leftLabel,
      score = leftScore,
      isActive = leftActive,
      accentColor = leftAccent,
      modifier = Modifier.weight(1f),
    )
    GameScoreTile(
      label = centerLabel,
      score = centerScore,
      isActive = false,
      accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(0.85f),
    )
    GameScoreTile(
      label = rightLabel,
      score = rightScore,
      isActive = rightActive,
      accentColor = rightAccent,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun GameScoreTile(
  label: String,
  score: Int,
  isActive: Boolean,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val containerColor = if (isActive) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  }
  val borderColor = if (isActive) {
    accentColor.copy(alpha = 0.7f)
  } else {
    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
  }
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = score.toString(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
