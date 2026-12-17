package dev.knoir.toolbox.ui.tools

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessBotEngineTest {

  private fun sq(alg: String): ChessSquare = ChessSquare.fromAlgebraic(alg)!!

  private fun boardOf(vararg placements: Pair<String, ChessPiece>): List<ChessPiece?> {
    val board = MutableList<ChessPiece?>(64) { null }
    for ((alg, piece) in placements) {
      board[sq(alg).index] = piece
    }
    return board
  }

  private fun playMoves(vararg moves: Pair<String, String>): ChessGameState {
    var state = ChessEngine.initialState()
    for ((from, to) in moves) {
      val move = ChessEngine.legalMovesFrom(state, sq(from)).first { it.to == sq(to) }
      state = ChessEngine.applyMove(state, move)
    }
    return state
  }

  @Test
  fun mediumAndHard_alwaysCaptureHangingQueenAcrossSeeds() {
    // 1. e4 e5 2. Qh5 Nc6 3. Qxe5? -> White hung the Queen on e5 (Black's Nc6 can take it!)
    // Use a position outside the opening book (with d3/Nf6 etc. or direct board)
    val state = playMoves(
      "e2" to "e4", "e7" to "e5",
      "d1" to "h5", "b8" to "c6",
      "h5" to "e5", // Hanging queen on e5!
    )

    for (difficulty in listOf(BoardGameDifficulty.MEDIUM, BoardGameDifficulty.HARD)) {
      for (seed in 1..10) {
        val move = ChessEngine.chooseBotMove(state, difficulty, Random(seed))
        assertNotNull(move)
        assertEquals(
          "Expected $difficulty (seed=$seed) to capture hanging Queen on e5, got $move",
          sq("e5"),
          move!!.to,
        )
      }
    }
  }

  @Test
  fun mediumAndHard_alwaysCaptureHangingKnight() {
    // 1. e4 e5 2. Nf3 Nc6 3. Nxe5 -> White's knight is free on e5 for Nc6xe5
    val state = playMoves(
      "e2" to "e4", "e7" to "e5",
      "g1" to "f3", "b8" to "c6",
      "f3" to "e5",
    )

    for (difficulty in listOf(BoardGameDifficulty.MEDIUM, BoardGameDifficulty.HARD)) {
      for (seed in 1..5) {
        val move = ChessEngine.chooseBotMove(state, difficulty, Random(seed))
        assertNotNull(move)
        assertEquals(
          "Expected $difficulty (seed=$seed) to recapture free knight on e5, got $move",
          sq("e5"),
          move!!.to,
        )
      }
    }
  }

  @Test
  fun mediumAndHard_defendAgainstScholarsMateThreat() {
    // 1. e4 e5 2. Bc4 Nc6 3. Qh5 -> Threatens Qxf7#
    val state = playMoves(
      "e2" to "e4", "e7" to "e5",
      "f1" to "c4", "b8" to "c6",
      "d1" to "h5",
    )

    for (difficulty in listOf(BoardGameDifficulty.MEDIUM, BoardGameDifficulty.HARD)) {
      val move = ChessEngine.chooseBotMove(state, difficulty, Random(7))
      assertNotNull(move)
      val afterBlack = ChessEngine.applyMove(state, move!!)
      // Verify White cannot immediately play Qxf7#
      val whiteMates = ChessEngine.legalMoves(afterBlack).any { wm ->
        ChessEngine.applyMove(afterBlack, wm).status == ChessStatus.CHECKMATE
      }
      assertTrue(
        "$difficulty must defend against Scholar's Mate threat (played ${afterBlack.moveHistory.last().san})",
        !whiteMates,
      )
    }
  }

  @Test
  fun allDifficulties_findMateInOne() {
    // White to move: Ra8# is checkmate (Black king on g8 trapped behind f7/g7/h7 pawns)
    val board = boardOf(
      "g1" to ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
      "a1" to ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK),
      "g8" to ChessPiece(ChessColor.BLACK, ChessPieceType.KING),
      "f7" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN),
      "g7" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN),
      "h7" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN),
    )
    val state = ChessGameState(
      board = board,
      turn = ChessColor.WHITE,
      castlingRights = CastlingRights(false, false, false, false),
    )

    for (difficulty in BoardGameDifficulty.entries) {
      val move = ChessEngine.chooseBotMove(state, difficulty, Random(42))
      assertNotNull(move)
      val after = ChessEngine.applyMove(state, move!!)
      assertEquals(
        "$difficulty should deliver back-rank mate-in-1 (played ${after.moveHistory.last().san})",
        ChessStatus.CHECKMATE,
        after.status,
      )
    }
  }

  @Test
  fun mediumAndHard_findForcedMateInTwo() {
    // Classic forced Mate-in-2:
    // White: Kf6, Qg4; Black: Kh8, pawn h7 (not in check initially!)
    // 1. Qg7# is not legal? Wait: g4 -> g7 IS mate in 1!
    // Use true forced Mate-in-2 (no mate-in-1 available):
    // White: Kf6, Qd4; Black: Kh8, pawn g7 -> 1. Qd8+ Kh7 2. Qd3+? No.
    // White: Kf6, Qh3; Black: Kh8 -> 1. Qc8+ Kh7 2. Qh3#? No.
    // White: Kf6, Qa1; Black: Kh8 -> 1. Qa8+ Kh7 2. Qh1+ (not mate).
    // Paul Morphy / classic Mate-in-2:
    // White: Kb6, Ra1; Black: Ka8 -> 1. Kc7#? No.
    // White: Kh1, Qg6, Rf7; Black: Kh8, Rg8 -> 1. Qh6# (mate in 1).
    // Simple exact Mate-in-2:
    // White: Kf6, Qb1; Black: Kh8, pawn g7, pawn h7? No, 1. Qb8#? No, g7/h7 doesn't block b8 -> Qb8# is mate in 1!
    // White: Kf6, Qf2; Black: Kh8, pawn g6, pawn a2 ->
    // 1. Qh4+ Kg8 2. Qh8#? No, 1. Qh4+ Kg8 2. Qc4+?
    // Exact forced Mate-in-2 with unique solution:
    // White: Kg1, Qf6, Rd1; Black: Kg8, Rf8, pawns g7, h7 ->
    // Wait: 1. Qg7# is mate in 1.
    // White: Kg1, Qh5, Rf1; Black: Kh8, Rf8, pawns g7, h7 -> 1. Rxf8# is mate in 1.
    // White: Kf6, Qc2; Black: Kh8, pawn h7, pawn a2 ->
    // 1. Qc8# is mate in 1.
    // White: Kg6, Rc1; Black: Kh8, pawn h7? No, Rc8# is mate in 1.
    // White: Kf6, Qg5; Black: Kh8, pawn g7 -> 1. Qg7# is mate in 1.
    // White: Kf6, Qb4; Black: Kh8, Rook g8, pawn h7 ->
    // 1. Qf8! (threatens Qg7# and Qxg8#; if 1... Rxf8+ 2. exf8? no).
    // Classic 4-piece Mate-in-2:
    // White: Kh6, Qf3; Black: Kh8, pawn g7 (protected? No, 1. Qf8# is mate in 1).
    // Put Black Rook on f8 so 1. Qf8 is NOT mate in 1:
    // White: Kf6, Qd3; Black: Kh8, Rook g8, pawn h7 ->
    // 1. Qh3! (threatens Qxh7#; only Black moves: Rg7/Rg6/etc. -> wait Rg6+ delays).
    // Guaranteed Mate-in-2:
    // White: Ke1, Ra7, Rb1; Black: Kh8, pawns g7, h7 ->
    // 1. Rb8#? No, b8 is not mate (Kg8? No, a7 covers 7th rank -> 1. Rb8# IS mate in 1!).
    // Back-rank sacrifice Mate-in-2:
    // White: Kg1, Qd2, Re1; Black: Kg8, Rd8, pawns f7, g7, h7 ->
    // 1. Qxd8#? No, Re1-e8+! 1. Re8+ Rxe8 (forced!) 2. Qd8 Rxd8? No, White needs 2 rooks or Q+R:
    // White: Kg1, Re1, Re2; Black: Kg8, Rd8, pawns f7, g7, h7 ->
    // 1. Re8+ Rxe8 (forced!) 2. Rxe8# (CHECKMATE!).
    val board = boardOf(
      "g1" to ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
      "e1" to ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK),
      "e2" to ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK),
      "g8" to ChessPiece(ChessColor.BLACK, ChessPieceType.KING),
      "d8" to ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK),
      "f7" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN),
      "g7" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN),
      "h7" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN),
    )
    val state = ChessGameState(
      board = board,
      turn = ChessColor.WHITE,
      castlingRights = CastlingRights(false, false, false, false),
    )

    for (difficulty in listOf(BoardGameDifficulty.MEDIUM, BoardGameDifficulty.HARD)) {
      val m1 = ChessEngine.chooseBotMove(state, difficulty, Random(11))
      assertNotNull(m1)
      val afterW1 = ChessEngine.applyMove(state, m1!!)
      assertEquals(
        "$difficulty should play Re8+ to force mate in 2 (played ${afterW1.moveHistory.last().san})",
        sq("e8"),
        m1.to,
      )
      val blackReplies = ChessEngine.legalMoves(afterW1)
      assertEquals(1, blackReplies.size) // Only Rxe8 is legal
      val afterB1 = ChessEngine.applyMove(afterW1, blackReplies.first())
      val m2 = ChessEngine.chooseBotMove(afterB1, difficulty, Random(12))
      assertNotNull(m2)
      val afterW2 = ChessEngine.applyMove(afterB1, m2!!)
      assertEquals(ChessStatus.CHECKMATE, afterW2.status)
    }
  }

  @Test
  fun hard_convertsQueenEndgameToCheckmateWithoutRepetition() {
    val baseBoard = boardOf(
      "e1" to ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
      "d5" to ChessPiece(ChessColor.WHITE, ChessPieceType.QUEEN),
      "h8" to ChessPiece(ChessColor.BLACK, ChessPieceType.KING),
    )
    var endgame = ChessGameState(
      board = baseBoard,
      turn = ChessColor.WHITE,
      castlingRights = CastlingRights(false, false, false, false),
    )
    var movesPlayed = 0
    while (!endgame.isGameOver && movesPlayed < 40) {
      val diff = if (endgame.turn == ChessColor.WHITE) BoardGameDifficulty.HARD else BoardGameDifficulty.MEDIUM
      val move = ChessEngine.chooseBotMove(endgame, diff, Random(movesPlayed + 1))
      assertNotNull(move)
      endgame = ChessEngine.applyMove(endgame, move!!)
      movesPlayed++
    }
    assertEquals(
      "Hard should convert K+Q vs K to checkmate within 40 plies (ended with ${endgame.status})",
      ChessStatus.CHECKMATE,
      endgame.status,
    )
    assertEquals(ChessColor.WHITE, endgame.winner)
  }

  @Test
  fun hard_promotesPawnToQueenWhenThreatened() {
    // Black Rook on c7 threatens to capture the a7 pawn if White doesn't promote immediately!
    val board = boardOf(
      "e1" to ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
      "a7" to ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN),
      "c7" to ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK),
      "h8" to ChessPiece(ChessColor.BLACK, ChessPieceType.KING),
    )
    val state = ChessGameState(
      board = board,
      turn = ChessColor.WHITE,
      castlingRights = CastlingRights(false, false, false, false),
    )
    val move = ChessEngine.chooseBotMove(state, BoardGameDifficulty.HARD, Random(1))
    assertNotNull(move)
    assertEquals(sq("a8"), move!!.to)
    assertEquals(ChessPieceType.QUEEN, move.promotion)
  }

  @Test
  fun hard_doesNotHangQueenToPawn() {
    // White's Queen on d4 is attacked by Black's pawn on c5; White must move or capture safely, not leave Queen hanging
    val board = boardOf(
      "e1" to ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
      "d4" to ChessPiece(ChessColor.WHITE, ChessPieceType.QUEEN),
      "a2" to ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN),
      "e8" to ChessPiece(ChessColor.BLACK, ChessPieceType.KING),
      "c5" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN),
      "b6" to ChessPiece(ChessColor.BLACK, ChessPieceType.PAWN), // defends c5!
    )
    val state = ChessGameState(
      board = board,
      turn = ChessColor.WHITE,
      castlingRights = CastlingRights(false, false, false, false),
    )

    for (difficulty in listOf(BoardGameDifficulty.MEDIUM, BoardGameDifficulty.HARD)) {
      val move = ChessEngine.chooseBotMove(state, difficulty, Random(3))
      assertNotNull(move)
      assertEquals("Expected $difficulty to move the attacked Queen from d4", sq("d4"), move!!.from)
      assertNotEquals("Expected $difficulty not to trade Queen for protected pawn on c5", sq("c5"), move.to)
    }
  }

  @Test
  fun hard_beatsEasyInMiniMatch() {
    // Play 2 quick games: Hard (White) vs Easy (Black) and Easy (White) vs Hard (Black), max 80 plies each
    // Hard should either win or finish with a decisive material advantage in both games.
    var hardAdvantageGames = 0
    for (hardColor in listOf(ChessColor.WHITE, ChessColor.BLACK)) {
      var state = ChessEngine.initialState()
      val rng = Random(100 + hardColor.ordinal)
      var plies = 0
      while (!state.isGameOver && plies < 70) {
        val diff = if (state.turn == hardColor) BoardGameDifficulty.HARD else BoardGameDifficulty.EASY
        val move = ChessEngine.chooseBotMove(state, diff, rng)
        assertNotNull(move)
        state = ChessEngine.applyMove(state, move!!)
        plies++
      }
      val hardMaterialLead = if (hardColor == ChessColor.WHITE) state.materialBalance else -state.materialBalance
      if (state.winner == hardColor || hardMaterialLead >= 3) {
        hardAdvantageGames++
      }
    }
    assertEquals("Hard should dominate Easy in both colors", 2, hardAdvantageGames)
  }
}
