package dev.knoir.toolbox.ui.tools

import kotlin.math.abs
import kotlin.random.Random

/**
 * Side to move or piece color in Chess.
 */
enum class ChessColor(val displayName: String) {
  WHITE("White"),
  BLACK("Black");

  val opposite: ChessColor
    get() = if (this == WHITE) BLACK else WHITE
}

/**
 * Standard chess piece types with classic material values and SAN piece letters.
 */
enum class ChessPieceType(
  val displayName: String,
  val materialValue: Int,
  val centipawnValue: Int,
  val sanLetter: String,
) {
  PAWN("Pawn", 1, 100, ""),
  KNIGHT("Knight", 3, 320, "N"),
  BISHOP("Bishop", 3, 330, "B"),
  ROOK("Rook", 5, 500, "R"),
  QUEEN("Queen", 9, 900, "Q"),
  KING("King", 0, 20000, "K"),
}

data class ChessPiece(
  val color: ChessColor,
  val type: ChessPieceType,
)

/**
 * Zero-based board coordinate: [row] 0 is rank 8 (Black's back rank), [row] 7 is rank 1 (White's back rank);
 * [col] 0 is file 'a', [col] 7 is file 'h'.
 */
data class ChessSquare(
  val row: Int,
  val col: Int,
) {
  val index: Int get() = row * 8 + col

  fun isValid(): Boolean = row in 0..7 && col in 0..7

  fun toAlgebraic(): String = "${'a' + col}${8 - row}"

  companion object {
    fun fromIndex(index: Int): ChessSquare = ChessSquare(index / 8, index % 8)

    fun fromAlgebraic(notation: String): ChessSquare? {
      if (notation.length != 2) return null
      val col = notation[0].lowercaseChar() - 'a'
      val rank = notation[1] - '0'
      val row = 8 - rank
      return if (row in 0..7 && col in 0..7) ChessSquare(row, col) else null
    }
  }
}

data class CastlingRights(
  val whiteKingSide: Boolean = true,
  val whiteQueenSide: Boolean = true,
  val blackKingSide: Boolean = true,
  val blackQueenSide: Boolean = true,
)

data class ChessMove(
  val from: ChessSquare,
  val to: ChessSquare,
  val promotion: ChessPieceType? = null,
  val isEnPassant: Boolean = false,
  val isCastlingKingSide: Boolean = false,
  val isCastlingQueenSide: Boolean = false,
)

enum class ChessStatus {
  PLAYING,
  CHECK,
  CHECKMATE,
  STALEMATE,
  DRAW_INSUFFICIENT_MATERIAL,
  DRAW_FIFTY_MOVE,
  DRAW_REPETITION,
}

data class ChessMoveRecord(
  val move: ChessMove,
  val san: String,
  val movedPiece: ChessPiece,
  val capturedPiece: ChessPiece?,
)

data class ChessGameState(
  val board: List<ChessPiece?>,
  val turn: ChessColor = ChessColor.WHITE,
  val castlingRights: CastlingRights = CastlingRights(),
  val enPassantTarget: ChessSquare? = null,
  val halfMoveClock: Int = 0,
  val fullMoveNumber: Int = 1,
  val status: ChessStatus = ChessStatus.PLAYING,
  val winner: ChessColor? = null,
  val lastMove: ChessMove? = null,
  val moveHistory: List<ChessMoveRecord> = emptyList(),
  val capturedByWhite: List<ChessPieceType> = emptyList(),
  val capturedByBlack: List<ChessPieceType> = emptyList(),
  val positionCounts: Map<String, Int> = emptyMap(),
) {
  val isGameOver: Boolean
    get() = status != ChessStatus.PLAYING && status != ChessStatus.CHECK

  fun pieceAt(square: ChessSquare): ChessPiece? =
    if (square.isValid()) board[square.index] else null

  fun pieceAt(row: Int, col: Int): ChessPiece? =
    if (row in 0..7 && col in 0..7) board[row * 8 + col] else null

  /**
   * Positive when White leads in material, negative when Black leads.
   */
  val materialBalance: Int
    get() {
      var white = 0
      var black = 0
      for (piece in board) {
        if (piece != null) {
          if (piece.color == ChessColor.WHITE) white += piece.type.materialValue
          else black += piece.type.materialValue
        }
      }
      return white - black
    }
}

