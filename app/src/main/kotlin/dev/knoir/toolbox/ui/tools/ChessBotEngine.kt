package dev.knoir.toolbox.ui.tools

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * High-performance offline chess AI engine using a zero-allocation `IntArray(64)` make/unmake
 * board representation, incremental Zobrist hashing, transposition table, iterative deepening,
 * principal-variation / MVV-LVA / killer / history move ordering, null-move pruning, late-move
 * reductions, check-aware quiescence search, tapered middlegame/endgame evaluation, endgame
 * mop-up evaluation, repetition awareness, and a compact opening book.
 */
internal object ChessBotEngine {

  // ---- Piece & Color Encoding ----

  private const val EMPTY = 0
  private const val PAWN = 1
  private const val KNIGHT = 2
  private const val BISHOP = 3
  private const val ROOK = 4
  private const val QUEEN = 5
  private const val KING = 6

  private const val WHITE = 0
  private const val BLACK = 1

  private const val WP = PAWN
  private const val WN = KNIGHT
  private const val WB = BISHOP
  private const val WR = ROOK
  private const val WQ = QUEEN
  private const val WK = KING

  private const val BP = 8 or PAWN
  private const val BN = 8 or KNIGHT
  private const val BB = 8 or BISHOP
  private const val BR = 8 or ROOK
  private const val BQ = 8 or QUEEN
  private const val BK = 8 or KING

  private const val CASTLE_WK = 1
  private const val CASTLE_WQ = 2
  private const val CASTLE_BK = 4
  private const val CASTLE_BQ = 8

  private const val MAX_PLY = 64
  private const val MOVE_STRIDE = 256

  private const val INF = 1_000_000
  private const val MATE_SCORE = 100_000
  private const val MATE_THRESHOLD = 90_000

  // Packed move bit masks
  private const val NO_MOVE = 0
  private const val FLAG_EP = 1 shl 15
  private const val FLAG_CASTLE_KS = 1 shl 16
  private const val FLAG_CASTLE_QS = 1 shl 17
  private const val FLAG_CAPTURE = 1 shl 18

  // Transposition table bound flags
  private const val TT_EMPTY = 0
  private const val TT_EXACT = 1
  private const val TT_LOWER = 2
  private const val TT_UPPER = 3

  private const val TT_SIZE = 1 shl 15 // 32,768 entries (~512 KB per search context)
  private const val TT_MASK = TT_SIZE - 1

  private val KNIGHT_DR = intArrayOf(-2, -2, -1, -1, 1, 1, 2, 2)
  private val KNIGHT_DC = intArrayOf(-1, 1, -2, 2, -2, 2, -1, 1)

