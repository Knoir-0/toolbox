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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.TextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun ChessScreen(
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current

  var mode by remember { mutableStateOf(BoardGameMode.VS_BOT) }
  var difficulty by remember { mutableStateOf(BoardGameDifficulty.MEDIUM) }
  var humanColor by remember { mutableStateOf(ChessColor.WHITE) }
  var boardFlipped by remember { mutableStateOf(false) }

  var stateStack by remember { mutableStateOf(listOf(ChessEngine.initialState())) }
  val gameState = stateStack.last()

  var selectedSquare by remember { mutableStateOf<ChessSquare?>(null) }
  var pendingPromotionMoves by remember { mutableStateOf<List<ChessMove>>(emptyList()) }
  var isBotThinking by remember { mutableStateOf(false) }

  var whiteWins by remember { mutableIntStateOf(0) }
  var draws by remember { mutableIntStateOf(0) }
  var blackWins by remember { mutableIntStateOf(0) }
  var scoredTerminalState by remember { mutableStateOf<ChessGameState?>(null) }

  val isBotTurn = mode == BoardGameMode.VS_BOT && !gameState.isGameOver && gameState.turn != humanColor

  fun startNewGame(
    nextMode: BoardGameMode = mode,
    nextDifficulty: BoardGameDifficulty = difficulty,
    nextHumanColor: ChessColor = humanColor,
  ) {
    mode = nextMode
    difficulty = nextDifficulty
    humanColor = nextHumanColor
    boardFlipped = nextMode == BoardGameMode.VS_BOT && nextHumanColor == ChessColor.BLACK
    stateStack = listOf(ChessEngine.initialState())
    selectedSquare = null
    pendingPromotionMoves = emptyList()
    isBotThinking = false
    scoredTerminalState = null
  }

  fun commitMove(move: ChessMove) {
    val next = ChessEngine.applyMove(gameState, move)
    stateStack = stateStack + next
    selectedSquare = null
    pendingPromotionMoves = emptyList()
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  // Record score once per finished game
  LaunchedEffect(gameState) {
    if (gameState.isGameOver && scoredTerminalState !== gameState) {
      scoredTerminalState = gameState
      when (gameState.winner) {
        ChessColor.WHITE -> whiteWins++
        ChessColor.BLACK -> blackWins++
        null -> draws++
      }
    }
  }

  // Trigger offline AI bot move on background dispatcher
  LaunchedEffect(gameState, mode, difficulty, humanColor) {
    if (mode == BoardGameMode.VS_BOT && !gameState.isGameOver && gameState.turn != humanColor) {
      isBotThinking = true
      delay(220)
      val botMove = withContext(Dispatchers.Default) {
        ChessEngine.chooseBotMove(gameState, difficulty)
      }
      isBotThinking = false
      if (botMove != null) {
        val next = ChessEngine.applyMove(gameState, botMove)
        stateStack = stateStack + next
        selectedSquare = null
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      }
    } else {
      isBotThinking = false
    }
  }

  val legalMovesForSelected = remember(gameState, selectedSquare) {
    val sq = selectedSquare ?: return@remember emptyList()
    ChessEngine.legalMovesFrom(gameState, sq)
  }
  val targetSquaresForSelected = remember(legalMovesForSelected) {
    legalMovesForSelected.map { it.to }.toSet()
  }
  val kingInCheckSquare = remember(gameState) {
    if (gameState.status == ChessStatus.CHECK || gameState.status == ChessStatus.CHECKMATE) {
      ChessEngine.findKing(gameState.board, gameState.turn)
    } else {
      null
    }
  }

  val canUndo = !isBotThinking && (
    if (mode == BoardGameMode.VS_BOT) {
      stateStack.size >= 3 || (stateStack.size >= 2 && gameState.turn != humanColor)
    } else {
      stateStack.size >= 2
    }
  )

  fun performUndo() {
    if (!canUndo) return
    val stepsBack = if (mode == BoardGameMode.VS_BOT && gameState.turn == humanColor && stateStack.size >= 3) {
      2
    } else {
      1
    }
    stateStack = stateStack.dropLast(stepsBack)
    selectedSquare = null
    pendingPromotionMoves = emptyList()
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  val subtext = remember(gameState, mode, difficulty, isBotThinking) {
    when {
      isBotThinking -> "Bot is thinking…"
      gameState.status == ChessStatus.CHECKMATE ->
        "Checkmate • ${gameState.winner?.displayName ?: ""} wins"
      gameState.status == ChessStatus.STALEMATE -> "Draw • Stalemate"
      gameState.status == ChessStatus.DRAW_INSUFFICIENT_MATERIAL -> "Draw • Insufficient material"
      gameState.status == ChessStatus.DRAW_FIFTY_MOVE -> "Draw • 50-move rule"
      gameState.status == ChessStatus.DRAW_REPETITION -> "Draw • Threefold repetition"
      gameState.status == ChessStatus.CHECK -> "Check! • ${gameState.turn.displayName} to move"
      mode == BoardGameMode.VS_BOT -> "${gameState.turn.displayName} to move • vs Bot (${difficulty.label})"
      else -> "${gameState.turn.displayName} to move • 2 Players"
    }
  }

  val moveHistoryScroll = rememberScrollState()
  LaunchedEffect(gameState.moveHistory.size) {
    moveHistoryScroll.animateScrollTo(moveHistoryScroll.maxValue)
  }

  val topColor = if (boardFlipped) ChessColor.WHITE else ChessColor.BLACK
  val bottomColor = topColor.opposite

  Column(
    modifier = modifier
      .fillMaxSize()
      .testTag("chess_screen"),
  ) {
    ToolboxTopBar(
      title = Tool.CHESS.title,
      subtext = subtext,
      icon = Tool.CHESS.icon,
      subtextColor = if (gameState.status == ChessStatus.CHECK || gameState.status == ChessStatus.CHECKMATE) {
        MaterialTheme.colorScheme.error
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant
      },
      actions = {
        IconButton(
          onClick = { performUndo() },
          enabled = canUndo,
          modifier = Modifier
            .size(36.dp)
            .testTag("chess_undo_button"),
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
            .testTag("chess_flip_button"),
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
            .testTag("chess_reset_button"),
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

    // Mode, difficulty, and side selector pills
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
        modifier = Modifier.testTag("chess_mode_bot"),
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
        modifier = Modifier.testTag("chess_mode_two_player"),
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
            modifier = Modifier.testTag("chess_difficulty_${level.name}"),
          )
        }
        ToolboxPillNavigationItem(
          selected = humanColor == ChessColor.BLACK,
          onClick = {
            val nextSide = humanColor.opposite
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            startNewGame(nextHumanColor = nextSide)
          },
          label = if (humanColor == ChessColor.WHITE) "Side: White" else "Side: Black",
          modifier = Modifier.testTag("chess_side_toggle"),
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
      // Scoreboard
      GameScoreboardRow(
        leftLabel = if (mode == BoardGameMode.VS_BOT && humanColor == ChessColor.WHITE) "White (You)"
        else if (mode == BoardGameMode.VS_BOT) "White (Bot)" else "White",
        leftScore = whiteWins,
        leftActive = !gameState.isGameOver && gameState.turn == ChessColor.WHITE,
        leftAccent = MaterialTheme.colorScheme.primary,
        centerLabel = "Draws",
        centerScore = draws,
        rightLabel = if (mode == BoardGameMode.VS_BOT && humanColor == ChessColor.BLACK) "Black (You)"
        else if (mode == BoardGameMode.VS_BOT) "Black (Bot)" else "Black",
        rightScore = blackWins,
        rightActive = !gameState.isGameOver && gameState.turn == ChessColor.BLACK,
        rightAccent = MaterialTheme.colorScheme.tertiary,
      )

      // Top player captured pieces strip
      ChessCapturedStrip(
        color = topColor,
        capturedPieces = if (topColor == ChessColor.WHITE) gameState.capturedByWhite else gameState.capturedByBlack,
        materialAdvantage = if (topColor == ChessColor.WHITE) gameState.materialBalance else -gameState.materialBalance,
        isActiveTurn = !gameState.isGameOver && gameState.turn == topColor,
        isThinking = isBotThinking && gameState.turn == topColor,
      )

      // 8x8 Chessboard
      ChessBoardView(
        state = gameState,
        flipped = boardFlipped,
        selectedSquare = selectedSquare,
        legalTargets = targetSquaresForSelected,
        kingInCheckSquare = kingInCheckSquare,
        enabled = !gameState.isGameOver && !isBotTurn,
        onSquareTap = { tapped ->
          if (gameState.isGameOver || isBotTurn) return@ChessBoardView
          val matchingMoves = legalMovesForSelected.filter { it.to == tapped }
          if (matchingMoves.isNotEmpty()) {
            if (matchingMoves.size > 1 && matchingMoves.any { it.promotion != null }) {
              pendingPromotionMoves = matchingMoves
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
              commitMove(matchingMoves.first())
            }
            return@ChessBoardView
          }

          val piece = gameState.pieceAt(tapped)
          if (piece != null && piece.color == gameState.turn) {
            selectedSquare = if (selectedSquare == tapped) null else tapped
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else {
            selectedSquare = null
          }
        },
      )

      // Bottom player captured pieces strip
      ChessCapturedStrip(
        color = bottomColor,
        capturedPieces = if (bottomColor == ChessColor.WHITE) gameState.capturedByWhite else gameState.capturedByBlack,
        materialAdvantage = if (bottomColor == ChessColor.WHITE) gameState.materialBalance else -gameState.materialBalance,
        isActiveTurn = !gameState.isGameOver && gameState.turn == bottomColor,
        isThinking = isBotThinking && gameState.turn == bottomColor,
      )

      // Game-over banner card
      AnimatedVisibility(
        visible = gameState.isGameOver,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        ChessGameOverCard(
          status = gameState.status,
          winner = gameState.winner,
          onPlayAgain = {
            startNewGame()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          },
        )
      }

      // Move History Card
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
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Moves",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (gameState.moveHistory.isEmpty()) {
            Text(
              text = "Tap any White piece to begin",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            )
          } else {
            Row(
              modifier = Modifier
                .weight(1f)
                .horizontalScroll(moveHistoryScroll),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val pairs = gameState.moveHistory.chunked(2)
              pairs.forEachIndexed { idx, pair ->
                val whiteSan = pair[0].san
                val blackSan = pair.getOrNull(1)?.san
                val text = if (blackSan != null) {
                  "${idx + 1}. $whiteSan $blackSan"
                } else {
                  "${idx + 1}. $whiteSan"
                }
                Text(
                  text = text,
                  style = MaterialTheme.typography.bodySmall,
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }

  // Pawn Promotion Dialog (DESIGN_LANGUAGE.md Section 5.2)
  if (pendingPromotionMoves.isNotEmpty()) {
    val promotingColor = gameState.turn
    AlertDialog(
      onDismissRequest = { pendingPromotionMoves = emptyList() },
      shape = RoundedCornerShape(28.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Tool.CHESS.icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
          Column {
            Text(
              text = "Promote Pawn",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Choose a piece to promote to",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      text = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ChessEngine.PROMOTION_CHOICES.forEach { choice ->
            val moveForChoice = pendingPromotionMoves.firstOrNull { it.promotion == choice }
            if (moveForChoice != null) {
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { commitMove(moveForChoice) }
                  .testTag("chess_promote_${choice.name}"),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  ChessPieceGlyph(
                    piece = ChessPiece(promotingColor, choice),
                    modifier = Modifier.size(34.dp),
                  )
                  Text(
                    text = choice.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(
          onClick = { pendingPromotionMoves = emptyList() },
          shape = CircleShape,
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun ChessCapturedStrip(
  color: ChessColor,
  capturedPieces: List<ChessPieceType>,
  materialAdvantage: Int,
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
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(
            if (isActiveTurn) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant,
          ),
      )
      Text(
        text = if (isThinking) "${color.displayName} • Thinking…" else color.displayName,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (isActiveTurn) FontWeight.Bold else FontWeight.Medium,
        color = if (isActiveTurn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (materialAdvantage > 0) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "+$materialAdvantage",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
          )
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      capturedPieces.take(10).forEach { capturedType ->
        ChessPieceGlyph(
          piece = ChessPiece(color.opposite, capturedType),
          modifier = Modifier.size(16.dp),
        )
      }
      if (capturedPieces.size > 10) {
        Text(
          text = "+${capturedPieces.size - 10}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ChessGameOverCard(
  status: ChessStatus,
  winner: ChessColor?,
  onPlayAgain: () -> Unit,
) {
  val headline = when (status) {
    ChessStatus.CHECKMATE -> "${winner?.displayName ?: "Player"} wins by Checkmate"
    ChessStatus.STALEMATE -> "Draw by Stalemate"
    ChessStatus.DRAW_INSUFFICIENT_MATERIAL -> "Draw by Insufficient Material"
    ChessStatus.DRAW_FIFTY_MOVE -> "Draw by 50-Move Rule"
    ChessStatus.DRAW_REPETITION -> "Draw by Repetition"
    else -> "Game Over"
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
        onClick = onPlayAgain,
        shape = CircleShape,
      ) {
        Text("Play Again")
      }
    }
  }
}

@Composable
private fun ChessBoardView(
  state: ChessGameState,
  flipped: Boolean,
  selectedSquare: ChessSquare?,
  legalTargets: Set<ChessSquare>,
  kingInCheckSquare: ChessSquare?,
  enabled: Boolean,
  onSquareTap: (ChessSquare) -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isDarkTheme = colorScheme.background.luminance() < 0.5f

  val lightSquareColor = if (isDarkTheme) {
    lerp(colorScheme.surfaceContainerHigh, colorScheme.primaryContainer, 0.22f)
  } else {
    colorScheme.surfaceContainerLowest
  }
  val darkSquareColor = if (isDarkTheme) {
    lerp(colorScheme.surfaceContainerLowest, colorScheme.primary, 0.24f)
  } else {
    lerp(colorScheme.primaryContainer, colorScheme.surfaceVariant, 0.35f)
  }
  val selectedOverlay = colorScheme.primary.copy(alpha = 0.42f)
  val lastMoveOverlay = colorScheme.tertiary.copy(alpha = 0.32f)
  val checkOverlay = colorScheme.error.copy(alpha = 0.55f)
  val hintDotColor = colorScheme.primary.copy(alpha = 0.72f)

  Card(
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(1f)
      .testTag("chess_board"),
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
            val square = ChessSquare(boardRow, boardCol)
            val isLight = (boardRow + boardCol) % 2 == 0
            val piece = state.pieceAt(square)
            val isSelected = selectedSquare == square
            val isLastMove = state.lastMove?.from == square || state.lastMove?.to == square
            val isLegalTarget = square in legalTargets
            val isCheckSquare = kingInCheckSquare == square

            val baseColor = if (isLight) lightSquareColor else darkSquareColor
            val coordColor = if (isLight) {
              colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            } else {
              colorScheme.onSurface.copy(alpha = 0.65f)
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .background(baseColor)
                .then(
                  when {
                    isCheckSquare -> Modifier.background(checkOverlay)
                    isSelected -> Modifier.background(selectedOverlay)
                    isLastMove -> Modifier.background(lastMoveOverlay)
                    else -> Modifier
                  },
                )
                .clickable(enabled = enabled) { onSquareTap(square) }
                .testTag("chess_sq_${square.toAlgebraic()}"),
              contentAlignment = Alignment.Center,
            ) {
              // Rank label on leftmost column
              if (visualCol == 0) {
                Text(
                  text = (8 - boardRow).toString(),
                  fontSize = 9.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = coordColor,
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 2.dp, top = 1.dp),
                )
              }
              // File label on bottom row
              if (visualRow == 7) {
                Text(
                  text = ('a' + boardCol).toString(),
                  fontSize = 9.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = coordColor,
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 2.dp, bottom = 1.dp),
                )
              }

              // Piece glyph
              if (piece != null) {
                ChessPieceGlyph(
                  piece = piece,
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                )
              }

              // Legal move hint dot / capture ring
              if (isLegalTarget) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  if (piece != null || (state.enPassantTarget == square && selectedSquare != null && state.pieceAt(selectedSquare)?.type == ChessPieceType.PAWN)) {
                    drawCircle(
                      color = hintDotColor,
                      radius = size.minDimension * 0.44f,
                      style = Stroke(width = size.minDimension * 0.085f),
                    )
                  } else {
                    drawCircle(
                      color = hintDotColor,
                      radius = size.minDimension * 0.16f,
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
}

/**
 * Custom Canvas-drawn Staunton-style chess piece using Material 3 color tokens so White and Black
 * pieces maintain crisp, unmistakable contrast in both Light and Dark themes.
 */
@Composable
internal fun ChessPieceGlyph(
  piece: ChessPiece,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val isDarkTheme = colorScheme.background.luminance() < 0.5f

  val fillColor = if (piece.color == ChessColor.WHITE) {
    if (isDarkTheme) colorScheme.onSurface else colorScheme.surface
  } else {
    if (isDarkTheme) colorScheme.surfaceContainerLowest else colorScheme.onSurface
  }
  val strokeColor = if (piece.color == ChessColor.WHITE) {
    if (isDarkTheme) colorScheme.surfaceContainerLowest else colorScheme.onSurface
  } else {
    if (isDarkTheme) colorScheme.onSurface.copy(alpha = 0.85f) else colorScheme.surface
  }

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val strokeW = (size.minDimension * 0.055f).coerceAtLeast(1.2f)
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (piece.type) {
      ChessPieceType.PAWN -> drawPawn(w, h, fillColor, strokeColor, stroke)
      ChessPieceType.ROOK -> drawRook(w, h, fillColor, strokeColor, stroke)
      ChessPieceType.KNIGHT -> drawKnight(w, h, fillColor, strokeColor, stroke)
      ChessPieceType.BISHOP -> drawBishop(w, h, fillColor, strokeColor, stroke)
      ChessPieceType.QUEEN -> drawQueen(w, h, fillColor, strokeColor, stroke)
      ChessPieceType.KING -> drawKing(w, h, fillColor, strokeColor, stroke)
    }
  }
}

private fun DrawScope.drawPieceBase(
  w: Float,
  h: Float,
  fill: Color,
  strokeColor: Color,
  stroke: Stroke,
) {
  val baseRectTop = h * 0.78f
  val baseH = h * 0.14f
  val left = w * 0.16f
  val rectW = w * 0.68f
  val radius = CornerRadius(h * 0.04f, h * 0.04f)
  drawRoundRect(
    color = fill,
    topLeft = Offset(left, baseRectTop),
    size = Size(rectW, baseH),
    cornerRadius = radius,
  )
  drawRoundRect(
    color = strokeColor,
    topLeft = Offset(left, baseRectTop),
    size = Size(rectW, baseH),
    cornerRadius = radius,
    style = stroke,
  )
}

private fun DrawScope.drawPawn(
  w: Float,
  h: Float,
  fill: Color,
  strokeColor: Color,
  stroke: Stroke,
) {
  val body = Path().apply {
    moveTo(w * 0.25f, h * 0.78f)
    quadraticTo(w * 0.36f, h * 0.60f, w * 0.40f, h * 0.44f)
    lineTo(w * 0.60f, h * 0.44f)
    quadraticTo(w * 0.64f, h * 0.60f, w * 0.75f, h * 0.78f)
    close()
  }
  drawPath(body, color = fill, style = Fill)
  drawPath(body, color = strokeColor, style = stroke)

  val headCenter = Offset(w * 0.50f, h * 0.30f)
  val headRadius = w * 0.17f
  drawCircle(color = fill, radius = headRadius, center = headCenter)
  drawCircle(color = strokeColor, radius = headRadius, center = headCenter, style = stroke)

  drawPieceBase(w, h, fill, strokeColor, stroke)
}

private fun DrawScope.drawRook(
  w: Float,
  h: Float,
  fill: Color,
  strokeColor: Color,
  stroke: Stroke,
) {
  val path = Path().apply {
    moveTo(w * 0.24f, h * 0.78f)
    lineTo(w * 0.30f, h * 0.36f)
    lineTo(w * 0.22f, h * 0.32f)
    lineTo(w * 0.22f, h * 0.14f)
    lineTo(w * 0.34f, h * 0.14f)
    lineTo(w * 0.34f, h * 0.23f)
    lineTo(w * 0.44f, h * 0.23f)
    lineTo(w * 0.44f, h * 0.14f)
    lineTo(w * 0.56f, h * 0.14f)
    lineTo(w * 0.56f, h * 0.23f)
    lineTo(w * 0.66f, h * 0.23f)
    lineTo(w * 0.66f, h * 0.14f)
    lineTo(w * 0.78f, h * 0.14f)
    lineTo(w * 0.78f, h * 0.32f)
    lineTo(w * 0.70f, h * 0.36f)
    lineTo(w * 0.76f, h * 0.78f)
    close()
  }
  drawPath(path, color = fill, style = Fill)
  drawPath(path, color = strokeColor, style = stroke)
  drawLine(
    color = strokeColor,
    start = Offset(w * 0.30f, h * 0.36f),
    end = Offset(w * 0.70f, h * 0.36f),
    strokeWidth = stroke.width * 0.85f,
  )
  drawPieceBase(w, h, fill, strokeColor, stroke)
}

private fun DrawScope.drawKnight(
  w: Float,
  h: Float,
  fill: Color,
  strokeColor: Color,
  stroke: Stroke,
) {
  val path = Path().apply {
    moveTo(w * 0.25f, h * 0.78f)
    quadraticTo(w * 0.28f, h * 0.56f, w * 0.45f, h * 0.48f)
    lineTo(w * 0.28f, h * 0.51f)
    quadraticTo(w * 0.19f, h * 0.51f, w * 0.19f, h * 0.42f)
    lineTo(w * 0.35f, h * 0.25f)
    lineTo(w * 0.38f, h * 0.12f)
    lineTo(w * 0.50f, h * 0.20f)
    quadraticTo(w * 0.74f, h * 0.22f, w * 0.78f, h * 0.48f)
    quadraticTo(w * 0.80f, h * 0.65f, w * 0.75f, h * 0.78f)
    close()
  }
  drawPath(path, color = fill, style = Fill)
  drawPath(path, color = strokeColor, style = stroke)
  // Eye dot
  drawCircle(
    color = strokeColor,
    radius = w * 0.036f,
    center = Offset(w * 0.39f, h * 0.32f),
  )
  drawPieceBase(w, h, fill, strokeColor, stroke)
}

private fun DrawScope.drawBishop(
  w: Float,
  h: Float,
  fill: Color,
  strokeColor: Color,
  stroke: Stroke,
) {
  val path = Path().apply {
    moveTo(w * 0.26f, h * 0.78f)
    quadraticTo(w * 0.34f, h * 0.58f, w * 0.36f, h * 0.48f)
    quadraticTo(w * 0.28f, h * 0.34f, w * 0.50f, h * 0.18f)
    quadraticTo(w * 0.72f, h * 0.34f, w * 0.64f, h * 0.48f)
    quadraticTo(w * 0.66f, h * 0.58f, w * 0.74f, h * 0.78f)
    close()
  }
  drawPath(path, color = fill, style = Fill)
  drawPath(path, color = strokeColor, style = stroke)
  // Mitre finial dot
  drawCircle(color = fill, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.13f))
  drawCircle(color = strokeColor, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.13f), style = stroke)
  // Diagonal mitre slash
  drawLine(
    color = strokeColor,
    start = Offset(w * 0.44f, h * 0.39f),
    end = Offset(w * 0.59f, h * 0.27f),
    strokeWidth = stroke.width,
    cap = StrokeCap.Round,
  )
  drawPieceBase(w, h, fill, strokeColor, stroke)
}

private fun DrawScope.drawQueen(
  w: Float,
  h: Float,
  fill: Color,
  strokeColor: Color,
  stroke: Stroke,
) {
  val path = Path().apply {
    moveTo(w * 0.24f, h * 0.78f)
    lineTo(w * 0.17f, h * 0.28f)
    lineTo(w * 0.35f, h * 0.48f)
    lineTo(w * 0.50f, h * 0.20f)
    lineTo(w * 0.65f, h * 0.48f)
    lineTo(w * 0.83f, h * 0.28f)
    lineTo(w * 0.76f, h * 0.78f)
    close()
  }
  drawPath(path, color = fill, style = Fill)
  drawPath(path, color = strokeColor, style = stroke)
  // Crown jewels
  val points = listOf(
    Offset(w * 0.17f, h * 0.24f),
    Offset(w * 0.50f, h * 0.16f),
    Offset(w * 0.83f, h * 0.24f),
  )
  for (pt in points) {
    drawCircle(color = fill, radius = w * 0.055f, center = pt)
    drawCircle(color = strokeColor, radius = w * 0.055f, center = pt, style = stroke)
  }
  drawPieceBase(w, h, fill, strokeColor, stroke)
}

private fun DrawScope.drawKing(
  w: Float,
  h: Float,
  fill: Color,
  strokeColor: Color,
  stroke: Stroke,
) {
  // Cross finial
  drawLine(
    color = strokeColor,
    start = Offset(w * 0.50f, h * 0.08f),
    end = Offset(w * 0.50f, h * 0.26f),
    strokeWidth = stroke.width * 1.25f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = strokeColor,
    start = Offset(w * 0.40f, h * 0.15f),
    end = Offset(w * 0.60f, h * 0.15f),
    strokeWidth = stroke.width * 1.25f,
    cap = StrokeCap.Round,
  )

  val path = Path().apply {
    moveTo(w * 0.25f, h * 0.78f)
    lineTo(w * 0.20f, h * 0.42f)
    quadraticTo(w * 0.26f, h * 0.24f, w * 0.42f, h * 0.32f)
    lineTo(w * 0.50f, h * 0.25f)
    lineTo(w * 0.58f, h * 0.32f)
    quadraticTo(w * 0.74f, h * 0.24f, w * 0.80f, h * 0.42f)
    lineTo(w * 0.75f, h * 0.78f)
    close()
  }
  drawPath(path, color = fill, style = Fill)
  drawPath(path, color = strokeColor, style = stroke)
  drawPieceBase(w, h, fill, strokeColor, stroke)
}
