package dev.knoir.toolbox.ui.tools

import kotlin.math.abs
import kotlin.random.Random

/**
 * Side in Checkers (American Draughts). [DARK] starts on rows 5..7 and moves first upward.
 */
enum class CheckersSide(val displayName: String) {
  DARK("Dark"),
  LIGHT("Light");

  val opposite: CheckersSide
    get() = if (this == DARK) LIGHT else DARK
}

data class CheckersPiece(
  val side: CheckersSide,
  val isKing: Boolean = false,
)

data class CheckersSquare(
  val row: Int,
  val col: Int,
) {
  val index: Int get() = row * 8 + col

  fun isValid(): Boolean = row in 0..7 && col in 0..7

  fun isPlayable(): Boolean = isValid() && (row + col) % 2 == 1

  companion object {
    fun fromIndex(index: Int): CheckersSquare = CheckersSquare(index / 8, index % 8)
  }
}

data class CheckersMove(
  val from: CheckersSquare,
  val to: CheckersSquare,
  val captured: CheckersSquare? = null,
) {
  val isJump: Boolean get() = captured != null
}

enum class CheckersStatus {
  PLAYING,
  WON,
  DRAW,
}

data class CheckersGameState(
  val board: List<CheckersPiece?>,
  val turn: CheckersSide = CheckersSide.DARK,
  /** Non-null during a multi-jump chain: only this piece may continue jumping. */
  val lockedJumpSquare: CheckersSquare? = null,
  val movesWithoutProgress: Int = 0,
  val status: CheckersStatus = CheckersStatus.PLAYING,
  val winner: CheckersSide? = null,
  val lastMove: CheckersMove? = null,
  val moveCount: Int = 0,
) {
  val isGameOver: Boolean get() = status != CheckersStatus.PLAYING

  fun pieceAt(square: CheckersSquare): CheckersPiece? =
    if (square.isValid()) board[square.index] else null

  fun pieceAt(row: Int, col: Int): CheckersPiece? =
    if (row in 0..7 && col in 0..7) board[row * 8 + col] else null

  val darkCount: Int get() = board.count { it?.side == CheckersSide.DARK }
  val lightCount: Int get() = board.count { it?.side == CheckersSide.LIGHT }
  val darkKings: Int get() = board.count { it?.side == CheckersSide.DARK && it.isKing }
  val lightKings: Int get() = board.count { it?.side == CheckersSide.LIGHT && it.isKing }
}

/**
 * Complete 8×8 American Checkers (Draughts) rules engine with mandatory jumps, multi-jump chains,
 * king crowning, 40-move draw detection, and 3-level alpha-beta AI.
 */
object CheckersEngine {

  private const val DRAW_MOVES_WITHOUT_PROGRESS = 40

  /**
   * Creates the standard 8×8 starting position (12 Light pieces on rows 0..2, 12 Dark pieces on rows 5..7).
   */
  fun initialState(): CheckersGameState {
    val board = MutableList<CheckersPiece?>(64) { null }
    for (row in 0..7) {
      for (col in 0..7) {
        if ((row + col) % 2 == 1) {
          when {
            row <= 2 -> board[row * 8 + col] = CheckersPiece(CheckersSide.LIGHT, isKing = false)
            row >= 5 -> board[row * 8 + col] = CheckersPiece(CheckersSide.DARK, isKing = false)
          }
        }
      }
    }
    return CheckersGameState(board = board)
  }

  private fun forwardRowDeltas(piece: CheckersPiece): IntArray {
    return if (piece.isKing) {
      intArrayOf(-1, 1)
    } else if (piece.side == CheckersSide.DARK) {
      intArrayOf(-1)
    } else {
      intArrayOf(1)
    }
  }

  private fun jumpMovesFrom(
    board: List<CheckersPiece?>,
    from: CheckersSquare,
    piece: CheckersPiece,
  ): List<CheckersMove> {
    val jumps = ArrayList<CheckersMove>(4)
    val rowDeltas = forwardRowDeltas(piece)
    for (dr in rowDeltas) {
      for (dc in intArrayOf(-1, 1)) {
        val midRow = from.row + dr
        val midCol = from.col + dc
        val landRow = from.row + 2 * dr
        val landCol = from.col + 2 * dc
        if (landRow !in 0..7 || landCol !in 0..7) continue
        val midPiece = board[midRow * 8 + midCol]
        if (midPiece != null && midPiece.side != piece.side && board[landRow * 8 + landCol] == null) {
          jumps.add(
            CheckersMove(
              from = from,
              to = CheckersSquare(landRow, landCol),
              captured = CheckersSquare(midRow, midCol),
            ),
          )
        }
      }
    }
    return jumps
  }

