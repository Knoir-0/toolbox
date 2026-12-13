package dev.knoir.toolbox.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.TextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun TicTacToeScreen(
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current

  var mode by remember { mutableStateOf(BoardGameMode.VS_BOT) }
  var difficulty by remember { mutableStateOf(BoardGameDifficulty.HARD) }
  var variant by remember { mutableStateOf(TicTacToeVariant.CLASSIC) }
  var humanMark by remember { mutableStateOf(TicTacToeMark.X) }

  var stateStack by remember { mutableStateOf(listOf(TicTacToeEngine.initialState(variant))) }
  val gameState = stateStack.last()

  var isBotThinking by remember { mutableStateOf(false) }

  var xWins by remember { mutableIntStateOf(0) }
  var draws by remember { mutableIntStateOf(0) }
  var oWins by remember { mutableIntStateOf(0) }
  var scoredTerminalState by remember { mutableStateOf<TicTacToeGameState?>(null) }

  val isBotTurn = mode == BoardGameMode.VS_BOT && !gameState.isGameOver && gameState.turn != humanMark

  fun startNewRound(
    nextMode: BoardGameMode = mode,
    nextDifficulty: BoardGameDifficulty = difficulty,
    nextVariant: TicTacToeVariant = variant,
    nextHumanMark: TicTacToeMark = humanMark,
  ) {
    mode = nextMode
    difficulty = nextDifficulty
    variant = nextVariant
    humanMark = nextHumanMark
    stateStack = listOf(TicTacToeEngine.initialState(variant = nextVariant, startingMark = TicTacToeMark.X))
    isBotThinking = false
    scoredTerminalState = null
  }

  // Record score once per finished round
  LaunchedEffect(gameState) {
    if (gameState.isGameOver && scoredTerminalState !== gameState) {
      scoredTerminalState = gameState
      when (gameState.winner) {
        TicTacToeMark.X -> xWins++
        TicTacToeMark.O -> oWins++
        null -> draws++
      }
    }
  }

  // Trigger offline AI bot move
  LaunchedEffect(gameState, mode, difficulty, humanMark) {
    if (mode == BoardGameMode.VS_BOT && !gameState.isGameOver && gameState.turn != humanMark) {
      isBotThinking = true
      delay(220)
      val botMove = withContext(Dispatchers.Default) {
        TicTacToeEngine.chooseBotMove(gameState, difficulty)
      }
      isBotThinking = false
      if (botMove != null) {
        val next = TicTacToeEngine.applyMove(gameState, botMove)
        stateStack = stateStack + next
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      }
    } else {
      isBotThinking = false
    }
  }

  val canUndo = !isBotThinking && (
    if (mode == BoardGameMode.VS_BOT) {
      stateStack.size >= 3 || (stateStack.size >= 2 && gameState.turn != humanMark)
    } else {
      stateStack.size >= 2
    }
  )

  fun performUndo() {
    if (!canUndo) return
    val stepsBack = if (mode == BoardGameMode.VS_BOT && gameState.turn == humanMark && stateStack.size >= 3) {
      2
    } else {
      1
    }
    stateStack = stateStack.dropLast(stepsBack)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  val subtext = remember(gameState, mode, difficulty, variant, isBotThinking) {
    when {
      isBotThinking -> "Bot is thinking…"
      gameState.status == TicTacToeStatus.WON -> "${gameState.winner?.symbol ?: ""} wins!"
      gameState.status == TicTacToeStatus.DRAW -> "Draw • Board full"
      mode == BoardGameMode.VS_BOT ->
        "${gameState.turn.symbol}'s turn • ${variant.label} • vs Bot (${difficulty.label})"
      else -> "${gameState.turn.symbol}'s turn • ${variant.label} • 2 Players"
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .testTag("tic_tac_toe_screen"),
  ) {
    ToolboxTopBar(
      title = Tool.TIC_TAC_TOE.title,
      subtext = subtext,
      icon = Tool.TIC_TAC_TOE.icon,
      actions = {
        IconButton(
          onClick = { performUndo() },
          enabled = canUndo,
          modifier = Modifier
            .size(36.dp)
            .testTag("ttt_undo_button"),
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
            startNewRound()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          },
          modifier = Modifier
            .size(36.dp)
            .testTag("ttt_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "New round",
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
            startNewRound(nextMode = BoardGameMode.VS_BOT)
          }
        },
        label = BoardGameMode.VS_BOT.label,
        leadingIcon = Icons.Default.SmartToy,
        modifier = Modifier.testTag("ttt_mode_bot"),
      )
      ToolboxPillNavigationItem(
        selected = mode == BoardGameMode.TWO_PLAYER,
        onClick = {
          if (mode != BoardGameMode.TWO_PLAYER) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewRound(nextMode = BoardGameMode.TWO_PLAYER)
          }
        },
        label = BoardGameMode.TWO_PLAYER.label,
        leadingIcon = Icons.Default.Groups,
        modifier = Modifier.testTag("ttt_mode_two_player"),
      )
      ToolboxPillNavigationItem(
        selected = variant == TicTacToeVariant.CLASSIC,
        onClick = {
          if (variant != TicTacToeVariant.CLASSIC) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewRound(nextVariant = TicTacToeVariant.CLASSIC)
          }
        },
        label = TicTacToeVariant.CLASSIC.label,
        leadingIcon = Icons.Default.Grid3x3,
        modifier = Modifier.testTag("ttt_variant_classic"),
      )
      ToolboxPillNavigationItem(
        selected = variant == TicTacToeVariant.INFINITY,
        onClick = {
          if (variant != TicTacToeVariant.INFINITY) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewRound(nextVariant = TicTacToeVariant.INFINITY)
          }
        },
        label = TicTacToeVariant.INFINITY.label,
        leadingIcon = Icons.Default.AllInclusive,
        modifier = Modifier.testTag("ttt_variant_infinity"),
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
            modifier = Modifier.testTag("ttt_difficulty_${level.name}"),
          )
        }
        ToolboxPillNavigationItem(
          selected = humanMark == TicTacToeMark.O,
          onClick = {
            val nextMark = humanMark.opposite
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewRound(nextHumanMark = nextMark)
          },
          label = "Play as ${humanMark.symbol}",
          modifier = Modifier.testTag("ttt_side_toggle"),
        )
      }
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      GameScoreboardRow(
        leftLabel = if (mode == BoardGameMode.VS_BOT && humanMark == TicTacToeMark.X) "X (You)"
        else if (mode == BoardGameMode.VS_BOT) "X (Bot)" else "Player X",
        leftScore = xWins,
        leftActive = !gameState.isGameOver && gameState.turn == TicTacToeMark.X,
        leftAccent = MaterialTheme.colorScheme.primary,
        centerLabel = "Draws",
        centerScore = draws,
        rightLabel = if (mode == BoardGameMode.VS_BOT && humanMark == TicTacToeMark.O) "O (You)"
        else if (mode == BoardGameMode.VS_BOT) "O (Bot)" else "Player O",
        rightScore = oWins,
        rightActive = !gameState.isGameOver && gameState.turn == TicTacToeMark.O,
        rightAccent = MaterialTheme.colorScheme.tertiary,
      )

      // 3x3 Board
      TicTacToeBoardView(
        state = gameState,
        enabled = !gameState.isGameOver && !isBotTurn,
        onCellTap = { index ->
          if (gameState.isGameOver || isBotTurn) return@TicTacToeBoardView
          if (gameState.board[index] != null) return@TicTacToeBoardView
          val next = TicTacToeEngine.applyMove(gameState, index)
          stateStack = stateStack + next
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 380.dp),
      )

      // Game-over banner card
      AnimatedVisibility(
        visible = gameState.isGameOver,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        val headline = when (gameState.status) {
          TicTacToeStatus.WON -> "${gameState.winner?.symbol ?: ""} wins the round!"
          TicTacToeStatus.DRAW -> "It's a Draw!"
          TicTacToeStatus.PLAYING -> ""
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
                startNewRound()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              },
              shape = CircleShape,
            ) {
              Text("Play Again")
            }
          }
        }
      }

      // Mode tip & score reset footer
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
            text = if (variant == TicTacToeVariant.INFINITY) {
              "Infinity mode: max 3 marks each — dimmed mark vanishes next"
            } else {
              "Classic 3×3 • Hard bot plays optimal unbeatable strategy"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          if (xWins > 0 || draws > 0 || oWins > 0) {
            TextButton(
              onClick = {
                xWins = 0
                draws = 0
                oWins = 0
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              },
              shape = CircleShape,
            ) {
              Text("Clear Scores")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}

@Composable
private fun TicTacToeBoardView(
  state: TicTacToeGameState,
  enabled: Boolean,
  onCellTap: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val xColor = colorScheme.primary
  val oColor = colorScheme.tertiary
  val gridLineColor = colorScheme.outlineVariant.copy(alpha = 0.7f)
  val winningLineColor = when (state.winner) {
    TicTacToeMark.X -> xColor
    TicTacToeMark.O -> oColor
    null -> colorScheme.primary
  }
  val vanishingIdx = state.nextToVanishIndex

  val winLineProgress by animateFloatAsState(
    targetValue = if (state.winningLine != null) 1f else 0f,
    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
    label = "win_line_progress",
  )

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = colorScheme.surfaceVariant.copy(alpha = 0.42f),
    ),
    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
    modifier = modifier
      .aspectRatio(1f)
      .testTag("ttt_board"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
    ) {
      // Grid lines
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeW = 3.dp.toPx()
        val thirdW = size.width / 3f
        val thirdH = size.height / 3f
        val pad = 6.dp.toPx()

        for (i in 1..2) {
          drawLine(
            color = gridLineColor,
            start = Offset(thirdW * i, pad),
            end = Offset(thirdW * i, size.height - pad),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = gridLineColor,
            start = Offset(pad, thirdH * i),
            end = Offset(size.width - pad, thirdH * i),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
          )
        }
      }

      // 3x3 interactive cells
      Column(modifier = Modifier.fillMaxSize()) {
        for (row in 0..2) {
          Row(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) {
            for (col in 0..2) {
              val index = row * 3 + col
              val mark = state.board[index]
              val isWinningCell = state.winningLine?.contains(index) == true
              val isVanishingNext = vanishingIdx == index

              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxSize()
                  .padding(6.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(
                    when {
                      isWinningCell -> winningLineColor.copy(alpha = 0.14f)
                      state.lastMoveIndex == index -> colorScheme.primaryContainer.copy(alpha = 0.25f)
                      else -> Color.Transparent
                    },
                  )
                  .clickable(enabled = enabled && mark == null) { onCellTap(index) }
                  .testTag("ttt_cell_$index"),
                contentAlignment = Alignment.Center,
              ) {
                if (mark != null) {
                  TicTacToeMarkCanvas(
                    mark = mark,
                    color = if (mark == TicTacToeMark.X) xColor else oColor,
                    isDimmedForVanish = isVanishingNext,
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(14.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Animated winning strike-through line
      val winLine = state.winningLine
      if (winLine != null && winLine.size == 3 && winLineProgress > 0f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val startIdx = winLine.first()
          val endIdx = winLine.last()
          val cellW = size.width / 3f
          val cellH = size.height / 3f

          val startCenter = Offset(
            x = (startIdx % 3 + 0.5f) * cellW,
            y = (startIdx / 3 + 0.5f) * cellH,
          )
          val endCenter = Offset(
            x = (endIdx % 3 + 0.5f) * cellW,
            y = (endIdx / 3 + 0.5f) * cellH,
          )
          val currentEnd = Offset(
            x = startCenter.x + (endCenter.x - startCenter.x) * winLineProgress,
            y = startCenter.y + (endCenter.y - startCenter.y) * winLineProgress,
          )
          drawLine(
            color = winningLineColor,
            start = startCenter,
            end = currentEnd,
            strokeWidth = 8.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
    }
  }
}

@Composable
private fun TicTacToeMarkCanvas(
  mark: TicTacToeMark,
  color: Color,
  isDimmedForVanish: Boolean,
  modifier: Modifier = Modifier,
) {
  var revealed by remember(mark) { mutableStateOf(false) }
  LaunchedEffect(mark) { revealed = true }

  val progress by animateFloatAsState(
    targetValue = if (revealed) 1f else 0f,
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
    label = "ttt_mark_anim",
  )

  val drawColor = if (isDimmedForVanish) color.copy(alpha = 0.36f) else color
  val dashEffect = if (isDimmedForVanish) {
    PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
  } else {
    null
  }

  Canvas(modifier = modifier) {
    val strokeW = (size.minDimension * 0.14f).coerceIn(6f, 22f)
    val pad = strokeW * 0.5f
    val left = pad
    val top = pad
    val right = size.width - pad
    val bottom = size.height - pad

    if (mark == TicTacToeMark.X) {
      val p1 = (progress * 2f).coerceIn(0f, 1f)
      val p2 = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
      if (p1 > 0f) {
        drawLine(
          color = drawColor,
          start = Offset(left, top),
          end = Offset(left + (right - left) * p1, top + (bottom - top) * p1),
          strokeWidth = strokeW,
          cap = StrokeCap.Round,
          pathEffect = dashEffect,
        )
      }
      if (p2 > 0f) {
        drawLine(
          color = drawColor,
          start = Offset(right, top),
          end = Offset(right - (right - left) * p2, top + (bottom - top) * p2),
          strokeWidth = strokeW,
          cap = StrokeCap.Round,
          pathEffect = dashEffect,
        )
      }
    } else {
      val diameter = (size.minDimension - strokeW).coerceAtLeast(1f)
      val topLeft = Offset(
        x = (size.width - diameter) / 2f,
        y = (size.height - diameter) / 2f,
      )
      drawArc(
        color = drawColor,
        startAngle = -90f,
        sweepAngle = 360f * progress,
        useCenter = false,
        topLeft = topLeft,
        size = Size(diameter, diameter),
        style = Stroke(width = strokeW, cap = StrokeCap.Round, pathEffect = dashEffect),
      )
    }
  }
}
