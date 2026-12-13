package dev.knoir.toolbox.ui.tools

import kotlin.random.Random

/**
 * Player mark in Tic-Tac-Toe.
 */
enum class TicTacToeMark(val symbol: String) {
  X("X"),
  O("O");

  val opposite: TicTacToeMark
    get() = if (this == X) O else X
}

/**
 * Rules variant for Tic-Tac-Toe.
 * - [CLASSIC]: Standard 3×3 Tic-Tac-Toe.
 * - [INFINITY]: Each player keeps at most 3 marks on the board; placing a 4th removes their oldest mark (no draws).
 */
enum class TicTacToeVariant(val label: String) {
  CLASSIC("Classic"),
  INFINITY("Infinity"),
}

enum class TicTacToeStatus {
  PLAYING,
  WON,
  DRAW,
}

data class TicTacToeGameState(
  val board: List<TicTacToeMark?> = List(9) { null },
  val turn: TicTacToeMark = TicTacToeMark.X,
  val variant: TicTacToeVariant = TicTacToeVariant.CLASSIC,
  val xOrder: List<Int> = emptyList(),
  val oOrder: List<Int> = emptyList(),
  val status: TicTacToeStatus = TicTacToeStatus.PLAYING,
  val winner: TicTacToeMark? = null,
  val winningLine: List<Int>? = null,
  val lastMoveIndex: Int? = null,
  val moveCount: Int = 0,
) {
  val isGameOver: Boolean get() = status != TicTacToeStatus.PLAYING

  /**
   * In [TicTacToeVariant.INFINITY], returns the index of the active player's oldest mark that will
   * vanish on their next move, or `null` otherwise.
   */
  val nextToVanishIndex: Int?
    get() {
      if (isGameOver || variant != TicTacToeVariant.INFINITY) return null
      val activeQueue = if (turn == TicTacToeMark.X) xOrder else oOrder
      return if (activeQueue.size >= 3) activeQueue.first() else null
    }
}

/**
 * Offline Tic-Tac-Toe rules engine supporting Classic 3×3 and Infinity (3-piece vanishing) modes
 * with Easy, Medium, and Unbeatable Hard Minimax AI.
 */
object TicTacToeEngine {

  val WIN_LINES: List<List<Int>> = listOf(
    listOf(0, 1, 2),
    listOf(3, 4, 5),
    listOf(6, 7, 8),
    listOf(0, 3, 6),
    listOf(1, 4, 7),
    listOf(2, 5, 8),
    listOf(0, 4, 8),
    listOf(2, 4, 6),
  )

  fun initialState(
    variant: TicTacToeVariant = TicTacToeVariant.CLASSIC,
    startingMark: TicTacToeMark = TicTacToeMark.X,
  ): TicTacToeGameState = TicTacToeGameState(
    board = List(9) { null },
    turn = startingMark,
    variant = variant,
  )

  fun legalMoves(state: TicTacToeGameState): List<Int> {
    if (state.isGameOver) return emptyList()
    return (0..8).filter { state.board[it] == null }
  }

  /**
   * Finds the winning mark and 3-cell line on [board], if any.
   */
  fun findWinner(board: List<TicTacToeMark?>): Pair<TicTacToeMark, List<Int>>? {
    for (line in WIN_LINES) {
      val a = board[line[0]]
      if (a != null && a == board[line[1]] && a == board[line[2]]) {
        return a to line
      }
    }
    return null
  }

  /**
   * Places the active player's mark at [index] (`0..8`) if empty and game is active.
   */
  fun applyMove(state: TicTacToeGameState, index: Int): TicTacToeGameState {
    if (state.isGameOver || index !in 0..8 || state.board[index] != null) return state

    val nextBoard = state.board.toMutableList()
    var nextXOrder = state.xOrder
    var nextOOrder = state.oOrder

    if (state.variant == TicTacToeVariant.INFINITY) {
      if (state.turn == TicTacToeMark.X) {
        val queue = nextXOrder.toMutableList()
        if (queue.size >= 3) {
          val removed = queue.removeAt(0)
          nextBoard[removed] = null
        }
        queue.add(index)
        nextXOrder = queue
      } else {
        val queue = nextOOrder.toMutableList()
        if (queue.size >= 3) {
          val removed = queue.removeAt(0)
          nextBoard[removed] = null
        }
        queue.add(index)
        nextOOrder = queue
      }
    } else {
      if (state.turn == TicTacToeMark.X) {
        nextXOrder = nextXOrder + index
      } else {
        nextOOrder = nextOOrder + index
      }
    }

    nextBoard[index] = state.turn

    val winResult = findWinner(nextBoard)
    if (winResult != null) {
      return TicTacToeGameState(
        board = nextBoard,
        turn = state.turn.opposite,
        variant = state.variant,
        xOrder = nextXOrder,
        oOrder = nextOOrder,
        status = TicTacToeStatus.WON,
        winner = winResult.first,
        winningLine = winResult.second,
        lastMoveIndex = index,
        moveCount = state.moveCount + 1,
      )
    }

    val isDraw = state.variant == TicTacToeVariant.CLASSIC && nextBoard.none { it == null }
    return TicTacToeGameState(
      board = nextBoard,
      turn = state.turn.opposite,
      variant = state.variant,
      xOrder = nextXOrder,
      oOrder = nextOOrder,
      status = if (isDraw) TicTacToeStatus.DRAW else TicTacToeStatus.PLAYING,
      winner = null,
      winningLine = null,
      lastMoveIndex = index,
      moveCount = state.moveCount + 1,
    )
  }