  private fun quietMovesFrom(
    board: List<CheckersPiece?>,
    from: CheckersSquare,
    piece: CheckersPiece,
  ): List<CheckersMove> {
    val moves = ArrayList<CheckersMove>(4)
    val rowDeltas = forwardRowDeltas(piece)
    for (dr in rowDeltas) {
      for (dc in intArrayOf(-1, 1)) {
        val toRow = from.row + dr
        val toCol = from.col + dc
        if (toRow in 0..7 && toCol in 0..7 && board[toRow * 8 + toCol] == null) {
          moves.add(CheckersMove(from = from, to = CheckersSquare(toRow, toCol)))
        }
      }
    }
    return moves
  }

  /**
   * Returns all legal moves for the active side in [state], enforcing mandatory captures and multi-jump locks.
   */
  fun legalMoves(state: CheckersGameState): List<CheckersMove> {
    if (state.isGameOver) return emptyList()

    val locked = state.lockedJumpSquare
    if (locked != null) {
      val piece = state.pieceAt(locked) ?: return emptyList()
      if (piece.side != state.turn) return emptyList()
      return jumpMovesFrom(state.board, locked, piece)
    }

    val allJumps = ArrayList<CheckersMove>()
    for (i in 0..63) {
      val piece = state.board[i] ?: continue
      if (piece.side != state.turn) continue
      allJumps.addAll(jumpMovesFrom(state.board, CheckersSquare.fromIndex(i), piece))
    }
    if (allJumps.isNotEmpty()) return allJumps

    val quiet = ArrayList<CheckersMove>()
    for (i in 0..63) {
      val piece = state.board[i] ?: continue
      if (piece.side != state.turn) continue
      quiet.addAll(quietMovesFrom(state.board, CheckersSquare.fromIndex(i), piece))
    }
    return quiet
  }

  /**
   * Returns all legal moves originating from [square] in [state].
   */
  fun legalMovesFrom(state: CheckersGameState, square: CheckersSquare): List<CheckersMove> {
    return legalMoves(state).filter { it.from == square }
  }

  /**
   * Returns `true` if a mandatory capture is currently active for the side to move.
   */
  fun hasMandatoryJump(state: CheckersGameState): Boolean {
    return legalMoves(state).any { it.isJump }
  }

  /**
   * Applies [move] to [state], handling captures, kinging, multi-jump continuation, and win/draw detection.
   */
  fun applyMove(state: CheckersGameState, move: CheckersMove): CheckersGameState {
    if (state.isGameOver) return state
    val piece = state.pieceAt(move.from) ?: return state
    if (piece.side != state.turn) return state

    val nextBoard = state.board.toMutableList()
    nextBoard[move.from.index] = null
    if (move.captured != null) {
      nextBoard[move.captured.index] = null
    }

    val crownRow = if (piece.side == CheckersSide.DARK) 0 else 7
    val newlyCrowned = !piece.isKing && move.to.row == crownRow
    val landedPiece = if (newlyCrowned) piece.copy(isKing = true) else piece
    nextBoard[move.to.index] = landedPiece

    // Check for multi-jump continuation (standard American checkers: crowning ends turn)
    if (move.isJump && !newlyCrowned) {
      val followUpJumps = jumpMovesFrom(nextBoard, move.to, landedPiece)
      if (followUpJumps.isNotEmpty()) {
        return CheckersGameState(
          board = nextBoard,
          turn = state.turn,
          lockedJumpSquare = move.to,
          movesWithoutProgress = 0,
          status = CheckersStatus.PLAYING,
          winner = null,
          lastMove = move,
          moveCount = state.moveCount + 1,
        )
      }
    }

    val nextTurn = state.turn.opposite
    val nextNoProgress = if (move.isJump || !piece.isKing) 0 else state.movesWithoutProgress + 1

    val probeState = CheckersGameState(
      board = nextBoard,
      turn = nextTurn,
      lockedJumpSquare = null,
      movesWithoutProgress = nextNoProgress,
      status = CheckersStatus.PLAYING,
      winner = null,
      lastMove = move,
      moveCount = state.moveCount + 1,
    )

    val opponentMoves = legalMoves(probeState)
    return when {
      opponentMoves.isEmpty() -> probeState.copy(
        status = CheckersStatus.WON,
        winner = state.turn,
      )
      nextNoProgress >= DRAW_MOVES_WITHOUT_PROGRESS -> probeState.copy(
        status = CheckersStatus.DRAW,
        winner = null,
      )
      else -> probeState
    }
  }

  // ---- Offline Alpha-Beta Checkers Bot ----