  private val KING_DR = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)
  private val KING_DC = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)

  private val BISHOP_DR = intArrayOf(-1, -1, 1, 1)
  private val BISHOP_DC = intArrayOf(-1, 1, -1, 1)

  private val ROOK_DR = intArrayOf(-1, 1, 0, 0)
  private val ROOK_DC = intArrayOf(0, 0, -1, 1)

  private val QUEEN_DR = intArrayOf(-1, -1, 1, 1, -1, 1, 0, 0)
  private val QUEEN_DC = intArrayOf(-1, 1, -1, 1, 0, 0, -1, 1)

  // Material values by piece type index (0..6): MG and EG
  private val MG_VALUE = intArrayOf(0, 100, 320, 330, 500, 900, 0)
  private val EG_VALUE = intArrayOf(0, 120, 310, 330, 520, 950, 0)
  private val PHASE_WEIGHT = intArrayOf(0, 0, 1, 1, 2, 4, 0)

  // ---- Tapered Piece-Square Tables (White perspective: index 0 = a8, index 63 = h1) ----

  private val PAWN_MG_PST = intArrayOf(
    0, 0, 0, 0, 0, 0, 0, 0,
    50, 50, 50, 50, 50, 50, 50, 50,
    10, 10, 20, 30, 30, 20, 10, 10,
    5, 5, 10, 27, 27, 10, 5, 5,
    0, 0, 0, 24, 24, 0, 0, 0,
    5, -5, -10, 0, 0, -10, -5, 5,
    5, 10, 10, -20, -20, 10, 10, 5,
    0, 0, 0, 0, 0, 0, 0, 0,
  )

  private val PAWN_EG_PST = intArrayOf(
    0, 0, 0, 0, 0, 0, 0, 0,
    90, 90, 90, 90, 90, 90, 90, 90,
    50, 50, 50, 50, 50, 50, 50, 50,
    30, 30, 30, 30, 30, 30, 30, 30,
    15, 15, 15, 15, 15, 15, 15, 15,
    5, 5, 5, 5, 5, 5, 5, 5,
    0, 0, 0, 0, 0, 0, 0, 0,
    0, 0, 0, 0, 0, 0, 0, 0,
  )

  private val KNIGHT_MG_PST = intArrayOf(
    -50, -40, -30, -30, -30, -30, -40, -50,
    -40, -20, 0, 5, 5, 0, -20, -40,
    -30, 5, 12, 18, 18, 12, 5, -30,
    -30, 5, 18, 24, 24, 18, 5, -30,
    -30, 0, 15, 22, 22, 15, 0, -30,
    -30, 5, 12, 15, 15, 12, 5, -30,
    -40, -20, 0, 5, 5, 0, -20, -40,
    -50, -40, -30, -30, -30, -30, -40, -50,
  )

  private val KNIGHT_EG_PST = intArrayOf(
    -50, -40, -30, -20, -20, -30, -40, -50,
    -30, -20, -10, 0, 0, -10, -20, -30,
    -20, -10, 5, 12, 12, 5, -10, -20,
    -20, 0, 12, 18, 18, 12, 0, -20,
    -20, 0, 12, 18, 18, 12, 0, -20,
    -20, -10, 5, 12, 12, 5, -10, -20,
    -30, -20, -10, 0, 0, -10, -20, -30,
    -50, -40, -30, -20, -20, -30, -40, -50,
  )

  private val BISHOP_MG_PST = intArrayOf(
    -20, -10, -10, -10, -10, -10, -10, -20,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -10, 0, 8, 12, 12, 8, 0, -10,
    -10, 6, 8, 14, 14, 8, 6, -10,
    -10, 0, 12, 14, 14, 12, 0, -10,
    -10, 10, 10, 10, 10, 10, 10, -10,
    -10, 8, 0, 0, 0, 0, 8, -10,
    -20, -10, -10, -10, -10, -10, -10, -20,
  )

  private val BISHOP_EG_PST = intArrayOf(
    -20, -10, -10, -10, -10, -10, -10, -20,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -10, 0, 8, 10, 10, 8, 0, -10,
    -10, 0, 10, 14, 14, 10, 0, -10,
    -10, 0, 10, 14, 14, 10, 0, -10,
    -10, 0, 8, 10, 10, 8, 0, -10,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -20, -10, -10, -10, -10, -10, -10, -20,
  )

  private val ROOK_MG_PST = intArrayOf(
    0, 0, 0, 5, 5, 0, 0, 0,
    5, 12, 12, 12, 12, 12, 12, 5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    -5, 0, 0, 0, 0, 0, 0, -5,
    0, 0, 4, 10, 10, 4, 0, 0,
  )

  private val ROOK_EG_PST = intArrayOf(
    5, 5, 5, 5, 5, 5, 5, 5,
    10, 12, 12, 12, 12, 12, 12, 10,
    0, 0, 0, 0, 0, 0, 0, 0,
    0, 0, 0, 0, 0, 0, 0, 0,
    0, 0, 0, 0, 0, 0, 0, 0,
    0, 0, 0, 0, 0, 0, 0, 0,
    0, 0, 0, 0, 0, 0, 0, 0,
    0, 0, 0, 0, 0, 0, 0, 0,
  )

  private val QUEEN_MG_PST = intArrayOf(
    -20, -10, -10, -5, -5, -10, -10, -20,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -10, 0, 5, 5, 5, 5, 0, -10,
    -5, 0, 5, 5, 5, 5, 0, -5,
    0, 0, 5, 5, 5, 5, 0, -5,
    -10, 5, 5, 5, 5, 5, 0, -10,
    -10, 0, 5, 0, 0, 0, 0, -10,
    -20, -10, -10, -5, -5, -10, -10, -20,
  )

  private val QUEEN_EG_PST = intArrayOf(
    -20, -10, -10, -5, -5, -10, -10, -20,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -10, 0, 8, 10, 10, 8, 0, -10,
    -5, 0, 10, 14, 14, 10, 0, -5,
    -5, 0, 10, 14, 14, 10, 0, -5,
    -10, 0, 8, 10, 10, 8, 0, -10,
    -10, 0, 0, 0, 0, 0, 0, -10,
    -20, -10, -10, -5, -5, -10, -10, -20,
  )

  private val KING_MG_PST = intArrayOf(
    -30, -40, -40, -50, -50, -40, -40, -30,
    -30, -40, -40, -50, -50, -40, -40, -30,
    -30, -40, -40, -50, -50, -40, -40, -30,
    -30, -40, -40, -50, -50, -40, -40, -30,
    -20, -30, -30, -40, -40, -30, -30, -20,
    -10, -20, -20, -20, -20, -20, -20, -10,
    20, 20, 0, 0, 0, 0, 20, 20,
    20, 35, 10, 0, 0, 10, 35, 20,
  )

  private val KING_EG_PST = intArrayOf(
    -50, -30, -20, -15, -15, -20, -30, -50,
    -30, -10, 5, 10, 10, 5, -10, -30,
    -20, 5, 20, 28, 28, 20, 5, -20,
    -15, 10, 28, 36, 36, 28, 10, -15,
    -15, 10, 28, 36, 36, 28, 10, -15,
    -20, 5, 20, 28, 28, 20, 5, -20,
    -30, -10, 5, 10, 10, 5, -10, -30,
    -50, -30, -20, -15, -15, -20, -30, -50,
  )

  private val PASSED_PAWN_MG = intArrayOf(0, 5, 10, 18, 32, 55, 85, 0)
  private val PASSED_PAWN_EG = intArrayOf(0, 12, 22, 40, 70, 115, 175, 0)

  // Center Manhattan distance for endgame mop-up (0 in center d4/d5/e4/e5, 6 in corners)
  private val CENTER_MANHATTAN = IntArray(64) { sq ->
    val r = sq ushr 3
    val c = sq and 7
    val dr = max(3 - r, r - 4)
    val dc = max(3 - c, c - 4)
    dr + dc
  }

  // ---- Zobrist Hash Tables ----

  private val ZOBRIST_PIECE = Array(16) { LongArray(64) }
  private val ZOBRIST_CASTLING = LongArray(16)
  private val ZOBRIST_EP_FILE = LongArray(8)
  private val ZOBRIST_SIDE: Long

  init {
    val rng = Random(0x5A17C4E55B07L)
    for (p in 0 until 16) {
      for (sq in 0 until 64) {
        ZOBRIST_PIECE[p][sq] = rng.nextLong()
      }
    }
    for (i in 0 until 16) ZOBRIST_CASTLING[i] = rng.nextLong()
    for (f in 0 until 8) ZOBRIST_EP_FILE[f] = rng.nextLong()
    ZOBRIST_SIDE = rng.nextLong()
  }

  // ---- Compact Opening Book (UCI-style algebraic coordinate lines) ----

  private val OPENING_LINES: List<List<String>> = listOf(
    // Italian Game
    listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "f8c5", "c2c3", "g8f6"),
    listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6", "d2d3", "f8c5"),
    // Ruy Lopez
    listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6", "b5a4", "g8f6"),
    // Scotch Game
    listOf("e2e4", "e7e5", "g1f3", "b8c6", "d2d4", "e5d4", "f3d4", "g8f6"),
    // Sicilian Defense
    listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6"),
    listOf("e2e4", "c7c5", "g1f3", "b8c6", "d2d4", "c5d4", "f3d4", "g8f6"),
    listOf("e2e4", "c7c5", "b1c3", "b8c6", "g1f3", "e7e6"),
    // French Defense
    listOf("e2e4", "e7e6", "d2d4", "d7d5", "b1c3", "g8f6"),
    listOf("e2e4", "e7e6", "d2d4", "d7d5", "e4d5", "e6d5", "g1f3", "g8f6"),
    // Caro-Kann Defense
    listOf("e2e4", "c7c6", "d2d4", "d7d5", "b1c3", "d5e4", "c3e4", "c8f5"),
    // Queen's Gambit Declined / Accepted
    listOf("d2d4", "d7d5", "c2c4", "e7e6", "b1c3", "g8f6", "c1g5", "f8e7"),
    listOf("d2d4", "d7d5", "c2c4", "c7c6", "g1f3", "g8f6", "b1c3", "e7e6"),
    // London System
    listOf("d2d4", "d7d5", "c1f4", "g8f6", "e2e3", "e7e6", "g1f3", "f8d6"),
    // King's Indian / Nimzo
    listOf("d2d4", "g8f6", "c2c4", "g7g6", "b1c3", "f8g7", "e2e4", "d7d6"),
    listOf("d2d4", "g8f6", "c2c4", "e7e6", "b1c3", "f8b4", "e2e3", "e8g8"),
    // English Opening
    listOf("c2c4", "e7e5", "b1c3", "g8f6", "g1f3", "b8c6"),
    listOf("c2c4", "c7c5", "g1f3", "g8f6", "b1c3", "b8c6"),
    // Reti Opening
    listOf("g1f3", "d7d5", "d2d4", "g8f6", "c2c4", "e7e6"),
  )

  // ---- Inline Helpers ----

  private fun pieceType(p: Int): Int = p and 7
  private fun pieceColor(p: Int): Int = (p ushr 3) and 1
  private fun makePiece(color: Int, type: Int): Int = (color shl 3) or type

  private fun packMove(
    from: Int,
    to: Int,
    promo: Int = 0,
    flags: Int = 0,
    captured: Int = 0,
  ): Int = from or (to shl 6) or (promo shl 12) or flags or (captured shl 19)

  private fun moveFrom(m: Int): Int = m and 63
  private fun moveTo(m: Int): Int = (m ushr 6) and 63
  private fun movePromo(m: Int): Int = (m ushr 12) and 7
  private fun moveCaptured(m: Int): Int = (m ushr 19) and 15
  private fun isMoveCapture(m: Int): Boolean = (m and FLAG_CAPTURE) != 0
  private fun isMoveEp(m: Int): Boolean = (m and FLAG_EP) != 0
  private fun isMoveCastleKs(m: Int): Boolean = (m and FLAG_CASTLE_KS) != 0
  private fun isMoveCastleQs(m: Int): Boolean = (m and FLAG_CASTLE_QS) != 0

  // ---- Public Entry Point ----

  fun chooseBotMove(
    state: ChessGameState,
    difficulty: BoardGameDifficulty,
    random: Random = Random.Default,
  ): ChessMove? {
    val legalMoves = ChessEngine.legalMoves(state)
    if (legalMoves.isEmpty()) return null
    if (legalMoves.size == 1) return legalMoves.first()

    // Try opening book for Medium & Hard in early plies
    if (difficulty != BoardGameDifficulty.EASY) {
      val maxBookPlies = if (difficulty == BoardGameDifficulty.HARD) 8 else 6
      if (state.moveHistory.size < maxBookPlies) {
        val bookMove = probeOpeningBook(state, legalMoves, random)
        if (bookMove != null) return bookMove
      }
    }

    val ctx = SearchContext(state)
    return when (difficulty) {
      BoardGameDifficulty.EASY -> ctx.chooseEasyMove(legalMoves, random)
      BoardGameDifficulty.MEDIUM -> ctx.chooseMediumMove(legalMoves, random)
      BoardGameDifficulty.HARD -> ctx.chooseHardMove(legalMoves)
    }
  }

  private fun probeOpeningBook(
    state: ChessGameState,
    legalMoves: List<ChessMove>,
    random: Random,
  ): ChessMove? {
    // Only use opening book for games that actually started from the standard initial position
    if (state.moveHistory.isEmpty()) {
      val init = ChessEngine.initialState()
      if (state.turn != ChessColor.WHITE || state.castlingRights != init.castlingRights || state.board != init.board) {
        return null
      }
    } else {
      val replay = SearchContextReplay(state.moveHistory)
      val curCtx = SearchContext(state)
      if (!replay.matches(curCtx.board, curCtx.sideToMove, curCtx.castling, curCtx.epSquare)) {
        return null
      }
    }

    val played = state.moveHistory.map { rec ->
      rec.move.from.toAlgebraic() + rec.move.to.toAlgebraic()
    }
    val ply = played.size
    val candidates = mutableListOf<ChessMove>()
    for (line in OPENING_LINES) {
      if (line.size <= ply) continue
      var matches = true
      for (i in 0 until ply) {
        if (line[i] != played[i]) {
          matches = false
          break
        }
      }
      if (!matches) continue
      val nextUci = line[ply]
      val fromSq = ChessSquare.fromAlgebraic(nextUci.substring(0, 2)) ?: continue
      val toSq = ChessSquare.fromAlgebraic(nextUci.substring(2, 4)) ?: continue
      val legal = legalMoves.firstOrNull { it.from == fromSq && it.to == toSq && it.promotion == null }
      if (legal != null) {
        candidates.add(legal)
      }
    }
    if (candidates.isEmpty()) return null
    return candidates[random.nextInt(candidates.size)]
  }

  // ---- Fast Board & Search Context (Per-Call, Thread-Safe) ----

  private class SearchContext(state: ChessGameState) {
    val board = IntArray(64)
    var sideToMove: Int = if (state.turn == ChessColor.WHITE) WHITE else BLACK
    var castling: Int = 0
    var epSquare: Int = state.enPassantTarget?.index ?: -1
    var halfMoveClock: Int = state.halfMoveClock
    val kingSq = IntArray(2) { -1 }
    var hash: Long = 0L

    // Undo stacks
    private val undoCaptured = IntArray(MAX_PLY)
    private val undoCastling = IntArray(MAX_PLY)
    private val undoEp = IntArray(MAX_PLY)
    private val undoHalfMove = IntArray(MAX_PLY)
    private val undoHash = LongArray(MAX_PLY)
    private var undoSp = 0

    // Game + search position hash history for repetition detection
    private val historyHashes = LongArray(1024)
    private var historyLen = 0

    // Preallocated move & ordering buffers per ply
    private val moveBuf = IntArray(MAX_PLY * MOVE_STRIDE)
    private val scoreBuf = IntArray(MAX_PLY * MOVE_STRIDE)

    // Killer moves (2 per ply) & history heuristic [color][from][to]
    private val killer1 = IntArray(MAX_PLY)
    private val killer2 = IntArray(MAX_PLY)
    private val historyTable = Array(2) { IntArray(64 * 64) }

    // Transposition table
    private val ttKey = LongArray(TT_SIZE)
    private val ttMove = IntArray(TT_SIZE)
    private val ttScore = IntArray(TT_SIZE)
    private val ttDepth = ByteArray(TT_SIZE)
    private val ttFlag = ByteArray(TT_SIZE)

    // Search limits & control
    private var nodes = 0L
    private var maxNodes = Long.MAX_VALUE
    private var deadlineNanos = Long.MAX_VALUE
    private var aborted = false

    // Scratch arrays for pawn structure evaluation
    private val whitePawnCount = IntArray(8)
    private val blackPawnCount = IntArray(8)
    private val whitePawnMaxRow = IntArray(8)
    private val blackPawnMinRow = IntArray(8)

    init {
      loadState(state)
      initHistory(state)
    }

    private fun loadState(state: ChessGameState) {
      for (i in 0 until 64) {
        val p = state.board[i]
        if (p == null) {
          board[i] = EMPTY
        } else {
          val color = if (p.color == ChessColor.WHITE) WHITE else BLACK
          val type = when (p.type) {
            ChessPieceType.PAWN -> PAWN
            ChessPieceType.KNIGHT -> KNIGHT
            ChessPieceType.BISHOP -> BISHOP
            ChessPieceType.ROOK -> ROOK
            ChessPieceType.QUEEN -> QUEEN
            ChessPieceType.KING -> KING
          }
          val code = makePiece(color, type)
          board[i] = code
          if (type == KING) kingSq[color] = i
        }
      }
      sideToMove = if (state.turn == ChessColor.WHITE) WHITE else BLACK
      castling = (if (state.castlingRights.whiteKingSide) CASTLE_WK else 0) or
        (if (state.castlingRights.whiteQueenSide) CASTLE_WQ else 0) or
        (if (state.castlingRights.blackKingSide) CASTLE_BK else 0) or
        (if (state.castlingRights.blackQueenSide) CASTLE_BQ else 0)
      epSquare = state.enPassantTarget?.index ?: -1
      halfMoveClock = state.halfMoveClock
      hash = computeHash()
    }

    private fun initHistory(state: ChessGameState) {
      // Replay moveHistory from initialState to get exact Zobrist hashes for repetition detection
      if (state.moveHistory.isNotEmpty()) {
        val replay = SearchContextReplay(state.moveHistory)
        if (replay.matches(board, sideToMove, castling, epSquare)) {
          val count = min(replay.hashes.size, historyHashes.size - MAX_PLY)
          for (i in 0 until count) {
            historyHashes[i] = replay.hashes[i]
          }
          historyLen = count
          return
        }
      }
      historyHashes[0] = hash
      historyLen = 1
    }

    private fun computeHash(): Long {
      var h = 0L
      for (sq in 0 until 64) {
        val p = board[sq]
        if (p != EMPTY) {
          h = h xor ZOBRIST_PIECE[p][sq]
        }
      }
      h = h xor ZOBRIST_CASTLING[castling]
      if (epSquare >= 0) {
        h = h xor ZOBRIST_EP_FILE[epSquare and 7]
      }
      if (sideToMove == BLACK) {
        h = h xor ZOBRIST_SIDE
      }
      return h
    }

    // ---- Difficulty Entry Points ----

    /**
     * Easy (~750-950 Elo): plays sensible beginner chess. Takes hanging pieces and spots
     * mate-in-1 reliably, but uses shallow depth-1 search with controlled inaccuracy so casual
     * players can outplay it tactically.
     */
    fun chooseEasyMove(legalMoves: List<ChessMove>, random: Random): ChessMove {
      maxNodes = 15_000L
      deadlineNanos = System.nanoTime() + 100_000_000L
      aborted = false

      val rootMoves = generateLegalRootMoves()
      if (rootMoves.isEmpty()) return legalMoves.first()

      val scored = ArrayList<Pair<Int, Int>>(rootMoves.size)
      var bestScore = -INF

      for (m in rootMoves) {
        makeMove(m)
        // Shallow 1-ply lookahead with minimal quiescence (qPly = 1) so Easy takes free pieces
        // and spots immediate mate-in-1, while still being vulnerable to deeper tactics.
        val score = -quiescence(-INF, INF, ply = 1, qPly = 1)
        unmakeMove(m)
        scored.add(m to score)
        if (score > bestScore) bestScore = score
      }

      // Always play a forced mate-in-1 if found
      if (bestScore >= MATE_THRESHOLD) {
        val mateMove = scored.first { it.second == bestScore }.first
        return toChessMove(mateMove, legalMoves)
      }

      // 65% of the time pick among solid moves within 45 cp of best;
      // 35% of the time allow a beginner inaccuracy (within 220 cp of best, excluding losing a Queen).
      val tolerance = if (random.nextFloat() < 0.65f) 45 else 220
      val pool = scored.filter { it.second >= bestScore - tolerance }
      val chosen = pool[random.nextInt(pool.size)].first
      return toChessMove(chosen, legalMoves)
    }

    /**
     * Medium (~1400 Elo): depth-3 alpha-beta with full quiescence, clean tactical vision
     * (never hangs free pieces to 1-2 move tactics), and tiny controlled variety among
     * genuinely equal moves without ever corrupting alpha-beta bounds.
     */
    fun chooseMediumMove(legalMoves: List<ChessMove>, random: Random): ChessMove {
      val rootMoves = generateLegalRootMoves()
      if (rootMoves.isEmpty()) return legalMoves.first()

      val targetDepth = 3
      maxNodes = 60_000L
      deadlineNanos = System.nanoTime() + 250_000_000L
      aborted = false

      var bestMove = rootMoves[0]
      var bestScore = -INF
      var completedMoves = rootMoves.copyOf()
      var completedScores = IntArray(rootMoves.size) { -INF }

      for (depth in 1..targetDepth) {
        val iterScores = IntArray(rootMoves.size) { -INF }
        var iterBestMove = bestMove
        var iterBestScore = -INF

        // Order best move from previous iteration first
        orderRootMoves(rootMoves, bestMove)

        // Use a slightly relaxed root window (best - 24) so moves genuinely within 18 cp
        // get accurate scores for safe tie-breaking, while worse moves still prune cleanly.
        val varietyMargin = 24
        var alpha = -INF
        for (i in rootMoves.indices) {
          val m = rootMoves[i]
          makeMove(m)
          val searchAlpha = if (alpha > -INF + varietyMargin) alpha - varietyMargin else -INF
          val score = -negamax(depth - 1, -INF, -searchAlpha, ply = 1, allowNull = true)
          unmakeMove(m)
          if (aborted) break

          iterScores[i] = score
          if (score > iterBestScore) {
            iterBestScore = score
            iterBestMove = m
            if (score > alpha) alpha = score
          }
        }
        if (aborted) break
        bestMove = iterBestMove
        bestScore = iterBestScore
        completedMoves = rootMoves.copyOf()
        completedScores = iterScores
        if (bestScore >= MATE_THRESHOLD) break
      }

      // Safe variety: only pick among moves whose verified score is within 18 cp of bestScore
      // (and never when a forced mate is on the board).
      if (bestScore < MATE_THRESHOLD) {
        val nearBest = ArrayList<Int>(4)
        for (i in completedMoves.indices) {
          if (completedScores[i] >= bestScore - 18) {
            nearBest.add(completedMoves[i])
          }
        }
        if (nearBest.isNotEmpty()) {
          val picked = nearBest[random.nextInt(nearBest.size)]
          return toChessMove(picked, legalMoves)
        }
      }
      return toChessMove(bestMove, legalMoves)
    }

    /**
     * Hard (~1850+ Elo): iterative deepening up to depth 6 (up to depth 8 in endgames) with
     * transposition table, null-move pruning, late-move reductions, check extensions, and full
     * check-aware quiescence search within a 500ms budget. Always plays the true best move.
     */
    fun chooseHardMove(legalMoves: List<ChessMove>): ChessMove {
      val rootMoves = generateLegalRootMoves()
      if (rootMoves.isEmpty()) return legalMoves.first()

      val phase = computeGamePhase()
      val maxDepth = if (phase <= 6) 8 else 6
      maxNodes = 300_000L
      deadlineNanos = System.nanoTime() + 500_000_000L
      aborted = false

      var bestMove = rootMoves[0]
      var bestScore = -INF

      for (depth in 1..maxDepth) {
        orderRootMoves(rootMoves, bestMove)

        var iterBestMove = rootMoves[0]
        var iterBestScore = -INF
        var alpha = -INF
        val beta = INF

        for (i in rootMoves.indices) {
          val m = rootMoves[i]
          makeMove(m)
          val score: Int
          if (i == 0) {
            score = -negamax(depth - 1, -beta, -alpha, ply = 1, allowNull = true)
          } else {
            // Principal Variation Search (PVS) null-window probe
            var s = -negamax(depth - 1, -alpha - 1, -alpha, ply = 1, allowNull = true)
            if (!aborted && s > alpha && s < beta) {
              s = -negamax(depth - 1, -beta, -alpha, ply = 1, allowNull = true)
            }
            score = s
          }
          unmakeMove(m)
          if (aborted) break

          if (score > iterBestScore) {
            iterBestScore = score
            iterBestMove = m
            if (score > alpha) alpha = score
          }
        }

        if (aborted) {
          // If we aborted mid-iteration but already found a better move on the first moves,
          // keep the completed previous iteration's bestMove unless iterBestScore is a forced mate.
          if (iterBestScore >= MATE_THRESHOLD && iterBestScore > bestScore) {
            bestMove = iterBestMove
          }
          break
        }

        bestMove = iterBestMove
        bestScore = iterBestScore
        if (bestScore >= MATE_THRESHOLD) break
      }

      return toChessMove(bestMove, legalMoves)
    }

    private fun generateLegalRootMoves(): IntArray {
      val end = generatePseudoMoves(ply = 0, capturesOnly = false)
      val legal = IntArray(end)
      var count = 0
      for (i in 0 until end) {
        val m = moveBuf[i]
        val mover = sideToMove
        makeMove(m)
        val inCheck = isSquareAttacked(kingSq[mover], sideToMove)
        unmakeMove(m)
        if (!inCheck) {
          legal[count++] = m
        }
      }
      return legal.copyOf(count)
    }

    private fun orderRootMoves(moves: IntArray, pvMove: Int) {
      val scores = IntArray(moves.size) { i -> scoreMove(moves[i], pvMove, ply = 0) }
      // Simple insertion sort (root has <= 60 moves)
      for (i in 1 until moves.size) {
        val m = moves[i]
        val s = scores[i]
        var j = i - 1
        while (j >= 0 && scores[j] < s) {
          moves[j + 1] = moves[j]
          scores[j + 1] = scores[j]
          j--
        }
        moves[j + 1] = m
        scores[j + 1] = s
      }
    }

    private fun toChessMove(packed: Int, legalMoves: List<ChessMove>): ChessMove {
      val fromSq = ChessSquare.fromIndex(moveFrom(packed))
      val toSq = ChessSquare.fromIndex(moveTo(packed))
      val promo = when (movePromo(packed)) {
        QUEEN -> ChessPieceType.QUEEN
        ROOK -> ChessPieceType.ROOK
        BISHOP -> ChessPieceType.BISHOP
        KNIGHT -> ChessPieceType.KNIGHT
        else -> null
      }
      return legalMoves.firstOrNull {
        it.from == fromSq && it.to == toSq && it.promotion == promo
      } ?: legalMoves.first()
    }

    // ---- Core Alpha-Beta Negamax ----

    private fun checkLimits() {
      if ((nodes and 2047L) == 0L) {
        if (nodes >= maxNodes || System.nanoTime() >= deadlineNanos) {
          aborted = true
        }
      }
    }

    private fun isRepetition(): Boolean {
      if (halfMoveClock < 4) return false
      val start = max(0, historyLen - 1 - halfMoveClock)
      var i = historyLen - 3
      while (i >= start) {
        if (i < historyHashes.size && historyHashes[i] == hash) return true
        i -= 2
      }
      return false
    }

    private fun negamax(
      depth: Int,
      alphaInit: Int,
      betaInit: Int,
      ply: Int,
      allowNull: Boolean,
    ): Int {
      nodes++
      checkLimits()
      if (aborted) return 0

      if (ply > 0 && (halfMoveClock >= 100 || isRepetition())) {
        return 0
      }

      if (ply >= MAX_PLY - 1) {
        return evaluate()
      }

      val inCheck = isSquareAttacked(kingSq[sideToMove], sideToMove xor 1)
      // Check extension (capped by ply to avoid runaway check chains)
      val effectiveDepth = if (inCheck && ply < 16) depth + 1 else depth

      if (effectiveDepth <= 0) {
        return quiescence(alphaInit, betaInit, ply, qPly = 6)
      }

      var alpha = alphaInit
      val beta = betaInit

      // Mate distance pruning
      val mateAlpha = -MATE_SCORE + ply
      val mateBeta = MATE_SCORE - ply - 1
      if (alpha < mateAlpha) alpha = mateAlpha
      if (beta > mateBeta && alpha >= mateBeta) return mateBeta

      // Transposition table probe
      val ttIdx = (hash and TT_MASK.toLong()).toInt()
      var ttBestMove = NO_MOVE
      if (ttKey[ttIdx] == hash && ttFlag[ttIdx].toInt() != TT_EMPTY) {
        ttBestMove = ttMove[ttIdx]
        if (ttDepth[ttIdx].toInt() >= effectiveDepth) {
          var score = ttScore[ttIdx]
          if (score > MATE_THRESHOLD) score -= ply
          else if (score < -MATE_THRESHOLD) score += ply

          when (ttFlag[ttIdx].toInt()) {
            TT_EXACT -> return score
            TT_LOWER -> if (score >= beta) return score
            TT_UPPER -> if (score <= alpha) return score
          }
        }
      }

      // Null-Move Pruning
      if (allowNull && !inCheck && effectiveDepth >= 3 && hasNonPawnMaterial(sideToMove)) {
        val reduction = if (effectiveDepth >= 6) 3 else 2
        makeNullMove()
        val nullScore = -negamax(effectiveDepth - 1 - reduction, -beta, -beta + 1, ply + 1, allowNull = false)
        unmakeNullMove()
        if (aborted) return 0
        if (nullScore >= beta && nullScore < MATE_THRESHOLD) {
          return nullScore
        }
      }

      val base = ply * MOVE_STRIDE
      val end = generatePseudoMoves(ply, capturesOnly = false)
      for (i in base until end) {
        scoreBuf[i] = scoreMove(moveBuf[i], ttBestMove, ply)
      }

      var bestScore = -INF
      var bestMove = NO_MOVE
      var legalCount = 0
      val origAlpha = alpha

      for (i in base until end) {
        // Lazy selection sort: bring highest-scored remaining move to position i
        var bestIdx = i
        var bestOrderScore = scoreBuf[i]
        for (j in i + 1 until end) {
          if (scoreBuf[j] > bestOrderScore) {
            bestOrderScore = scoreBuf[j]
            bestIdx = j
          }
        }
        if (bestIdx != i) {
          val tmpM = moveBuf[i]
          moveBuf[i] = moveBuf[bestIdx]
          moveBuf[bestIdx] = tmpM
          val tmpS = scoreBuf[i]
          scoreBuf[i] = scoreBuf[bestIdx]
          scoreBuf[bestIdx] = tmpS
        }

        val move = moveBuf[i]
        val mover = sideToMove
        makeMove(move)
        if (isSquareAttacked(kingSq[mover], sideToMove)) {
          unmakeMove(move)
          continue
        }
        legalCount++

        val givesCheck = isSquareAttacked(kingSq[sideToMove], mover)
        val isQuiet = !isMoveCapture(move) && movePromo(move) == 0

        var score: Int
        if (legalCount == 1) {
          score = -negamax(effectiveDepth - 1, -beta, -alpha, ply + 1, allowNull = true)
        } else {
          // Late Move Reductions (LMR) for quiet non-checking late moves
          var reduction = 0
          if (effectiveDepth >= 3 && legalCount >= 4 && isQuiet && !inCheck && !givesCheck) {
            reduction = if (legalCount >= 10 && effectiveDepth >= 5) 2 else 1
          }

          score = -negamax(effectiveDepth - 1 - reduction, -alpha - 1, -alpha, ply + 1, allowNull = true)
          if (!aborted && reduction > 0 && score > alpha) {
            score = -negamax(effectiveDepth - 1, -alpha - 1, -alpha, ply + 1, allowNull = true)
          }
          if (!aborted && score > alpha && score < beta) {
            score = -negamax(effectiveDepth - 1, -beta, -alpha, ply + 1, allowNull = true)
          }
        }

        unmakeMove(move)
        if (aborted) return 0

        if (score > bestScore) {
          bestScore = score
          bestMove = move
          if (score > alpha) {
            alpha = score
            if (alpha >= beta) {
              if (isQuiet) {
                if (killer1[ply] != move) {
                  killer2[ply] = killer1[ply]
                  killer1[ply] = move
                }
                val hIdx = (moveFrom(move) shl 6) or moveTo(move)
                val bonus = effectiveDepth * effectiveDepth
                historyTable[mover][hIdx] = min(historyTable[mover][hIdx] + bonus, 50_000)
              }
              break
            }
          }
        }
      }

      if (legalCount == 0) {
        return if (inCheck) -MATE_SCORE + ply else 0
      }

      // Store in transposition table
      val flag = when {
        bestScore <= origAlpha -> TT_UPPER
        bestScore >= beta -> TT_LOWER
        else -> TT_EXACT
      }
      var storedScore = bestScore
      if (storedScore > MATE_THRESHOLD) storedScore += ply
      else if (storedScore < -MATE_THRESHOLD) storedScore -= ply

      if (ttFlag[ttIdx].toInt() == TT_EMPTY || ttDepth[ttIdx].toInt() <= effectiveDepth) {
        ttKey[ttIdx] = hash
        ttMove[ttIdx] = bestMove
        ttScore[ttIdx] = storedScore
        ttDepth[ttIdx] = effectiveDepth.toByte()
        ttFlag[ttIdx] = flag.toByte()
      }

      return bestScore
    }

    // ---- Check-Aware Quiescence Search ----

    private fun quiescence(
      alphaInit: Int,
      beta: Int,
      ply: Int,
      qPly: Int,
    ): Int {
      nodes++
      checkLimits()
      if (aborted) return 0

      if (ply >= MAX_PLY - 1) {
        return evaluate()
      }

      val inCheck = isSquareAttacked(kingSq[sideToMove], sideToMove xor 1)
      var alpha = alphaInit
      var bestScore = -INF
      var standPat = -INF

      if (!inCheck) {
        standPat = evaluate()
        if (standPat >= beta) return standPat
        if (standPat > alpha) alpha = standPat
        bestScore = standPat
        if (qPly <= 0) return standPat
      }

      val base = ply * MOVE_STRIDE
      val end = generatePseudoMoves(ply, capturesOnly = !inCheck)
      for (i in base until end) {
        scoreBuf[i] = scoreCaptureOrder(moveBuf[i])
      }

      var legalCount = 0
      for (i in base until end) {
        var bestIdx = i
        var bestOrder = scoreBuf[i]
        for (j in i + 1 until end) {
          if (scoreBuf[j] > bestOrder) {
            bestOrder = scoreBuf[j]
            bestIdx = j
          }
        }
        if (bestIdx != i) {
          val tmpM = moveBuf[i]
          moveBuf[i] = moveBuf[bestIdx]
          moveBuf[bestIdx] = tmpM
          val tmpS = scoreBuf[i]
          scoreBuf[i] = scoreBuf[bestIdx]
          scoreBuf[bestIdx] = tmpS
        }

        val move = moveBuf[i]

        // Delta pruning (when not in check and not a promotion)
        if (!inCheck && movePromo(move) == 0) {
          val capType = pieceType(moveCaptured(move))
          if (standPat + MG_VALUE[capType] + 200 < alpha) {
            continue
          }
        }

        val mover = sideToMove
        makeMove(move)
        if (isSquareAttacked(kingSq[mover], sideToMove)) {
          unmakeMove(move)
          continue
        }
        legalCount++

        val nextQPly = if (inCheck) qPly else qPly - 1
        val score = -quiescence(-beta, -alpha, ply + 1, nextQPly)
        unmakeMove(move)
        if (aborted) return 0

        if (score > bestScore) {
          bestScore = score
          if (score > alpha) {
            alpha = score
            if (alpha >= beta) return bestScore
          }
        }
      }

      if (inCheck && legalCount == 0) {
        return -MATE_SCORE + ply
      }

      return bestScore
    }

    // ---- Move Ordering ----

    private fun scoreMove(move: Int, ttBestMove: Int, ply: Int): Int {
      if (move == ttBestMove) return 2_000_000
      val promo = movePromo(move)
      if (isMoveCapture(move)) {
        val victimType = if (isMoveEp(move)) PAWN else pieceType(moveCaptured(move))
        val attackerType = pieceType(board[moveFrom(move)])
        return 1_000_000 + MG_VALUE[victimType] * 10 - MG_VALUE[attackerType] + MG_VALUE[promo]
      }
      if (promo != 0) {
        return 900_000 + MG_VALUE[promo]
      }
      if (move == killer1[ply]) return 800_000
      if (move == killer2[ply]) return 700_000
      if (isMoveCastleKs(move) || isMoveCastleQs(move)) return 600_000
      val hIdx = (moveFrom(move) shl 6) or moveTo(move)
      return historyTable[sideToMove][hIdx]
    }

    private fun scoreCaptureOrder(move: Int): Int {
      val promo = movePromo(move)
      if (isMoveCapture(move)) {
        val victimType = if (isMoveEp(move)) PAWN else pieceType(moveCaptured(move))
        val attackerType = pieceType(board[moveFrom(move)])
        return 100_000 + MG_VALUE[victimType] * 10 - MG_VALUE[attackerType] + MG_VALUE[promo]
      }
      return MG_VALUE[promo]
    }

    // ---- Tapered Evaluation Function ----

    private fun computeGamePhase(): Int {
      var phase = 0
      for (sq in 0 until 64) {
        val p = board[sq]
        if (p != EMPTY) {
          phase += PHASE_WEIGHT[pieceType(p)]
        }
      }
      return min(phase, 24)
    }

    private fun hasNonPawnMaterial(color: Int): Boolean {
      for (sq in 0 until 64) {
        val p = board[sq]
        if (p != EMPTY && pieceColor(p) == color) {
          val t = pieceType(p)
          if (t != PAWN && t != KING) return true
        }
      }
      return false
    }

    private fun evaluate(): Int {
      var mgWhite = 0
      var egWhite = 0
      var mgBlack = 0
      var egBlack = 0
      var phase = 0

      var whiteBishops = 0
      var blackBishops = 0
      var whiteMaterial = 0
      var blackMaterial = 0

      for (f in 0 until 8) {
        whitePawnCount[f] = 0
        blackPawnCount[f] = 0
        whitePawnMaxRow[f] = -1
        blackPawnMinRow[f] = 8
      }

      for (sq in 0 until 64) {
        val p = board[sq]
        if (p == EMPTY) continue
        val type = pieceType(p)
        val color = pieceColor(p)
        val row = sq ushr 3
        val col = sq and 7
        val pstSq = if (color == WHITE) sq else ((7 - row) shl 3) or col

        phase += PHASE_WEIGHT[type]

        var mg = MG_VALUE[type]
        var eg = EG_VALUE[type]
        when (type) {
          PAWN -> {
            mg += PAWN_MG_PST[pstSq]
            eg += PAWN_EG_PST[pstSq]
            if (color == WHITE) {
              whitePawnCount[col]++
              if (row > whitePawnMaxRow[col]) whitePawnMaxRow[col] = row
            } else {
              blackPawnCount[col]++
              if (row < blackPawnMinRow[col]) blackPawnMinRow[col] = row
            }
          }
          KNIGHT -> {
            mg += KNIGHT_MG_PST[pstSq]
            eg += KNIGHT_EG_PST[pstSq]
          }
          BISHOP -> {
            mg += BISHOP_MG_PST[pstSq]
            eg += BISHOP_EG_PST[pstSq]
            if (color == WHITE) whiteBishops++ else blackBishops++
          }
          ROOK -> {
            mg += ROOK_MG_PST[pstSq]
            eg += ROOK_EG_PST[pstSq]
          }
          QUEEN -> {
            mg += QUEEN_MG_PST[pstSq]
            eg += QUEEN_EG_PST[pstSq]
          }
          KING -> {
            mg += KING_MG_PST[pstSq]
            eg += KING_EG_PST[pstSq]
          }
        }

        if (color == WHITE) {
          mgWhite += mg
          egWhite += eg
          whiteMaterial += MG_VALUE[type]
        } else {
          mgBlack += mg
          egBlack += eg
          blackMaterial += MG_VALUE[type]
        }
      }

      // Bishop pair bonus
      if (whiteBishops >= 2) {
        mgWhite += 35
        egWhite += 45
      }
      if (blackBishops >= 2) {
        mgBlack += 35
        egBlack += 45
      }

      // Pawn structure: doubled & isolated pawns
      for (f in 0 until 8) {
        val wc = whitePawnCount[f]
        if (wc > 0) {
          if (wc > 1) {
            mgWhite -= 12 * (wc - 1)
            egWhite -= 20 * (wc - 1)
          }
          val leftW = if (f > 0) whitePawnCount[f - 1] else 0
          val rightW = if (f < 7) whitePawnCount[f + 1] else 0
          if (leftW == 0 && rightW == 0) {
            mgWhite -= 15
            egWhite -= 15
          }
        }

        val bc = blackPawnCount[f]
        if (bc > 0) {
          if (bc > 1) {
            mgBlack -= 12 * (bc - 1)
            egBlack -= 20 * (bc - 1)
          }
          val leftB = if (f > 0) blackPawnCount[f - 1] else 0
          val rightB = if (f < 7) blackPawnCount[f + 1] else 0
          if (leftB == 0 && rightB == 0) {
            mgBlack -= 15
            egBlack -= 15
          }
        }
      }

      // Passed pawns & Rook open/semi-open files
      for (sq in 0 until 64) {
        val p = board[sq]
        if (p == EMPTY) continue
        val type = pieceType(p)
        if (type != PAWN && type != ROOK) continue
        val color = pieceColor(p)
        val row = sq ushr 3
        val col = sq and 7

        if (type == PAWN) {
          if (color == WHITE) {
            var passed = true
            val minF = max(0, col - 1)
            val maxF = min(7, col + 1)
            for (f in minF..maxF) {
              if (blackPawnMinRow[f] < row) {
                passed = false
                break
              }
            }
            if (passed) {
              val advance = 7 - row
              mgWhite += PASSED_PAWN_MG[advance]
              egWhite += PASSED_PAWN_EG[advance]
            }
          } else {
            var passed = true
            val minF = max(0, col - 1)
            val maxF = min(7, col + 1)
            for (f in minF..maxF) {
              if (whitePawnMaxRow[f] > row) {
                passed = false
                break
              }
            }
            if (passed) {
              mgBlack += PASSED_PAWN_MG[row]
              egBlack += PASSED_PAWN_EG[row]
            }
          }
        } else {
          // ROOK on open / semi-open file
          if (color == WHITE) {
            if (whitePawnCount[col] == 0) {
              if (blackPawnCount[col] == 0) {
                mgWhite += 20
                egWhite += 14
              } else {
                mgWhite += 10
                egWhite += 8
              }
            }
          } else {
            if (blackPawnCount[col] == 0) {
              if (whitePawnCount[col] == 0) {
                mgBlack += 20
                egBlack += 14
              } else {
                mgBlack += 10
                egBlack += 8
              }
            }
          }
        }
      }

      // King pawn shield in middlegame
      val clampedPhase = min(phase, 24)
      if (clampedPhase >= 10) {
        val wk = kingSq[WHITE]
        if (wk >= 0 && (wk ushr 3) == 7 && ((wk and 7) <= 2 || (wk and 7) >= 5)) {
          val kc = wk and 7
          for (f in max(0, kc - 1)..min(7, kc + 1)) {
            if (board[(6 shl 3) or f] == WP) mgWhite += 12
            else if (board[(5 shl 3) or f] == WP) mgWhite += 6
          }
        }
        val bk = kingSq[BLACK]
        if (bk >= 0 && (bk ushr 3) == 0 && ((bk and 7) <= 2 || (bk and 7) >= 5)) {
          val kc = bk and 7
          for (f in max(0, kc - 1)..min(7, kc + 1)) {
            if (board[(1 shl 3) or f] == BP) mgBlack += 12
            else if (board[(2 shl 3) or f] == BP) mgBlack += 6
          }
        }
      }

      // Endgame mop-up evaluation: push lone/weakened enemy king to edge & bring king closer
      if (clampedPhase <= 6 && kingSq[WHITE] >= 0 && kingSq[BLACK] >= 0) {
        val matDiff = whiteMaterial - blackMaterial
        if (matDiff >= 300) {
          val wk = kingSq[WHITE]
          val bk = kingSq[BLACK]
          val dist = abs((wk ushr 3) - (bk ushr 3)) + abs((wk and 7) - (bk and 7))
          egWhite += CENTER_MANHATTAN[bk] * 12 + (14 - dist) * 5
        } else if (matDiff <= -300) {
          val wk = kingSq[WHITE]
          val bk = kingSq[BLACK]
          val dist = abs((wk ushr 3) - (bk ushr 3)) + abs((wk and 7) - (bk and 7))
          egBlack += CENTER_MANHATTAN[wk] * 12 + (14 - dist) * 5
        }
      }

      val mgDiff = mgWhite - mgBlack
      val egDiff = egWhite - egBlack
      val whiteScore = (mgDiff * clampedPhase + egDiff * (24 - clampedPhase)) / 24
      val perspectiveScore = if (sideToMove == WHITE) whiteScore else -whiteScore
      return perspectiveScore + 10 // Small tempo bonus
    }

    // ---- Make / Unmake Move ----

    private fun makeMove(move: Int) {
      val sp = undoSp++
      undoCastling[sp] = castling
      undoEp[sp] = epSquare
      undoHalfMove[sp] = halfMoveClock
      undoHash[sp] = hash

      val from = moveFrom(move)
      val to = moveTo(move)
      val moving = board[from]
      val mover = sideToMove
      val type = pieceType(moving)
      val captured = if (isMoveEp(move)) {
        val epVictimSq = ((from ushr 3) shl 3) or (to and 7)
        val v = board[epVictimSq]
        board[epVictimSq] = EMPTY
        hash = hash xor ZOBRIST_PIECE[v][epVictimSq]
        v
      } else {
        val v = board[to]
        if (v != EMPTY) hash = hash xor ZOBRIST_PIECE[v][to]
        v
      }
      undoCaptured[sp] = captured

      // Clear old ep hash & castling hash
      if (epSquare >= 0) hash = hash xor ZOBRIST_EP_FILE[epSquare and 7]
      hash = hash xor ZOBRIST_CASTLING[castling]

      // Move piece from -> to
      board[from] = EMPTY
      hash = hash xor ZOBRIST_PIECE[moving][from]

      val promo = movePromo(move)
      val placed = if (promo != 0) makePiece(mover, promo) else moving
      board[to] = placed
      hash = hash xor ZOBRIST_PIECE[placed][to]

      if (type == KING) {
        kingSq[mover] = to
      }

      // Castling rook move
      if (isMoveCastleKs(move)) {
        val row = from ushr 3
        val rFrom = (row shl 3) or 7
        val rTo = (row shl 3) or 5
        val rook = board[rFrom]
        board[rFrom] = EMPTY
        board[rTo] = rook
        hash = hash xor ZOBRIST_PIECE[rook][rFrom] xor ZOBRIST_PIECE[rook][rTo]
      } else if (isMoveCastleQs(move)) {
        val row = from ushr 3
        val rFrom = (row shl 3) or 0
        val rTo = (row shl 3) or 3
        val rook = board[rFrom]
        board[rFrom] = EMPTY
        board[rTo] = rook
        hash = hash xor ZOBRIST_PIECE[rook][rFrom] xor ZOBRIST_PIECE[rook][rTo]
      }

      // Update castling rights
      if (castling != 0) {
        if (type == KING) {
          castling = if (mover == WHITE) castling and (CASTLE_WK or CASTLE_WQ).inv()
          else castling and (CASTLE_BK or CASTLE_BQ).inv()
        }
        if (from == 63 || to == 63) castling = castling and CASTLE_WK.inv()
        if (from == 56 || to == 56) castling = castling and CASTLE_WQ.inv()
        if (from == 7 || to == 7) castling = castling and CASTLE_BK.inv()
        if (from == 0 || to == 0) castling = castling and CASTLE_BQ.inv()
      }
      hash = hash xor ZOBRIST_CASTLING[castling]

      // Update en passant square
      if (type == PAWN && abs((to ushr 3) - (from ushr 3)) == 2) {
        epSquare = (from + to) ushr 1
        hash = hash xor ZOBRIST_EP_FILE[epSquare and 7]
      } else {
        epSquare = -1
      }

      // Half-move clock
      halfMoveClock = if (type == PAWN || captured != EMPTY) 0 else halfMoveClock + 1

      // Flip side
      sideToMove = mover xor 1
      hash = hash xor ZOBRIST_SIDE

      if (historyLen < historyHashes.size) {
        historyHashes[historyLen] = hash
      }
      historyLen++
    }

    private fun unmakeMove(move: Int) {
      if (historyLen > 0) historyLen--
      val sp = --undoSp

      sideToMove = sideToMove xor 1
      val mover = sideToMove
      val from = moveFrom(move)
      val to = moveTo(move)
      val captured = undoCaptured[sp]

      val moving = if (movePromo(move) != 0) makePiece(mover, PAWN) else board[to]
      board[from] = moving
      if (pieceType(moving) == KING) {
        kingSq[mover] = from
      }

      if (isMoveEp(move)) {
        board[to] = EMPTY
        val epVictimSq = ((from ushr 3) shl 3) or (to and 7)
        board[epVictimSq] = captured
      } else {
        board[to] = captured
      }

      if (isMoveCastleKs(move)) {
        val row = from ushr 3
        val rFrom = (row shl 3) or 7
        val rTo = (row shl 3) or 5
        board[rFrom] = board[rTo]
        board[rTo] = EMPTY
      } else if (isMoveCastleQs(move)) {
        val row = from ushr 3
        val rFrom = (row shl 3) or 0
        val rTo = (row shl 3) or 3
        board[rFrom] = board[rTo]
        board[rTo] = EMPTY
      }

      castling = undoCastling[sp]
      epSquare = undoEp[sp]
      halfMoveClock = undoHalfMove[sp]
      hash = undoHash[sp]
    }

    private fun makeNullMove() {
      val sp = undoSp++
      undoCaptured[sp] = EMPTY
      undoCastling[sp] = castling
      undoEp[sp] = epSquare
      undoHalfMove[sp] = halfMoveClock
      undoHash[sp] = hash

      if (epSquare >= 0) {
        hash = hash xor ZOBRIST_EP_FILE[epSquare and 7]
        epSquare = -1
      }
      sideToMove = sideToMove xor 1
      hash = hash xor ZOBRIST_SIDE
      if (historyLen < historyHashes.size) {
        historyHashes[historyLen] = hash
      }
      historyLen++
    }

    private fun unmakeNullMove() {
      if (historyLen > 0) historyLen--
      val sp = --undoSp
      sideToMove = sideToMove xor 1
      castling = undoCastling[sp]
      epSquare = undoEp[sp]
      halfMoveClock = undoHalfMove[sp]
      hash = undoHash[sp]
    }

    // ---- Fast Attack Detection ----

    private fun isSquareAttacked(sq: Int, byColor: Int): Boolean {
      if (sq < 0) return false
      val row = sq ushr 3
      val col = sq and 7

      // 1. Pawn attacks
      val pawnRow = if (byColor == WHITE) row + 1 else row - 1
      if (pawnRow in 0..7) {
        val enemyPawn = makePiece(byColor, PAWN)
        if (col > 0 && board[(pawnRow shl 3) or (col - 1)] == enemyPawn) return true
        if (col < 7 && board[(pawnRow shl 3) or (col + 1)] == enemyPawn) return true
      }

      // 2. Knight attacks
      val enemyKnight = makePiece(byColor, KNIGHT)
      for (i in 0 until 8) {
        val r = row + KNIGHT_DR[i]
        val c = col + KNIGHT_DC[i]
        if (r in 0..7 && c in 0..7 && board[(r shl 3) or c] == enemyKnight) return true
      }

      // 3. King attacks
      val enemyKing = makePiece(byColor, KING)
      for (i in 0 until 8) {
        val r = row + KING_DR[i]
        val c = col + KING_DC[i]
        if (r in 0..7 && c in 0..7 && board[(r shl 3) or c] == enemyKing) return true
      }

      // 4. Diagonal sliders (Bishop / Queen)
      val enemyBishop = makePiece(byColor, BISHOP)
      val enemyQueen = makePiece(byColor, QUEEN)
      for (d in 0 until 4) {
        val dr = BISHOP_DR[d]
        val dc = BISHOP_DC[d]
        var r = row + dr
        var c = col + dc
        while (r in 0..7 && c in 0..7) {
          val p = board[(r shl 3) or c]
          if (p != EMPTY) {
            if (p == enemyBishop || p == enemyQueen) return true
            break
          }
          r += dr
          c += dc
        }
      }

      // 5. Orthogonal sliders (Rook / Queen)
      val enemyRook = makePiece(byColor, ROOK)
      for (d in 0 until 4) {
        val dr = ROOK_DR[d]
        val dc = ROOK_DC[d]
        var r = row + dr
        var c = col + dc
        while (r in 0..7 && c in 0..7) {
          val p = board[(r shl 3) or c]
          if (p != EMPTY) {
            if (p == enemyRook || p == enemyQueen) return true
            break
          }
          r += dr
          c += dc
        }
      }

      return false
    }

    // ---- Zero-Allocation Pseudo-Legal Move Generator ----

    private fun generatePseudoMoves(ply: Int, capturesOnly: Boolean): Int {
      var idx = ply * MOVE_STRIDE
      val side = sideToMove
      val enemy = side xor 1

      for (from in 0 until 64) {
        val p = board[from]
        if (p == EMPTY || pieceColor(p) != side) continue
        val type = pieceType(p)
        val row = from ushr 3
        val col = from and 7

        when (type) {
          PAWN -> {
            val dir = if (side == WHITE) -1 else 1
            val startRow = if (side == WHITE) 6 else 1
            val promoRow = if (side == WHITE) 0 else 7
            val oneRow = row + dir

            if (oneRow in 0..7) {
              val oneSq = (oneRow shl 3) or col
              if (board[oneSq] == EMPTY) {
                if (oneRow == promoRow) {
                  moveBuf[idx++] = packMove(from, oneSq, promo = QUEEN)
                  if (!capturesOnly) {
                    moveBuf[idx++] = packMove(from, oneSq, promo = KNIGHT)
                  }
                } else if (!capturesOnly) {
                  moveBuf[idx++] = packMove(from, oneSq)
                  if (row == startRow) {
                    val twoSq = ((row + 2 * dir) shl 3) or col
                    if (board[twoSq] == EMPTY) {
                      moveBuf[idx++] = packMove(from, twoSq)
                    }
                  }
                }
              }

              // Diagonal captures & en passant
              for (dc in -1..1 step 2) {
                val tc = col + dc
                if (tc !in 0..7) continue
                val targetSq = (oneRow shl 3) or tc
                val dest = board[targetSq]
                if (dest != EMPTY && pieceColor(dest) == enemy) {
                  if (oneRow == promoRow) {
                    moveBuf[idx++] = packMove(from, targetSq, promo = QUEEN, flags = FLAG_CAPTURE, captured = dest)
                    if (!capturesOnly) {
                      moveBuf[idx++] = packMove(from, targetSq, promo = KNIGHT, flags = FLAG_CAPTURE, captured = dest)
                    }
                  } else {
                    moveBuf[idx++] = packMove(from, targetSq, flags = FLAG_CAPTURE, captured = dest)
                  }
                } else if (targetSq == epSquare) {
                  val epVictimSq = (row shl 3) or tc
                  val epVictim = board[epVictimSq]
                  if (epVictim == makePiece(enemy, PAWN)) {
                    moveBuf[idx++] = packMove(
                      from = from,
                      to = targetSq,
                      flags = FLAG_CAPTURE or FLAG_EP,
                      captured = epVictim,
                    )
                  }
                }
              }
            }
          }

          KNIGHT -> {
            for (i in 0 until 8) {
              val r = row + KNIGHT_DR[i]
              val c = col + KNIGHT_DC[i]
              if (r !in 0..7 || c !in 0..7) continue
              val to = (r shl 3) or c
              val dest = board[to]
              if (dest == EMPTY) {
                if (!capturesOnly) moveBuf[idx++] = packMove(from, to)
              } else if (pieceColor(dest) == enemy) {
                moveBuf[idx++] = packMove(from, to, flags = FLAG_CAPTURE, captured = dest)
              }
            }
          }

          BISHOP -> {
            idx = generateSliders(from, row, col, enemy, BISHOP_DR, BISHOP_DC, 4, capturesOnly, idx)
          }

          ROOK -> {
            idx = generateSliders(from, row, col, enemy, ROOK_DR, ROOK_DC, 4, capturesOnly, idx)
          }

          QUEEN -> {
            idx = generateSliders(from, row, col, enemy, QUEEN_DR, QUEEN_DC, 8, capturesOnly, idx)
          }

          KING -> {
            for (i in 0 until 8) {
              val r = row + KING_DR[i]
              val c = col + KING_DC[i]
              if (r !in 0..7 || c !in 0..7) continue
              val to = (r shl 3) or c
              val dest = board[to]
              if (dest == EMPTY) {
                if (!capturesOnly) moveBuf[idx++] = packMove(from, to)
              } else if (pieceColor(dest) == enemy) {
                moveBuf[idx++] = packMove(from, to, flags = FLAG_CAPTURE, captured = dest)
              }
            }

            if (!capturesOnly) {
              val homeRow = if (side == WHITE) 7 else 0
              if (row == homeRow && col == 4 && !isSquareAttacked(from, enemy)) {
                val canKs = if (side == WHITE) (castling and CASTLE_WK) != 0 else (castling and CASTLE_BK) != 0
                if (canKs) {
                  val fSq = (homeRow shl 3) or 5
                  val gSq = (homeRow shl 3) or 6
                  val hSq = (homeRow shl 3) or 7
                  if (
                    board[hSq] == makePiece(side, ROOK) &&
                    board[fSq] == EMPTY &&
                    board[gSq] == EMPTY &&
                    !isSquareAttacked(fSq, enemy) &&
                    !isSquareAttacked(gSq, enemy)
                  ) {
                    moveBuf[idx++] = packMove(from, gSq, flags = FLAG_CASTLE_KS)
                  }
                }
                val canQs = if (side == WHITE) (castling and CASTLE_WQ) != 0 else (castling and CASTLE_BQ) != 0
                if (canQs) {
                  val aSq = (homeRow shl 3) or 0
                  val bSq = (homeRow shl 3) or 1
                  val cSq = (homeRow shl 3) or 2
                  val dSq = (homeRow shl 3) or 3
                  if (
                    board[aSq] == makePiece(side, ROOK) &&
                    board[bSq] == EMPTY &&
                    board[cSq] == EMPTY &&
                    board[dSq] == EMPTY &&
                    !isSquareAttacked(dSq, enemy) &&
                    !isSquareAttacked(cSq, enemy)
                  ) {
                    moveBuf[idx++] = packMove(from, cSq, flags = FLAG_CASTLE_QS)
                  }
                }
              }
            }
          }
        }
      }
      return idx
    }

    private fun generateSliders(
      from: Int,
      row: Int,
      col: Int,
      enemy: Int,
      drs: IntArray,
      dcs: IntArray,
      dirCount: Int,
      capturesOnly: Boolean,
      startIdx: Int,
    ): Int {
      var idx = startIdx
      for (d in 0 until dirCount) {
        val dr = drs[d]
        val dc = dcs[d]
        var r = row + dr
        var c = col + dc
        while (r in 0..7 && c in 0..7) {
          val to = (r shl 3) or c
          val dest = board[to]
          if (dest == EMPTY) {
            if (!capturesOnly) moveBuf[idx++] = packMove(from, to)
          } else {
            if (pieceColor(dest) == enemy) {
              moveBuf[idx++] = packMove(from, to, flags = FLAG_CAPTURE, captured = dest)
            }
            break
          }
          r += dr
          c += dc
        }
      }
      return idx
    }
  }

  /**
   * Lightweight replay helper to reconstruct Zobrist position hashes from [ChessGameState.moveHistory]
   * so the search accurately avoids threefold repetition when ahead and seeks it when behind.
   */
  private class SearchContextReplay(history: List<ChessMoveRecord>) {
    private val board = IntArray(64)
    private var side = WHITE
    private var castling = CASTLE_WK or CASTLE_WQ or CASTLE_BK or CASTLE_BQ
    private var epSquare = -1
    val hashes = LongArray(history.size + 1)

    init {
      val backRank = intArrayOf(ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK)
      for (c in 0 until 8) {
        board[c] = makePiece(BLACK, backRank[c])
        board[8 + c] = makePiece(BLACK, PAWN)
        board[48 + c] = makePiece(WHITE, PAWN)
        board[56 + c] = makePiece(WHITE, backRank[c])
      }
      hashes[0] = hashCurrent()

      for (i in history.indices) {
        applyRecord(history[i].move)
        hashes[i + 1] = hashCurrent()
      }
    }

    private fun applyRecord(move: ChessMove) {
      val from = move.from.index
      val to = move.to.index
      val moving = board[from]
      val type = pieceType(moving)
      val mover = side

      board[from] = EMPTY
      if (move.isEnPassant) {
        board[((from ushr 3) shl 3) or (to and 7)] = EMPTY
      }
      if (move.isCastlingKingSide) {
        val row = from ushr 3
        board[(row shl 3) or 5] = board[(row shl 3) or 7]
        board[(row shl 3) or 7] = EMPTY
      } else if (move.isCastlingQueenSide) {
        val row = from ushr 3
        board[(row shl 3) or 3] = board[(row shl 3) or 0]
        board[(row shl 3) or 0] = EMPTY
      }

      val promo = when (move.promotion) {
        ChessPieceType.QUEEN -> QUEEN
        ChessPieceType.ROOK -> ROOK
        ChessPieceType.BISHOP -> BISHOP
        ChessPieceType.KNIGHT -> KNIGHT
        else -> 0
      }
      board[to] = if (promo != 0) makePiece(mover, promo) else moving

      if (type == KING) {
        castling = if (mover == WHITE) castling and (CASTLE_WK or CASTLE_WQ).inv()
        else castling and (CASTLE_BK or CASTLE_BQ).inv()
      }
      if (from == 63 || to == 63) castling = castling and CASTLE_WK.inv()
      if (from == 56 || to == 56) castling = castling and CASTLE_WQ.inv()
      if (from == 7 || to == 7) castling = castling and CASTLE_BK.inv()
      if (from == 0 || to == 0) castling = castling and CASTLE_BQ.inv()

      epSquare = if (type == PAWN && abs((to ushr 3) - (from ushr 3)) == 2) {
        (from + to) ushr 1
      } else {
        -1
      }
      side = mover xor 1
    }

    private fun hashCurrent(): Long {
      var h = 0L
      for (sq in 0 until 64) {
        val p = board[sq]
        if (p != EMPTY) h = h xor ZOBRIST_PIECE[p][sq]
      }
      h = h xor ZOBRIST_CASTLING[castling]
      if (epSquare >= 0) h = h xor ZOBRIST_EP_FILE[epSquare and 7]
      if (side == BLACK) h = h xor ZOBRIST_SIDE
      return h
    }

    fun matches(otherBoard: IntArray, otherSide: Int, otherCastling: Int, otherEp: Int): Boolean {
      if (side != otherSide || castling != otherCastling || epSquare != otherEp) return false
      for (i in 0 until 64) {
        if (board[i] != otherBoard[i]) return false
      }
      return true
    }
  }
}