  /**
   * Selects a legal move for the active side at the given [difficulty].
   * On [BoardGameDifficulty.HARD] in [TicTacToeVariant.CLASSIC], the bot plays perfect unbeatable Minimax.
   */
  fun chooseBotMove(
    state: TicTacToeGameState,
    difficulty: BoardGameDifficulty,
    random: Random = Random.Default,
  ): Int? {
    val moves = legalMoves(state)
    if (moves.isEmpty()) return null
    if (moves.size == 1) return moves.first()

    val botMark = state.turn

    // Check immediate winning move
    val winningMove = moves.firstOrNull { move ->
      applyMove(state, move).winner == botMark
    }

    if (difficulty == BoardGameDifficulty.EASY) {
      if (winningMove != null && random.nextFloat() < 0.35f) return winningMove
      return moves[random.nextInt(moves.size)]
    }

    if (winningMove != null) return winningMove

    if (difficulty == BoardGameDifficulty.MEDIUM) {
      // Block immediate opponent threat most of the time
      val blockMove = findImmediateThreatToBlock(state, botMark)
      if (blockMove != null && random.nextFloat() < 0.80f) return blockMove
      // Prefer center or corners with light randomness
      if (4 in moves && random.nextFloat() < 0.6f) return 4
      val corners = moves.filter { it == 0 || it == 2 || it == 6 || it == 8 }
      if (corners.isNotEmpty() && random.nextFloat() < 0.65f) {
        return corners[random.nextInt(corners.size)]
      }
      return moves[random.nextInt(moves.size)]
    }

    // HARD: Exact Minimax for Classic (unbeatable), depth-6 alpha-beta for Infinity
    // Fast opening book on empty Classic board to keep UI instantaneous and varied
    if (state.variant == TicTacToeVariant.CLASSIC && moves.size == 9) {
      val openings = listOf(0, 2, 4, 6, 8)
      return openings[random.nextInt(openings.size)]
    }

    val maxDepth = if (state.variant == TicTacToeVariant.CLASSIC) 9 else 6
    var bestScore = Int.MIN_VALUE
    val bestMoves = mutableListOf<Int>()

    for (move in moves) {
      val next = applyMove(state, move)
      val score = alphaBeta(
        state = next,
        depth = maxDepth - 1,
        alphaInit = -10_000,
        betaInit = 10_000,
        botMark = botMark,
        ply = 1,
      )
      if (score > bestScore) {
        bestScore = score
        bestMoves.clear()
        bestMoves.add(move)
      } else if (score == bestScore) {
        bestMoves.add(move)
      }
    }
    return bestMoves[random.nextInt(bestMoves.size)]
  }

  private fun findImmediateThreatToBlock(state: TicTacToeGameState, botMark: TicTacToeMark): Int? {
    val opponent = botMark.opposite
    val simulatedOppState = state.copy(turn = opponent)
    return legalMoves(simulatedOppState).firstOrNull { move ->
      applyMove(simulatedOppState, move).winner == opponent
    }
  }

  private fun evaluateInfinityHeuristic(state: TicTacToeGameState, botMark: TicTacToeMark): Int {
    val opp = botMark.opposite
    var score = 0
    if (state.board[4] == botMark) score += 6
    if (state.board[4] == opp) score -= 6
    for (line in WIN_LINES) {
      var botCount = 0
      var oppCount = 0
      for (idx in line) {
        when (state.board[idx]) {
          botMark -> botCount++
          opp -> oppCount++
          else -> Unit
        }
      }
      if (botCount == 2 && oppCount == 0) score += 14
      if (oppCount == 2 && botCount == 0) score -= 14
    }
    return score
  }

  private fun alphaBeta(
    state: TicTacToeGameState,
    depth: Int,
    alphaInit: Int,
    betaInit: Int,
    botMark: TicTacToeMark,
    ply: Int,
  ): Int {
    if (state.status == TicTacToeStatus.WON) {
      return if (state.winner == botMark) 100 - ply else -100 + ply
    }
    if (state.status == TicTacToeStatus.DRAW) return 0
    if (depth <= 0) {
      return evaluateInfinityHeuristic(state, botMark)
    }

    val moves = legalMoves(state)
    if (moves.isEmpty()) return 0

    var alpha = alphaInit
    var beta = betaInit
    val maximizing = state.turn == botMark

    if (maximizing) {
      var best = -10_000
      for (move in moves) {
        val score = alphaBeta(applyMove(state, move), depth - 1, alpha, beta, botMark, ply + 1)
        if (score > best) best = score
        if (score > alpha) alpha = score
        if (alpha >= beta) break
      }
      return best
    } else {
      var best = 10_000
      for (move in moves) {
        val score = alphaBeta(applyMove(state, move), depth - 1, alpha, beta, botMark, ply + 1)
        if (score < best) best = score
        if (score < beta) beta = score
        if (alpha >= beta) break
      }
      return best
    }
  }
}