/**
 * Complete offline Chess rules engine and alpha-beta minimax AI.
 */
object ChessEngine {

  private val KNIGHT_OFFSETS = arrayOf(
    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
    1 to -2, 1 to 2, 2 to -1, 2 to 1,
  )

  private val KING_OFFSETS = arrayOf(
    -1 to -1, -1 to 0, -1 to 1,
    0 to -1, 0 to 1,
    1 to -1, 1 to 0, 1 to 1,
  )

  private val BISHOP_DIRECTIONS = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
  private val ROOK_DIRECTIONS = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
  private val QUEEN_DIRECTIONS = BISHOP_DIRECTIONS + ROOK_DIRECTIONS

  val PROMOTION_CHOICES = listOf(
    ChessPieceType.QUEEN,
    ChessPieceType.ROOK,
    ChessPieceType.BISHOP,
    ChessPieceType.KNIGHT,
  )

  /**
   * Creates the standard starting chess position.
   */
  fun initialState(): ChessGameState {
    val board = MutableList<ChessPiece?>(64) { null }
    val backRank = listOf(
      ChessPieceType.ROOK,
      ChessPieceType.KNIGHT,
      ChessPieceType.BISHOP,
      ChessPieceType.QUEEN,
      ChessPieceType.KING,
      ChessPieceType.BISHOP,
      ChessPieceType.KNIGHT,
      ChessPieceType.ROOK,
    )
    for (col in 0..7) {
      board[0 * 8 + col] = ChessPiece(ChessColor.BLACK, backRank[col])
      board[1 * 8 + col] = ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN)
      board[6 * 8 + col] = ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN)
      board[7 * 8 + col] = ChessPiece(ChessColor.WHITE, backRank[col])
    }
    val initial = ChessGameState(board = board)
    val key = positionKey(initial.board, initial.turn, initial.castlingRights, initial.enPassantTarget)
    return initial.copy(positionCounts = mapOf(key to 1))
  }

  /**
   * Generates a canonical position signature for threefold-repetition detection.
   */
  fun positionKey(
    board: List<ChessPiece?>,
    turn: ChessColor,
    castling: CastlingRights,
    enPassantTarget: ChessSquare?,
  ): String {
    val sb = StringBuilder(80)
    for (piece in board) {
      if (piece == null) {
        sb.append('.')
      } else {
        val c = when (piece.type) {
          ChessPieceType.PAWN -> 'P'
          ChessPieceType.KNIGHT -> 'N'
          ChessPieceType.BISHOP -> 'B'
          ChessPieceType.ROOK -> 'R'
          ChessPieceType.QUEEN -> 'Q'
          ChessPieceType.KING -> 'K'
        }
        sb.append(if (piece.color == ChessColor.WHITE) c else c.lowercaseChar())
      }
    }
    sb.append('|').append(if (turn == ChessColor.WHITE) 'w' else 'b')
    sb.append('|')
    if (castling.whiteKingSide) sb.append('K')
    if (castling.whiteQueenSide) sb.append('Q')
    if (castling.blackKingSide) sb.append('k')
    if (castling.blackQueenSide) sb.append('q')
    sb.append('|').append(enPassantTarget?.toAlgebraic() ?: "-")
    return sb.toString()
  }

  /**
   * Finds the square of [color]'s king, or `null` if absent.
   */
  fun findKing(board: List<ChessPiece?>, color: ChessColor): ChessSquare? {
    for (i in 0..63) {
      val piece = board[i]
      if (piece != null && piece.color == color && piece.type == ChessPieceType.KING) {
        return ChessSquare.fromIndex(i)
      }
    }
    return null
  }

  /**
   * Returns `true` if [target] is attacked by any piece of [byColor].
   */
  fun isSquareAttacked(
    board: List<ChessPiece?>,
    target: ChessSquare,
    byColor: ChessColor,
  ): Boolean {
    // 1. Pawn attacks
    val pawnSourceRow = if (byColor == ChessColor.WHITE) target.row + 1 else target.row - 1
    if (pawnSourceRow in 0..7) {
      for (dc in intArrayOf(-1, 1)) {
        val c = target.col + dc
        if (c in 0..7) {
          val p = board[pawnSourceRow * 8 + c]
          if (p != null && p.color == byColor && p.type == ChessPieceType.PAWN) return true
        }
      }
    }

    // 2. Knight attacks
    for ((dr, dc) in KNIGHT_OFFSETS) {
      val r = target.row + dr
      val c = target.col + dc
      if (r in 0..7 && c in 0..7) {
        val p = board[r * 8 + c]
        if (p != null && p.color == byColor && p.type == ChessPieceType.KNIGHT) return true
      }
    }

    // 3. King attacks
    for ((dr, dc) in KING_OFFSETS) {
      val r = target.row + dr
      val c = target.col + dc
      if (r in 0..7 && c in 0..7) {
        val p = board[r * 8 + c]
        if (p != null && p.color == byColor && p.type == ChessPieceType.KING) return true
      }
    }

    // 4. Diagonal sliders (Bishop / Queen)
    for ((dr, dc) in BISHOP_DIRECTIONS) {
      var r = target.row + dr
      var c = target.col + dc
      while (r in 0..7 && c in 0..7) {
        val p = board[r * 8 + c]
        if (p != null) {
          if (p.color == byColor && (p.type == ChessPieceType.BISHOP || p.type == ChessPieceType.QUEEN)) {
            return true
          }
          break
        }
        r += dr
        c += dc
      }
    }

    // 5. Orthogonal sliders (Rook / Queen)
    for ((dr, dc) in ROOK_DIRECTIONS) {
      var r = target.row + dr
      var c = target.col + dc
      while (r in 0..7 && c in 0..7) {
        val p = board[r * 8 + c]
        if (p != null) {
          if (p.color == byColor && (p.type == ChessPieceType.ROOK || p.type == ChessPieceType.QUEEN)) {
            return true
          }
          break
        }
        r += dr
        c += dc
      }
    }

    return false
  }

  /**
   * Returns `true` if [color]'s king is currently in check.
   */
  fun isKingInCheck(board: List<ChessPiece?>, color: ChessColor): Boolean {
    val kingSq = findKing(board, color) ?: return false
    return isSquareAttacked(board, kingSq, color.opposite)
  }

  /**
   * Returns all strictly legal moves for the side to move in [state].
   */
  fun legalMoves(state: ChessGameState): List<ChessMove> {
    if (state.isGameOver) return emptyList()
    return legalMovesForBoard(
      board = state.board,
      turn = state.turn,
      castlingRights = state.castlingRights,
      enPassantTarget = state.enPassantTarget,
    )
  }

  /**
   * Returns all legal moves originating from [square] in [state].
   */
  fun legalMovesFrom(state: ChessGameState, square: ChessSquare): List<ChessMove> {
    if (state.isGameOver) return emptyList()
    val piece = state.pieceAt(square) ?: return emptyList()
    if (piece.color != state.turn) return emptyList()
    val pseudo = ArrayList<ChessMove>(28)
    generatePseudoMovesForSquare(
      board = state.board,
      from = square,
      piece = piece,
      castlingRights = state.castlingRights,
      enPassantTarget = state.enPassantTarget,
      out = pseudo,
    )
    return pseudo.filter { move ->
      val nextBoard = applyMoveToBoard(state.board, move)
      !isKingInCheck(nextBoard, state.turn)
    }
  }

  private fun legalMovesForBoard(
    board: List<ChessPiece?>,
    turn: ChessColor,
    castlingRights: CastlingRights,
    enPassantTarget: ChessSquare?,
  ): List<ChessMove> {
    val pseudo = ArrayList<ChessMove>(48)
    for (i in 0..63) {
      val piece = board[i] ?: continue
      if (piece.color != turn) continue
      generatePseudoMovesForSquare(
        board = board,
        from = ChessSquare.fromIndex(i),
        piece = piece,
        castlingRights = castlingRights,
        enPassantTarget = enPassantTarget,
        out = pseudo,
      )
    }
    return pseudo.filter { move ->
      val nextBoard = applyMoveToBoard(board, move)
      !isKingInCheck(nextBoard, turn)
    }
  }

  private fun generatePseudoMovesForSquare(
    board: List<ChessPiece?>,
    from: ChessSquare,
    piece: ChessPiece,
    castlingRights: CastlingRights,
    enPassantTarget: ChessSquare?,
    out: MutableList<ChessMove>,
  ) {
    when (piece.type) {
      ChessPieceType.PAWN -> generatePawnMoves(board, from, piece.color, enPassantTarget, out)
      ChessPieceType.KNIGHT -> {
        for ((dr, dc) in KNIGHT_OFFSETS) {
          val r = from.row + dr
          val c = from.col + dc
          if (r in 0..7 && c in 0..7) {
            val dest = board[r * 8 + c]
            if (dest == null || dest.color != piece.color) {
              out.add(ChessMove(from, ChessSquare(r, c)))
            }
          }
        }
      }
      ChessPieceType.BISHOP -> generateSliderMoves(board, from, piece.color, BISHOP_DIRECTIONS, out)
      ChessPieceType.ROOK -> generateSliderMoves(board, from, piece.color, ROOK_DIRECTIONS, out)
      ChessPieceType.QUEEN -> generateSliderMoves(board, from, piece.color, QUEEN_DIRECTIONS, out)
      ChessPieceType.KING -> {
        for ((dr, dc) in KING_OFFSETS) {
          val r = from.row + dr
          val c = from.col + dc
          if (r in 0..7 && c in 0..7) {
            val dest = board[r * 8 + c]
            if (dest == null || dest.color != piece.color) {
              out.add(ChessMove(from, ChessSquare(r, c)))
            }
          }
        }
        generateCastlingMoves(board, from, piece.color, castlingRights, out)
      }
    }
  }

  private fun generatePawnMoves(
    board: List<ChessPiece?>,
    from: ChessSquare,
    color: ChessColor,
    enPassantTarget: ChessSquare?,
    out: MutableList<ChessMove>,
  ) {
    val dir = if (color == ChessColor.WHITE) -1 else 1
    val startRow = if (color == ChessColor.WHITE) 6 else 1
    val promoRow = if (color == ChessColor.WHITE) 0 else 7

    val oneRow = from.row + dir
    if (oneRow in 0..7 && board[oneRow * 8 + from.col] == null) {
      val target = ChessSquare(oneRow, from.col)
      if (oneRow == promoRow) {
        for (promo in PROMOTION_CHOICES) {
          out.add(ChessMove(from, target, promotion = promo))
        }
      } else {
        out.add(ChessMove(from, target))
        val twoRow = from.row + 2 * dir
        if (from.row == startRow && board[twoRow * 8 + from.col] == null) {
          out.add(ChessMove(from, ChessSquare(twoRow, from.col)))
        }
      }
    }

    // Diagonal captures and en passant
    for (dc in intArrayOf(-1, 1)) {
      val col = from.col + dc
      if (oneRow in 0..7 && col in 0..7) {
        val target = ChessSquare(oneRow, col)
        val destPiece = board[target.index]
        if (destPiece != null && destPiece.color != color) {
          if (oneRow == promoRow) {
            for (promo in PROMOTION_CHOICES) {
              out.add(ChessMove(from, target, promotion = promo))
            }
          } else {
            out.add(ChessMove(from, target))
          }
        } else if (enPassantTarget != null && enPassantTarget == target) {
          val epVictim = board[from.row * 8 + col]
          if (epVictim != null && epVictim.color != color && epVictim.type == ChessPieceType.PAWN) {
            out.add(ChessMove(from, target, isEnPassant = true))
          }
        }
      }
    }
  }

  private fun generateSliderMoves(
    board: List<ChessPiece?>,
    from: ChessSquare,
    color: ChessColor,
    directions: Array<Pair<Int, Int>>,
    out: MutableList<ChessMove>,
  ) {
    for ((dr, dc) in directions) {
      var r = from.row + dr
      var c = from.col + dc
      while (r in 0..7 && c in 0..7) {
        val dest = board[r * 8 + c]
        if (dest == null) {
          out.add(ChessMove(from, ChessSquare(r, c)))
        } else {
          if (dest.color != color) {
            out.add(ChessMove(from, ChessSquare(r, c)))
          }
          break
        }
        r += dr
        c += dc
      }
    }
  }

  private fun generateCastlingMoves(
    board: List<ChessPiece?>,
    from: ChessSquare,
    color: ChessColor,
    rights: CastlingRights,
    out: MutableList<ChessMove>,
  ) {
    val homeRow = if (color == ChessColor.WHITE) 7 else 0
    if (from.row != homeRow || from.col != 4) return
    val enemy = color.opposite
    if (isSquareAttacked(board, from, enemy)) return

    val canKingSide = if (color == ChessColor.WHITE) rights.whiteKingSide else rights.blackKingSide
    if (canKingSide) {
      val rook = board[homeRow * 8 + 7]
      if (
        rook != null && rook.color == color && rook.type == ChessPieceType.ROOK &&
        board[homeRow * 8 + 5] == null &&
        board[homeRow * 8 + 6] == null &&
        !isSquareAttacked(board, ChessSquare(homeRow, 5), enemy) &&
        !isSquareAttacked(board, ChessSquare(homeRow, 6), enemy)
      ) {
        out.add(ChessMove(from, ChessSquare(homeRow, 6), isCastlingKingSide = true))
      }
    }

    val canQueenSide = if (color == ChessColor.WHITE) rights.whiteQueenSide else rights.blackQueenSide
    if (canQueenSide) {
      val rook = board[homeRow * 8 + 0]
      if (
        rook != null && rook.color == color && rook.type == ChessPieceType.ROOK &&
        board[homeRow * 8 + 1] == null &&
        board[homeRow * 8 + 2] == null &&
        board[homeRow * 8 + 3] == null &&
        !isSquareAttacked(board, ChessSquare(homeRow, 3), enemy) &&
        !isSquareAttacked(board, ChessSquare(homeRow, 2), enemy)
      ) {
        out.add(ChessMove(from, ChessSquare(homeRow, 2), isCastlingQueenSide = true))
      }
    }
  }

  private fun applyMoveToBoard(board: List<ChessPiece?>, move: ChessMove): List<ChessPiece?> {
    val next = board.toMutableList()
    val moving = next[move.from.index] ?: return next
    next[move.from.index] = null

    if (move.isEnPassant) {
      next[move.from.row * 8 + move.to.col] = null
    }
    if (move.isCastlingKingSide) {
      val row = move.from.row
      next[row * 8 + 5] = next[row * 8 + 7]
      next[row * 8 + 7] = null
    } else if (move.isCastlingQueenSide) {
      val row = move.from.row
      next[row * 8 + 3] = next[row * 8 + 0]
      next[row * 8 + 0] = null
    }

    val placed = if (move.promotion != null) {
      ChessPiece(moving.color, move.promotion)
    } else {
      moving
    }
    next[move.to.index] = placed
    return next
  }

  private fun updateCastlingRights(
    rights: CastlingRights,
    movedPiece: ChessPiece,
    move: ChessMove,
  ): CastlingRights {
    var wk = rights.whiteKingSide
    var wq = rights.whiteQueenSide
    var bk = rights.blackKingSide
    var bq = rights.blackQueenSide

    if (movedPiece.type == ChessPieceType.KING) {
      if (movedPiece.color == ChessColor.WHITE) {
        wk = false
        wq = false
      } else {
        bk = false
        bq = false
      }
    }
    // Rook moved from or captured on its corner square
    if (move.from == ChessSquare(7, 7) || move.to == ChessSquare(7, 7)) wk = false
    if (move.from == ChessSquare(7, 0) || move.to == ChessSquare(7, 0)) wq = false
    if (move.from == ChessSquare(0, 7) || move.to == ChessSquare(0, 7)) bk = false
    if (move.from == ChessSquare(0, 0) || move.to == ChessSquare(0, 0)) bq = false

    return CastlingRights(wk, wq, bk, bq)
  }

  /**
   * Detects insufficient checkmating material (K vs K, K+B vs K, K+N vs K, K+B vs K+B same color).
   */
  fun isInsufficientMaterial(board: List<ChessPiece?>): Boolean {
    val minors = mutableListOf<Pair<ChessPiece, ChessSquare>>()
    for (i in 0..63) {
      val p = board[i] ?: continue
      when (p.type) {
        ChessPieceType.KING -> Unit
        ChessPieceType.PAWN, ChessPieceType.ROOK, ChessPieceType.QUEEN -> return false
        ChessPieceType.KNIGHT, ChessPieceType.BISHOP -> minors.add(p to ChessSquare.fromIndex(i))
      }
    }
    if (minors.size <= 1) return true
    if (minors.size == 2) {
      val (p1, sq1) = minors[0]
      val (p2, sq2) = minors[1]
      if (p1.type == ChessPieceType.BISHOP && p2.type == ChessPieceType.BISHOP) {
        val color1 = (sq1.row + sq1.col) % 2
        val color2 = (sq2.row + sq2.col) % 2
        if (color1 == color2) return true
      }
    }
    return false
  }

  /**
   * Applies a legal [move] to [state], updating castling rights, en passant, SAN log, captures, and end-game status.
   */
  fun applyMove(state: ChessGameState, move: ChessMove): ChessGameState {
    val moving = state.pieceAt(move.from) ?: return state
    if (moving.color != state.turn) return state

    val captured = if (move.isEnPassant) {
      state.pieceAt(move.from.row, move.to.col)
    } else {
      state.pieceAt(move.to)
    }

    // Compute SAN disambiguation before mutating board
    val preMoveLegal = legalMoves(state)
    val nextBoard = applyMoveToBoard(state.board, move)
    val nextTurn = state.turn.opposite
    val nextCastling = updateCastlingRights(state.castlingRights, moving, move)
    val nextEnPassant = if (
      moving.type == ChessPieceType.PAWN && abs(move.to.row - move.from.row) == 2
    ) {
      ChessSquare((move.from.row + move.to.row) / 2, move.from.col)
    } else {
      null
    }

    val nextHalfMove = if (moving.type == ChessPieceType.PAWN || captured != null) {
      0
    } else {
      state.halfMoveClock + 1
    }
    val nextFullMove = if (state.turn == ChessColor.BLACK) {
      state.fullMoveNumber + 1
    } else {
      state.fullMoveNumber
    }

    val key = positionKey(nextBoard, nextTurn, nextCastling, nextEnPassant)
    val nextCounts = state.positionCounts.toMutableMap().apply {
      this[key] = (this[key] ?: 0) + 1
    }

    val opponentInCheck = isKingInCheck(nextBoard, nextTurn)
    val opponentMoves = legalMovesForBoard(nextBoard, nextTurn, nextCastling, nextEnPassant)

    val (nextStatus, nextWinner) = when {
      opponentMoves.isEmpty() && opponentInCheck -> ChessStatus.CHECKMATE to state.turn
      opponentMoves.isEmpty() -> ChessStatus.STALEMATE to null
      isInsufficientMaterial(nextBoard) -> ChessStatus.DRAW_INSUFFICIENT_MATERIAL to null
      nextHalfMove >= 100 -> ChessStatus.DRAW_FIFTY_MOVE to null
      (nextCounts[key] ?: 0) >= 3 -> ChessStatus.DRAW_REPETITION to null
      opponentInCheck -> ChessStatus.CHECK to null
      else -> ChessStatus.PLAYING to null
    }

    val san = buildSan(
      move = move,
      moving = moving,
      captured = captured,
      allLegalMoves = preMoveLegal,
      boardBefore = state.board,
      resultingStatus = nextStatus,
    )

    val nextCapturedByWhite = if (captured != null && state.turn == ChessColor.WHITE) {
      (state.capturedByWhite + captured.type).sortedByDescending { it.materialValue }
    } else {
      state.capturedByWhite
    }
    val nextCapturedByBlack = if (captured != null && state.turn == ChessColor.BLACK) {
      (state.capturedByBlack + captured.type).sortedByDescending { it.materialValue }
    } else {
      state.capturedByBlack
    }

    val record = ChessMoveRecord(
      move = move,
      san = san,
      movedPiece = moving,
      capturedPiece = captured,
    )

    return ChessGameState(
      board = nextBoard,
      turn = nextTurn,
      castlingRights = nextCastling,
      enPassantTarget = nextEnPassant,
      halfMoveClock = nextHalfMove,
      fullMoveNumber = nextFullMove,
      status = nextStatus,
      winner = nextWinner,
      lastMove = move,
      moveHistory = state.moveHistory + record,
      capturedByWhite = nextCapturedByWhite,
      capturedByBlack = nextCapturedByBlack,
      positionCounts = nextCounts,
    )
  }

  private fun buildSan(
    move: ChessMove,
    moving: ChessPiece,
    captured: ChessPiece?,
    allLegalMoves: List<ChessMove>,
    boardBefore: List<ChessPiece?>,
    resultingStatus: ChessStatus,
  ): String {
    val suffix = when (resultingStatus) {
      ChessStatus.CHECKMATE -> "#"
      ChessStatus.CHECK -> "+"
      else -> ""
    }
    if (move.isCastlingKingSide) return "O-O$suffix"
    if (move.isCastlingQueenSide) return "O-O-O$suffix"

    val sb = StringBuilder()
    if (moving.type == ChessPieceType.PAWN) {
      if (captured != null) {
        sb.append('a' + move.from.col)
        sb.append('x')
      }
      sb.append(move.to.toAlgebraic())
      if (move.promotion != null) {
        sb.append('=').append(move.promotion.sanLetter)
      }
    } else {
      sb.append(moving.type.sanLetter)
      val ambiguous = allLegalMoves.filter { other ->
        other.from != move.from &&
          other.to == move.to &&
          boardBefore[other.from.index]?.type == moving.type
      }
      if (ambiguous.isNotEmpty()) {
        val sameFile = ambiguous.any { it.from.col == move.from.col }
        val sameRank = ambiguous.any { it.from.row == move.from.row }
        if (!sameFile) {
          sb.append('a' + move.from.col)
        } else if (!sameRank) {
          sb.append(8 - move.from.row)
        } else {
          sb.append(move.from.toAlgebraic())
        }
      }
      if (captured != null) sb.append('x')
      sb.append(move.to.toAlgebraic())
    }
    sb.append(suffix)
    return sb.toString()
  }

  // ---- Offline Alpha-Beta Chess Bot ----

  /**
   * Picks a legal move for the active side at the requested [difficulty].
   */
  fun chooseBotMove(
    state: ChessGameState,
    difficulty: BoardGameDifficulty,
    random: Random = Random.Default,
  ): ChessMove? = ChessBotEngine.chooseBotMove(state, difficulty, random)
}
