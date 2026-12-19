package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.main.DEFAULT_HIDDEN_TOOLS
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamesEnginesTest {

  // ---- Tool & Category Registration ----

  @Test
  fun gamesCategoryAndTools_registeredVisibleAndSearchable() {
    assertEquals("Games", ToolCategory.GAMES.title)
    assertEquals(ToolCategory.GAMES, Tool.CHESS.category)
    assertEquals(ToolCategory.GAMES, Tool.CHECKERS.category)
    assertEquals(ToolCategory.GAMES, Tool.TIC_TAC_TOE.category)

    assertFalse(Tool.CHESS in DEFAULT_HIDDEN_TOOLS)
    assertFalse(Tool.CHECKERS in DEFAULT_HIDDEN_TOOLS)
    assertFalse(Tool.TIC_TAC_TOE in DEFAULT_HIDDEN_TOOLS)

    assertEquals(SearchCategoryFilter.GAMES, SearchEngine.categoryFilterForTool(Tool.CHESS))
    assertEquals(SearchCategoryFilter.GAMES, SearchEngine.categoryFilterForTool(Tool.CHECKERS))
    assertEquals(SearchCategoryFilter.GAMES, SearchEngine.categoryFilterForTool(Tool.TIC_TAC_TOE))

    val gameSearchResults = SearchEngine.search(
      query = "game",
      categoryFilter = SearchCategoryFilter.GAMES,
    )
    val foundTools = gameSearchResults.map { it.tool }.toSet()
    assertTrue(Tool.CHESS in foundTools)
    assertTrue(Tool.CHECKERS in foundTools)
    assertTrue(Tool.TIC_TAC_TOE in foundTools)
  }

  // ---- Chess Engine Tests ----

  @Test
  fun chess_initialPosition_hasTwentyLegalMoves() {
    val state = ChessEngine.initialState()
    assertEquals(ChessColor.WHITE, state.turn)
    assertEquals(ChessStatus.PLAYING, state.status)
    assertEquals(20, ChessEngine.legalMoves(state).size)
  }

  @Test
  fun chess_foolsMate_detectsCheckmateAndSan() {
    var state = ChessEngine.initialState()

    fun play(from: String, to: String) {
      val f = ChessSquare.fromAlgebraic(from)!!
      val t = ChessSquare.fromAlgebraic(to)!!
      val move = ChessEngine.legalMovesFrom(state, f).first { it.to == t }
      state = ChessEngine.applyMove(state, move)
    }

    play("f2", "f3")
    play("e7", "e5")
    play("g2", "g4")
    play("d8", "h4")

    assertEquals(ChessStatus.CHECKMATE, state.status)
    assertEquals(ChessColor.BLACK, state.winner)
    assertTrue(state.isGameOver)
    assertEquals("Qh4#", state.moveHistory.last().san)
    assertTrue(ChessEngine.legalMoves(state).isEmpty())
  }

  @Test
  fun chess_enPassant_capturesAdjacentPawnCorrectly() {
    var state = ChessEngine.initialState()

    fun play(from: String, to: String) {
      val f = ChessSquare.fromAlgebraic(from)!!
      val t = ChessSquare.fromAlgebraic(to)!!
      val move = ChessEngine.legalMovesFrom(state, f).first { it.to == t }
      state = ChessEngine.applyMove(state, move)
    }

    play("e2", "e4")
    play("a7", "a6")
    play("e4", "e5")
    play("d7", "d5")

    assertEquals(ChessSquare.fromAlgebraic("d6"), state.enPassantTarget)

    val epMove = ChessEngine.legalMovesFrom(state, ChessSquare.fromAlgebraic("e5")!!)
      .firstOrNull { it.to == ChessSquare.fromAlgebraic("d6") && it.isEnPassant }
    assertNotNull("Expected en passant capture e5xd6", epMove)

    state = ChessEngine.applyMove(state, epMove!!)
    assertNull("Captured Black pawn on d5 must be removed", state.pieceAt(ChessSquare.fromAlgebraic("d5")!!))
    assertEquals(
      ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN),
      state.pieceAt(ChessSquare.fromAlgebraic("d6")!!),
    )
    assertEquals(listOf(ChessPieceType.PAWN), state.capturedByWhite)
  }

  @Test
  fun chess_castling_allowedWhenClearAndBlockedThroughCheck() {
    val board = MutableList<ChessPiece?>(64) { null }
    board[ChessSquare.fromAlgebraic("e1")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.KING)
    board[ChessSquare.fromAlgebraic("h1")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK)
    board[ChessSquare.fromAlgebraic("a1")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK)
    board[ChessSquare.fromAlgebraic("e8")!!.index] = ChessPiece(ChessColor.BLACK, ChessPieceType.KING)

    val clearState = ChessGameState(board = board, turn = ChessColor.WHITE)
    val kingMoves = ChessEngine.legalMovesFrom(clearState, ChessSquare.fromAlgebraic("e1")!!)
    val ksCastle = kingMoves.firstOrNull { it.isCastlingKingSide }
    val qsCastle = kingMoves.firstOrNull { it.isCastlingQueenSide }
    assertNotNull(ksCastle)
    assertNotNull(qsCastle)

    val afterCastle = ChessEngine.applyMove(clearState, ksCastle!!)
    assertEquals(
      ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
      afterCastle.pieceAt(ChessSquare.fromAlgebraic("g1")!!),
    )
    assertEquals(
      ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK),
      afterCastle.pieceAt(ChessSquare.fromAlgebraic("f1")!!),
    )
    assertEquals("O-O", afterCastle.moveHistory.last().san)

    // Place a Black rook attacking f1 -> kingside castling must be illegal
    val blockedBoard = board.toMutableList()
    blockedBoard[ChessSquare.fromAlgebraic("f8")!!.index] = ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK)
    val blockedState = ChessGameState(board = blockedBoard, turn = ChessColor.WHITE)
    val blockedKingMoves = ChessEngine.legalMovesFrom(blockedState, ChessSquare.fromAlgebraic("e1")!!)
    assertNull(blockedKingMoves.firstOrNull { it.isCastlingKingSide })
    assertNotNull(blockedKingMoves.firstOrNull { it.isCastlingQueenSide })
  }

  @Test
  fun chess_pawnPromotion_generatesAllFourChoicesAndPromotes() {
    val board = MutableList<ChessPiece?>(64) { null }
    board[ChessSquare.fromAlgebraic("e1")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.KING)
    board[ChessSquare.fromAlgebraic("e8")!!.index] = ChessPiece(ChessColor.BLACK, ChessPieceType.KING)
    board[ChessSquare.fromAlgebraic("a7")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.PAWN)

    val state = ChessGameState(board = board, turn = ChessColor.WHITE)
    val promoMoves = ChessEngine.legalMovesFrom(state, ChessSquare.fromAlgebraic("a7")!!)
    assertEquals(4, promoMoves.size)
    assertEquals(ChessEngine.PROMOTION_CHOICES.toSet(), promoMoves.mapNotNull { it.promotion }.toSet())

    val queenPromo = promoMoves.first { it.promotion == ChessPieceType.QUEEN }
    val after = ChessEngine.applyMove(state, queenPromo)
    assertEquals(
      ChessPiece(ChessColor.WHITE, ChessPieceType.QUEEN),
      after.pieceAt(ChessSquare.fromAlgebraic("a8")!!),
    )
    assertEquals("a8=Q+", after.moveHistory.last().san)
  }

  @Test
  fun chess_stalemateAndInsufficientMaterial_detected() {
    // Classic stalemate: Black king on h8, White king on f7, White queen on g6, Black to move
    val staleBoard = MutableList<ChessPiece?>(64) { null }
    staleBoard[ChessSquare.fromAlgebraic("h8")!!.index] = ChessPiece(ChessColor.BLACK, ChessPieceType.KING)
    staleBoard[ChessSquare.fromAlgebraic("f7")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.KING)
    staleBoard[ChessSquare.fromAlgebraic("g5")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.QUEEN)
    val preStale = ChessGameState(board = staleBoard, turn = ChessColor.WHITE)
    val move = ChessEngine.legalMovesFrom(preStale, ChessSquare.fromAlgebraic("g5")!!)
      .first { it.to == ChessSquare.fromAlgebraic("g6") }
    val staleState = ChessEngine.applyMove(preStale, move)
    assertEquals(ChessStatus.STALEMATE, staleState.status)
    assertNull(staleState.winner)

    // Insufficient material: K+N vs K
    val insuffBoard = MutableList<ChessPiece?>(64) { null }
    insuffBoard[ChessSquare.fromAlgebraic("e1")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.KING)
    insuffBoard[ChessSquare.fromAlgebraic("e8")!!.index] = ChessPiece(ChessColor.BLACK, ChessPieceType.KING)
    insuffBoard[ChessSquare.fromAlgebraic("d4")!!.index] = ChessPiece(ChessColor.WHITE, ChessPieceType.KNIGHT)
    assertTrue(ChessEngine.isInsufficientMaterial(insuffBoard))
  }

  @Test
  fun chess_botReturnsLegalMovesAtAllDifficulties() {
    val state = ChessEngine.initialState()
    val legal = ChessEngine.legalMoves(state).toSet()
    for (diff in BoardGameDifficulty.entries) {
      val move = ChessEngine.chooseBotMove(state, diff, Random(42))
      assertNotNull(move)
      assertTrue("Bot move $move must be legal at $diff", move in legal)
    }
  }

  // ---- Checkers Engine Tests ----

  @Test
  fun checkers_initialPosition_hasTwelvePerSideAndSevenOpeningMoves() {
    val state = CheckersEngine.initialState()
    assertEquals(CheckersSide.DARK, state.turn)
    assertEquals(12, state.darkCount)
    assertEquals(12, state.lightCount)
    assertEquals(7, CheckersEngine.legalMoves(state).size)
    assertFalse(CheckersEngine.hasMandatoryJump(state))
  }

  @Test
  fun checkers_mandatoryMultiJumpChain_locksPieceUntilChainEnds() {
    val board = MutableList<CheckersPiece?>(64) { null }
    // Dark man at (5, 2) can jump Light at (4, 3) -> land (3, 4), then jump Light at (2, 5) -> land (1, 6)
    board[CheckersSquare(5, 2).index] = CheckersPiece(CheckersSide.DARK, isKing = false)
    board[CheckersSquare(5, 0).index] = CheckersPiece(CheckersSide.DARK, isKing = false) // quiet move available
    board[CheckersSquare(4, 3).index] = CheckersPiece(CheckersSide.LIGHT, isKing = false)
    board[CheckersSquare(2, 5).index] = CheckersPiece(CheckersSide.LIGHT, isKing = false)
    board[CheckersSquare(0, 1).index] = CheckersPiece(CheckersSide.LIGHT, isKing = false) // survivor so game continues

    val state = CheckersGameState(board = board, turn = CheckersSide.DARK)
    assertTrue(CheckersEngine.hasMandatoryJump(state))

    // Mandatory capture means only the jump from (5,2) is legal — quiet moves from (5,0) are forbidden
    val moves = CheckersEngine.legalMoves(state)
    assertEquals(1, moves.size)
    assertEquals(CheckersSquare(5, 2), moves.first().from)
    assertEquals(CheckersSquare(3, 4), moves.first().to)

    val afterFirstJump = CheckersEngine.applyMove(state, moves.first())
    assertEquals(CheckersSide.DARK, afterFirstJump.turn)
    assertEquals(CheckersSquare(3, 4), afterFirstJump.lockedJumpSquare)
    assertNull(afterFirstJump.pieceAt(4, 3))

    val secondMoves = CheckersEngine.legalMoves(afterFirstJump)
    assertEquals(1, secondMoves.size)
    assertEquals(CheckersSquare(1, 6), secondMoves.first().to)

    val afterSecondJump = CheckersEngine.applyMove(afterFirstJump, secondMoves.first())
    assertEquals(CheckersSide.LIGHT, afterSecondJump.turn)
    assertNull(afterSecondJump.lockedJumpSquare)
    assertNull(afterSecondJump.pieceAt(2, 5))
    assertEquals(1, afterSecondJump.lightCount)
  }

  @Test
  fun checkers_kingCrowning_endsTurnAndEnablesBackwardMovement() {
    val board = MutableList<CheckersPiece?>(64) { null }
    board[CheckersSquare(1, 2).index] = CheckersPiece(CheckersSide.DARK, isKing = false)
    board[CheckersSquare(6, 5).index] = CheckersPiece(CheckersSide.LIGHT, isKing = false)

    val state = CheckersGameState(board = board, turn = CheckersSide.DARK)
    val crownMove = CheckersEngine.legalMovesFrom(state, CheckersSquare(1, 2))
      .first { it.to == CheckersSquare(0, 1) }

    val afterCrown = CheckersEngine.applyMove(state, crownMove)
    assertEquals(CheckersPiece(CheckersSide.DARK, isKing = true), afterCrown.pieceAt(0, 1))
    assertEquals(CheckersSide.LIGHT, afterCrown.turn)

    // Light moves, then verify the newly crowned Dark king can move backward (downward to row 1)
    val lightMove = CheckersEngine.legalMoves(afterCrown).first()
    val backToDark = CheckersEngine.applyMove(afterCrown, lightMove)
    val kingMoves = CheckersEngine.legalMovesFrom(backToDark, CheckersSquare(0, 1))
    assertTrue(kingMoves.any { it.to == CheckersSquare(1, 0) || it.to == CheckersSquare(1, 2) })
  }

  @Test
  fun checkers_botReturnsLegalMovesAtAllDifficulties() {
    val state = CheckersEngine.initialState()
    val legal = CheckersEngine.legalMoves(state).toSet()
    for (diff in BoardGameDifficulty.entries) {
      val move = CheckersEngine.chooseBotMove(state, diff, Random(7))
      assertNotNull(move)
      assertTrue("Checkers bot move $move must be legal at $diff", move in legal)
    }
  }

  // ---- Tic-Tac-Toe Engine Tests ----

  @Test
  fun ticTacToe_classic_detectsWinAndDraw() {
    var state = TicTacToeEngine.initialState(TicTacToeVariant.CLASSIC)
    // X: 0, O: 3, X: 1, O: 4, X: 2 -> X wins top row
    for (move in listOf(0, 3, 1, 4, 2)) {
      state = TicTacToeEngine.applyMove(state, move)
    }
    assertEquals(TicTacToeStatus.WON, state.status)
    assertEquals(TicTacToeMark.X, state.winner)
    assertEquals(listOf(0, 1, 2), state.winningLine)

    // Classic draw sequence: X0 O1 X2 X4 O3 O6 X5 O8 X7
    var drawState = TicTacToeEngine.initialState(TicTacToeVariant.CLASSIC)
    for (move in listOf(0, 1, 2, 4, 3, 5, 7, 6, 8)) {
      drawState = TicTacToeEngine.applyMove(drawState, move)
    }
    assertEquals(TicTacToeStatus.DRAW, drawState.status)
    assertNull(drawState.winner)
  }

  @Test
  fun ticTacToe_infinityMode_vanishesOldestMarkOnFourthPlacement() {
    var state = TicTacToeEngine.initialState(TicTacToeVariant.INFINITY)
    // X: 0, O: 1, X: 2, O: 4, X: 8, O: 6 -> both have 3 marks, X's oldest is 0
    for (move in listOf(0, 1, 2, 4, 8, 6)) {
      state = TicTacToeEngine.applyMove(state, move)
    }
    assertEquals(TicTacToeStatus.PLAYING, state.status)
    assertEquals(TicTacToeMark.X, state.turn)
    assertEquals(0, state.nextToVanishIndex)

    // X plays 3 -> X's oldest mark at 0 vanishes! (X marks [2, 8, 3] is non-winning)
    val afterFourthX = TicTacToeEngine.applyMove(state, 3)
    assertNull("Oldest X mark at index 0 should have vanished", afterFourthX.board[0])
    assertEquals(TicTacToeMark.X, afterFourthX.board[3])
    assertEquals(listOf(2, 8, 3), afterFourthX.xOrder)
    assertEquals(1, afterFourthX.nextToVanishIndex) // Now O's oldest mark is at 1
  }

  @Test
  fun ticTacToe_hardBotClassic_isMathematicallyUnbeatable() {
    // Exhaustively test every possible human (X) play against Hard Bot (O)
    fun assertBotNeverLoses(state: TicTacToeGameState) {
      if (state.isGameOver) {
        assertFalse(
          "Hard Tic-Tac-Toe bot must never lose to X! Final board: ${state.board}",
          state.winner == TicTacToeMark.X,
        )
        return
      }
      if (state.turn == TicTacToeMark.X) {
        for (move in TicTacToeEngine.legalMoves(state)) {
          assertBotNeverLoses(TicTacToeEngine.applyMove(state, move))
        }
      } else {
        val botMove = TicTacToeEngine.chooseBotMove(state, BoardGameDifficulty.HARD, Random(1))
        assertNotNull(botMove)
        assertBotNeverLoses(TicTacToeEngine.applyMove(state, botMove!!))
      }
    }

    // Test distinct symmetrical openings: corner (0), edge (1), center (4)
    for (opening in listOf(0, 1, 4)) {
      val afterOpening = TicTacToeEngine.applyMove(
        TicTacToeEngine.initialState(TicTacToeVariant.CLASSIC),
        opening,
      )
      assertBotNeverLoses(afterOpening)
    }
  }

  @Test
  fun boardGameDifficulty_nextCyclesEasyMediumHard() {
    assertEquals(BoardGameDifficulty.MEDIUM, BoardGameDifficulty.EASY.next())
    assertEquals(BoardGameDifficulty.HARD, BoardGameDifficulty.MEDIUM.next())
    assertEquals(BoardGameDifficulty.EASY, BoardGameDifficulty.HARD.next())
  }
}
