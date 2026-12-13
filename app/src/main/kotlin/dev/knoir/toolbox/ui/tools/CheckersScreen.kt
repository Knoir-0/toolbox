package dev.knoir.toolbox.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.CircleShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun CheckersScreen(
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current

  var mode by remember { mutableStateOf(BoardGameMode.VS_BOT) }
  var difficulty by remember { mutableStateOf(BoardGameDifficulty.MEDIUM) }
  var humanSide by remember { mutableStateOf(CheckersSide.DARK) }
  var boardFlipped by remember { mutableStateOf(false) }

  var stateStack by remember { mutableStateOf(listOf(CheckersEngine.initialState())) }
  val gameState = stateStack.last()

  var selectedSquare by remember { mutableStateOf<CheckersSquare?>(null) }
  var isBotThinking by remember { mutableStateOf(false) }

  var darkWins by remember { mutableIntStateOf(0) }
  var draws by remember { mutableIntStateOf(0) }
  var lightWins by remember { mutableIntStateOf(0) }
  var scoredTerminalState by remember { mutableStateOf<CheckersGameState?>(null) }

  val isBotTurn = mode == BoardGameMode.VS_BOT && !gameState.isGameOver && gameState.turn != humanSide

  fun startNewGame(
    nextMode: BoardGameMode = mode,
    nextDifficulty: BoardGameDifficulty = difficulty,
    nextHumanSide: CheckersSide = humanSide,
  ) {
    mode = nextMode
    difficulty = nextDifficulty
    humanSide = nextHumanSide
    boardFlipped = nextMode == BoardGameMode.VS_BOT && nextHumanSide == CheckersSide.LIGHT
    stateStack = listOf(CheckersEngine.initialState())
    selectedSquare = null
    isBotThinking = false
    scoredTerminalState = null
  }

  // Keep locked multi-jump piece auto-selected for the human player
  LaunchedEffect(gameState.lockedJumpSquare, isBotTurn) {
    if (!isBotTurn && gameState.lockedJumpSquare != null) {
      selectedSquare = gameState.lockedJumpSquare
    }
  }

  // Record score once per finished game
  LaunchedEffect(gameState) {
    if (gameState.isGameOver && scoredTerminalState !== gameState) {
      scoredTerminalState = gameState
      when (gameState.winner) {
        CheckersSide.DARK -> darkWins++
        CheckersSide.LIGHT -> lightWins++
        null -> draws++
      }
    }
  }

  // Offline Bot turn (including step-by-step multi-jump chains)
  LaunchedEffect(gameState, mode, difficulty, humanSide) {
    if (mode == BoardGameMode.VS_BOT && !gameState.isGameOver && gameState.turn != humanSide) {
      isBotThinking = true
      delay(if (gameState.lockedJumpSquare != null) 280 else 240)
      val botMove = withContext(Dispatchers.Default) {
        CheckersEngine.chooseBotMove(gameState, difficulty)
      }
      isBotThinking = false
      if (botMove != null) {
        val next = CheckersEngine.applyMove(gameState, botMove)
        stateStack = stateStack + next
        selectedSquare = null
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      }
    } else {
      isBotThinking = false
    }
  }

  val allLegalMoves = remember(gameState) { CheckersEngine.legalMoves(gameState) }
  val mandatoryJumpActive = remember(allLegalMoves) { allLegalMoves.any { it.isJump } }
  val mandatoryJumpSources = remember(allLegalMoves, mandatoryJumpActive) {
    if (mandatoryJumpActive) allLegalMoves.map { it.from }.toSet() else emptySet()
  }

  val effectiveSelected = gameState.lockedJumpSquare ?: selectedSquare
  val legalMovesForSelected = remember(allLegalMoves, effectiveSelected) {
    val sq = effectiveSelected ?: return@remember emptyList()
    allLegalMoves.filter { it.from == sq }
  }
  val targetSquaresForSelected = remember(legalMovesForSelected) {
    legalMovesForSelected.map { it.to }.toSet()
  }

  val canUndo = !isBotThinking && stateStack.size >= 2

  fun performUndo() {
    if (!canUndo) return
    if (mode == BoardGameMode.VS_BOT) {
      // Pop back to the most recent state where it was the human's turn
      var targetIdx = stateStack.lastIndex - 1
      while (targetIdx > 0 && stateStack[targetIdx].turn != humanSide) {
        targetIdx--
      }
      stateStack = stateStack.take(targetIdx + 1)
    } else {
      stateStack = stateStack.dropLast(1)
    }
    selectedSquare = stateStack.last().lockedJumpSquare
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  val subtext = remember(gameState, mode, difficulty, isBotThinking, mandatoryJumpActive) {
    when {
      isBotThinking -> "Bot is thinking…"
      gameState.status == CheckersStatus.WON ->
        "${gameState.winner?.displayName ?: ""} wins!"
      gameState.status == CheckersStatus.DRAW -> "Draw • 40-move rule"
      gameState.lockedJumpSquare != null ->
        "${gameState.turn.displayName} • Continue jump chain!"
      mandatoryJumpActive ->
        "${gameState.turn.displayName} to move • Jump required"
      mode == BoardGameMode.VS_BOT ->
        "${gameState.turn.displayName} to move • vs Bot (${difficulty.label})"
      else -> "${gameState.turn.displayName} to move • 2 Players"
    }
  }

  val topSide = if (boardFlipped) CheckersSide.DARK else CheckersSide.LIGHT
  val bottomSide = topSide.opposite

  Column(
    modifier = modifier
      .fillMaxSize()
      .testTag("checkers_screen"),
  ) {
    ToolboxTopBar(
      title = Tool.CHECKERS.title,
      subtext = subtext,
      icon = Tool.CHECKERS.icon,
      subtextColor = if (mandatoryJumpActive && !isBotTurn && !gameState.isGameOver) {
        MaterialTheme.colorScheme.primary
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant
      },
      actions = {
        IconButton(
          onClick = { performUndo() },
          enabled = canUndo,
          modifier = Modifier
            .size(36.dp)
            .testTag("checkers_undo_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Undo,
            contentDescription = "Undo move",
            tint = if (canUndo) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            },
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = {
            boardFlipped = !boardFlipped
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          },
          modifier = Modifier
            .size(36.dp)
            .testTag("checkers_flip_button"),
        ) {
          Icon(
            imageVector = Icons.Default.SwapVert,
            contentDescription = "Flip board",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = {
            startNewGame()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          },
          modifier = Modifier
            .size(36.dp)
            .testTag("checkers_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "New game",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    ToolboxPillNavigationBar {
      ToolboxPillNavigationItem(
        selected = mode == BoardGameMode.VS_BOT,
        onClick = {
          if (mode != BoardGameMode.VS_BOT) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewGame(nextMode = BoardGameMode.VS_BOT)
          }
        },
        label = BoardGameMode.VS_BOT.label,
        leadingIcon = Icons.Default.SmartToy,
        modifier = Modifier.testTag("checkers_mode_bot"),
      )
      ToolboxPillNavigationItem(
        selected = mode == BoardGameMode.TWO_PLAYER,
        onClick = {
          if (mode != BoardGameMode.TWO_PLAYER) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewGame(nextMode = BoardGameMode.TWO_PLAYER)
          }
        },
        label = BoardGameMode.TWO_PLAYER.label,
        leadingIcon = Icons.Default.Groups,
        modifier = Modifier.testTag("checkers_mode_two_player"),
      )
      if (mode == BoardGameMode.VS_BOT) {
        BoardGameDifficulty.entries.forEach { level ->
          ToolboxPillNavigationItem(
            selected = difficulty == level,
            onClick = {
              if (difficulty != level) {
                difficulty = level
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              }
            },
            label = level.label,
            modifier = Modifier.testTag("checkers_difficulty_${level.name}"),
          )
        }
        ToolboxPillNavigationItem(
          selected = humanSide == CheckersSide.LIGHT,
          onClick = {
            val nextSide = humanSide.opposite
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewGame(nextHumanSide = nextSide)
          },
          label = if (humanSide == CheckersSide.DARK) "Side: Dark" else "Side: Light",
          modifier = Modifier.testTag("checkers_side_toggle"),
        )
      }
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      GameScoreboardRow(
        leftLabel = if (mode == BoardGameMode.VS_BOT && humanSide == CheckersSide.DARK) "Dark (You)"
        else if (mode == BoardGameMode.VS_BOT) "Dark (Bot)" else "Dark",
        leftScore = darkWins,
        leftActive = !gameState.isGameOver && gameState.turn == CheckersSide.DARK,
        leftAccent = MaterialTheme.colorScheme.primary,
        centerLabel = "Draws",
        centerScore = draws,
        rightLabel = if (mode == BoardGameMode.VS_BOT && humanSide == CheckersSide.LIGHT) "Light (You)"
        else if (mode == BoardGameMode.VS_BOT) "Light (Bot)" else "Light",
        rightScore = lightWins,
        rightActive = !gameState.isGameOver && gameState.turn == CheckersSide.LIGHT,
        rightAccent = MaterialTheme.colorScheme.tertiary,
      )

      CheckersSideStatusStrip(
        side = topSide,
        pieceCount = if (topSide == CheckersSide.DARK) gameState.darkCount else gameState.lightCount,
        kingCount = if (topSide == CheckersSide.DARK) gameState.darkKings else gameState.lightKings,
        isActiveTurn = !gameState.isGameOver && gameState.turn == topSide,
        isThinking = isBotThinking && gameState.turn == topSide,
      )

      CheckersBoardView(
        state = gameState,
        flipped = boardFlipped,
        selectedSquare = effectiveSelected,
        legalTargets = targetSquaresForSelected,
        mandatoryJumpSources = if (isBotTurn) emptySet() else mandatoryJumpSources,
        enabled = !gameState.isGameOver && !isBotTurn,
        onSquareTap = { tapped ->
          if (gameState.isGameOver || isBotTurn) return@CheckersBoardView
          val move = legalMovesForSelected.firstOrNull { it.to == tapped }
          if (move != null) {
            val next = CheckersEngine.applyMove(gameState, move)
            stateStack = stateStack + next
            selectedSquare = next.lockedJumpSquare
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return@CheckersBoardView
          }

          // If locked into a multi-jump chain, keep that piece selected
          if (gameState.lockedJumpSquare != null) return@CheckersBoardView

          val piece = gameState.pieceAt(tapped)
          if (piece != null && piece.side == gameState.turn) {
            val canSelect = !mandatoryJumpActive || tapped in mandatoryJumpSources
            if (canSelect) {
              selectedSquare = if (selectedSquare == tapped) null else tapped
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
          } else {
            selectedSquare = null
          }
        },
      )

      CheckersSideStatusStrip(
        side = bottomSide,
        pieceCount = if (bottomSide == CheckersSide.DARK) gameState.darkCount else gameState.lightCount,
        kingCount = if (bottomSide == CheckersSide.DARK) gameState.darkKings else gameState.lightKings,
        isActiveTurn = !gameState.isGameOver && gameState.turn == bottomSide,
        isThinking = isBotThinking && gameState.turn == bottomSide,
      )

      AnimatedVisibility(
        visible = gameState.isGameOver,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        val headline = when (gameState.status) {
          CheckersStatus.WON -> "${gameState.winner?.displayName ?: "Player"} wins!"
          CheckersStatus.DRAW -> "Game drawn (40-move rule)"
          CheckersStatus.PLAYING -> ""
        }
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = headline,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = {
                startNewGame()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              },
              shape = CircleShape,
            ) {
              Text("Play Again")
            }
          }
        }
      }

      // Rules hint footer card
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = when {
              gameState.lockedJumpSquare != null -> "Multi-jump active — keep jumping with the highlighted piece"
              mandatoryJumpActive && !isBotTurn -> "Mandatory capture — jump with a ringed piece"
              else -> "Standard 8×8 American Checkers • Mandatory jumps"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}

@Composable
private fun CheckersSideStatusStrip(
  side: CheckersSide,
  pieceCount: Int,
  kingCount: Int,
  isActiveTurn: Boolean,
  isThinking: Boolean,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CheckersDiscGlyph(
        piece = CheckersPiece(side = side, isKing = false),
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = if (isThinking) "${side.displayName} • Thinking…" else side.displayName,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (isActiveTurn) FontWeight.Bold else FontWeight.Medium,
        color = if (isActiveTurn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
      ) {
        val kingSuffix = if (kingCount > 0) " • $kingCount ${if (kingCount == 1) "king" else "kings"}" else ""
        Text(
          text = "$pieceCount ${if (pieceCount == 1) "piece" else "pieces"}$kingSuffix",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
private fun CheckersBoardView(
  state: CheckersGameState,
  flipped: Boolean,
  selectedSquare: CheckersSquare?,
  legalTargets: Set<CheckersSquare>,
  mandatoryJumpSources: Set<CheckersSquare>,
  enabled: Boolean,
  onSquareTap: (CheckersSquare) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isDarkTheme = colorScheme.background.luminance() < 0.5f

  val lightSquareColor = if (isDarkTheme) {
    lerp(colorScheme.surfaceContainerHigh, colorScheme.surfaceVariant, 0.35f)
  } else {
    colorScheme.surfaceContainerLowest
  }
  val darkSquareColor = if (isDarkTheme) {
    lerp(colorScheme.surfaceContainerLowest, colorScheme.primaryContainer, 0.32f)
  } else {
    lerp(colorScheme.surfaceVariant, colorScheme.primaryContainer, 0.42f)
  }
  val selectedOverlay = colorScheme.primary.copy(alpha = 0.38f)
  val lastMoveOverlay = colorScheme.tertiary.copy(alpha = 0.28f)
  val hintDotColor = colorScheme.primary.copy(alpha = 0.78f)
  val jumpRingColor = colorScheme.tertiary

  Card(
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(1f)
      .testTag("checkers_board"),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      for (visualRow in 0..7) {
        Row(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        ) {
          for (visualCol in 0..7) {
            val boardRow = if (flipped) 7 - visualRow else visualRow
            val boardCol = if (flipped) 7 - visualCol else visualCol
            val square = CheckersSquare(boardRow, boardCol)
            val isPlayable = square.isPlayable()
            val piece = state.pieceAt(square)
            val isSelected = selectedSquare == square
            val isLastMove = state.lastMove?.from == square || state.lastMove?.to == square
            val isLegalTarget = square in legalTargets
            val isJumpSource = square in mandatoryJumpSources

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .background(if (isPlayable) darkSquareColor else lightSquareColor)
                .then(
                  when {
                    isSelected -> Modifier.background(selectedOverlay)
                    isLastMove -> Modifier.background(lastMoveOverlay)
                    else -> Modifier
                  },
                )
                .clickable(enabled = enabled && isPlayable) { onSquareTap(square) }
                .testTag("checkers_sq_${boardRow}_$boardCol"),
              contentAlignment = Alignment.Center,
            ) {
              if (piece != null) {
                CheckersDiscGlyph(
                  piece = piece,
                  showMandatoryRing = isJumpSource && !isSelected,
                  mandatoryRingColor = jumpRingColor,
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                )
              }

              if (isLegalTarget) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawCircle(
                    color = hintDotColor,
                    radius = size.minDimension * 0.20f,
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
internal fun CheckersDiscGlyph(
  piece: CheckersPiece,
  showMandatoryRing: Boolean = false,
  mandatoryRingColor: Color = MaterialTheme.colorScheme.tertiary,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isDarkTheme = colorScheme.background.luminance() < 0.5f

  val discFill = if (piece.side == CheckersSide.DARK) {
    if (isDarkTheme) colorScheme.primaryContainer else colorScheme.primary
  } else {
    if (isDarkTheme) colorScheme.onSurface else colorScheme.surface
  }
  val discRim = if (piece.side == CheckersSide.DARK) {
    if (isDarkTheme) colorScheme.primary else colorScheme.onPrimary.copy(alpha = 0.72f)
  } else {
    if (isDarkTheme) colorScheme.surfaceContainerLowest else colorScheme.onSurface.copy(alpha = 0.72f)
  }
  val crownColor = if (piece.side == CheckersSide.DARK) {
    if (isDarkTheme) colorScheme.onPrimaryContainer else colorScheme.onPrimary
  } else {
    if (isDarkTheme) colorScheme.surfaceContainerLowest else colorScheme.onSurface
  }

  Canvas(modifier = modifier) {
    val radius = size.minDimension * 0.44f
    val center = Offset(size.width / 2f, size.height / 2f)
    val rimWidth = (size.minDimension * 0.06f).coerceAtLeast(1.2f)

    if (showMandatoryRing) {
      drawCircle(
        color = mandatoryRingColor,
        radius = size.minDimension * 0.49f,
        center = center,
        style = Stroke(width = rimWidth * 1.15f),
      )
    }

    // Outer disc fill & rim
    drawCircle(color = discFill, radius = radius, center = center)
    drawCircle(color = discRim, radius = radius, center = center, style = Stroke(width = rimWidth))

    // Concentric ridged groove ring
    drawCircle(
      color = discRim.copy(alpha = 0.55f),
      radius = radius * 0.70f,
      center = center,
      style = Stroke(width = rimWidth * 0.8f),
    )

    // Crown emblem for Kings
    if (piece.isKing) {
      val cw = radius * 0.92f
      val ch = radius * 0.64f
      val left = center.x - cw / 2f
      val right = center.x + cw / 2f
      val bottom = center.y + ch * 0.45f
      val top = center.y - ch * 0.55f
      val midY = center.y + ch * 0.05f

      val crownPath = Path().apply {
        moveTo(left + cw * 0.10f, bottom)
        lineTo(left, top + ch * 0.18f)
        lineTo(center.x - cw * 0.20f, midY)
        lineTo(center.x, top)
        lineTo(center.x + cw * 0.20f, midY)
        lineTo(right, top + ch * 0.18f)
        lineTo(right - cw * 0.10f, bottom)
        close()
      }
      drawPath(crownPath, color = crownColor, style = Fill)
      drawPath(
        crownPath,
        color = crownColor,
        style = Stroke(width = rimWidth * 0.45f, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }
  }
}