  private fun evaluate(state: CheckersGameState, perspective: CheckersSide): Int {
    if (state.status == CheckersStatus.WON) {
      return if (state.winner == perspective) 100_000 else -100_000
    }
    if (state.status == CheckersStatus.DRAW) return 0

    var score = 0
    for (i in 0..63) {
      val piece = state.board[i] ?: continue
      val row = i / 8
      val col = i % 8

      var value = if (piece.isKing) 185 else 100

      // Advancement bonus for men
      if (!piece.isKing) {
        val advancement = if (piece.side == CheckersSide.DARK) (7 - row) else row
        value += advancement * 6
        // Back-row guard bonus
        val homeRow = if (piece.side == CheckersSide.DARK) 7 else 0
        if (row == homeRow) value += 12
      } else {
        // Centralization bonus for kings
        val distCenter = abs(row - 3.5) + abs(col - 3.5)
        value += ((7.0 - distCenter) * 4.0).toInt()
      }

      // Center control bonus
      if (row in 2..5 && col in 2..5) {
        value += 10
      }
      // Side wall safety
      if (col == 0 || col == 7) {
        value += 4
      }

      if (piece.side == perspective) score += value else score -= value
    }
    return score
  }

  private fun moveOrderScore(state: CheckersGameState, move: CheckersMove): Int {
    var score = 0
    if (move.isJump) score += 200
    val piece = state.pieceAt(move.from)
    if (piece != null && !piece.isKing) {
      val crownRow = if (piece.side == CheckersSide.DARK) 0 else 7
      if (move.to.row == crownRow) score += 120
    }
    if (move.to.row in 2..5 && move.to.col in 2..5) score += 15
    return score
  }

  /**
   * Selects a legal move for the active side at the requested [difficulty].
   */
  fun chooseBotMove(
    state: CheckersGameState,
    difficulty: BoardGameDifficulty,
    random: Random = Random.Default,
  ): CheckersMove? {
    val moves = legalMoves(state)
    if (moves.isEmpty()) return null
    if (moves.size == 1) return moves.first()

    if (difficulty == BoardGameDifficulty.EASY) {
      if (random.nextFloat() < 0.55f) {
        return moves[random.nextInt(moves.size)]
      }
      val ordered = moves.shuffled(random)
      return ordered.maxByOrNull { move ->
        evaluate(applyMove(state, move), state.turn) + random.nextInt(-30, 31)
      }
    }

    val maxDepth = when (difficulty) {
      BoardGameDifficulty.EASY -> 1
      BoardGameDifficulty.MEDIUM -> 4
      BoardGameDifficulty.HARD -> 6
    }
    val jitter = if (difficulty == BoardGameDifficulty.MEDIUM) 14 else 3
    val botSide = state.turn

    val ordered = moves.sortedByDescending { moveOrderScore(state, it) }
    var bestMove = ordered.first()
    var bestScore = Int.MIN_VALUE
    var alpha = -1_000_000
    val beta = 1_000_000

    for (move in ordered) {
      val next = applyMove(state, move)
      val nextDepth = if (next.turn == state.turn) maxDepth else maxDepth - 1
      val score = alphaBeta(
        state = next,
        depth = nextDepth,
        alphaInit = alpha,
        betaInit = beta,
        botSide = botSide,
        ply = 1,
      ) + random.nextInt(-jitter, jitter + 1)

      if (score > bestScore) {
        bestScore = score
        bestMove = move
      }
      if (score > alpha) alpha = score
    }
    return bestMove
  }

  private fun alphaBeta(
    state: CheckersGameState,
    depth: Int,
    alphaInit: Int,
    betaInit: Int,
    botSide: CheckersSide,
    ply: Int,
  ): Int {
    if (state.isGameOver) {
      return when (state.status) {
        CheckersStatus.WON -> if (state.winner == botSide) 100_000 - ply else -100_000 + ply
        CheckersStatus.DRAW -> 0
        CheckersStatus.PLAYING -> 0
      }
    }
    if (depth <= 0) {
      return evaluate(state, botSide)
    }

    val moves = legalMoves(state).sortedByDescending { moveOrderScore(state, it) }
    if (moves.isEmpty()) {
      return if (state.turn == botSide) -100_000 + ply else 100_000 - ply
    }

    var alpha = alphaInit
    var beta = betaInit
    val maximizing = state.turn == botSide

    if (maximizing) {
      var best = -1_000_000
      for (move in moves) {
        val next = applyMove(state, move)
        val nextDepth = if (next.turn == state.turn) depth else depth - 1
        val score = alphaBeta(next, nextDepth, alpha, beta, botSide, ply + 1)
        if (score > best) best = score
        if (score > alpha) alpha = score
        if (alpha >= beta) break
      }
      return best
    } else {
      var best = 1_000_000
      for (move in moves) {
        val next = applyMove(state, move)
        val nextDepth = if (next.turn == state.turn) depth else depth - 1
        val score = alphaBeta(next, nextDepth, alpha, beta, botSide, ply + 1)
        if (score < best) best = score
        if (score < beta) beta = score
        if (alpha >= beta) break
      }
      return best
    }
  }
}
