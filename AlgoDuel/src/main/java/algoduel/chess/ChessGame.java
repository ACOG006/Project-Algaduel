package algoduel.chess;

import java.util.ArrayList;
import java.util.List;

/**
 * Chess rules engine: legal moves, castling, en passant, promotion, check, mate and draws.
 *
 * The board is an array of 64 numbers. 0 = empty, positive = white piece, negative = black piece.
 * The size of the number is the piece type: 1 pawn, 2 knight, 3 bishop, 4 rook, 5 queen, 6 king.
 * Square 0 is a1 and square 63 is h8 (see Move).
 *
 * All state is private. The outside world reads it with getters and changes it with play().
 */
public final class ChessGame {

    public static final int PAWN = 1, KNIGHT = 2, BISHOP = 3, ROOK = 4, QUEEN = 5, KING = 6;

    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    /** How the game stands. For CHECKMATE the side to move is the loser. */
    public enum Status { ONGOING, CHECKMATE, STALEMATE, DRAW_FIFTY_MOVES, DRAW_MATERIAL, DRAW_REPETITION }

    // direction tables: file step and rank step
    private static final int[] KNIGHT_DF = {1, 2, 2, 1, -1, -2, -2, -1};
    private static final int[] KNIGHT_DR = {2, 1, -1, -2, -2, -1, 1, 2};
    private static final int[] DIAG_DF = {1, 1, -1, -1};
    private static final int[] DIAG_DR = {1, -1, 1, -1};
    private static final int[] ORTH_DF = {1, -1, 0, 0};
    private static final int[] ORTH_DR = {0, 0, 1, -1};
    private static final int[] ALL_DF = {1, 1, -1, -1, 1, -1, 0, 0};
    private static final int[] ALL_DR = {1, -1, 1, -1, 0, 0, 1, -1};

    private final int[] board = new int[64];
    private boolean whiteToMove = true;
    private boolean whiteKingSide, whiteQueenSide, blackKingSide, blackQueenSide; // castling rights
    private int enPassantSquare = -1;   // square behind a pawn that just moved two steps, or -1
    private int halfmoveClock;          // moves since the last pawn move or capture
    private int fullmove = 1;
    private final List<String> history = new ArrayList<>(); // position keys, for threefold repetition

    // ------------------------------------------------------------------
    // Creating a game
    // ------------------------------------------------------------------

    private ChessGame() {
    }

    public static ChessGame start() {
        return fromFen(START_FEN);
    }

    /** Builds a position from a FEN text. Throws IllegalArgumentException for bad text. */
    public static ChessGame fromFen(String fen) {
        String[] parts = fen.trim().split("\\s+");
        if (parts.length < 4) {
            throw new IllegalArgumentException("FEN needs at least 4 parts: " + fen);
        }
        ChessGame game = new ChessGame();
        String[] ranks = parts[0].split("/");
        if (ranks.length != 8) {
            throw new IllegalArgumentException("FEN needs 8 ranks: " + fen);
        }
        for (int i = 0; i < 8; i++) {
            int rank = 7 - i;
            int file = 0;
            for (char c : ranks[i].toCharArray()) {
                if (Character.isDigit(c)) {
                    file += c - '0';
                } else {
                    int type = typeOf(Character.toLowerCase(c));
                    if (type == 0 || file > 7) {
                        throw new IllegalArgumentException("Bad FEN rank: " + ranks[i]);
                    }
                    game.board[rank * 8 + file] = Character.isUpperCase(c) ? type : -type;
                    file++;
                }
            }
            if (file != 8) {
                throw new IllegalArgumentException("Bad FEN rank: " + ranks[i]);
            }
        }
        if (!parts[1].equals("w") && !parts[1].equals("b")) {
            throw new IllegalArgumentException("FEN side to move must be w or b");
        }
        game.whiteToMove = parts[1].equals("w");
        game.whiteKingSide = parts[2].contains("K");
        game.whiteQueenSide = parts[2].contains("Q");
        game.blackKingSide = parts[2].contains("k");
        game.blackQueenSide = parts[2].contains("q");
        game.enPassantSquare = parts[3].equals("-") ? -1 : Move.square(parts[3]);
        if (parts.length > 4) {
            game.halfmoveClock = Integer.parseInt(parts[4]);
        }
        if (parts.length > 5) {
            game.fullmove = Integer.parseInt(parts[5]);
        }
        game.history.add(game.positionKey());
        return game;
    }

    private static int typeOf(char lowerCaseLetter) {
        return "pnbrqk".indexOf(lowerCaseLetter) + 1; // 0 means "not a piece letter"
    }

    /**
     * Independent copy for bots that try moves. The move history is NOT copied
     * (a copy is only used for searching), so repetition draws are only found in the real game.
     */
    public ChessGame copy() {
        ChessGame other = new ChessGame();
        System.arraycopy(board, 0, other.board, 0, 64);
        other.whiteToMove = whiteToMove;
        other.whiteKingSide = whiteKingSide;
        other.whiteQueenSide = whiteQueenSide;
        other.blackKingSide = blackKingSide;
        other.blackQueenSide = blackQueenSide;
        other.enPassantSquare = enPassantSquare;
        other.halfmoveClock = halfmoveClock;
        other.fullmove = fullmove;
        return other;
    }

    // ------------------------------------------------------------------
    // Reading the state
    // ------------------------------------------------------------------

    /** Piece on a square: 0 empty, positive white, negative black. */
    public int pieceAt(int square) {
        return board[square];
    }

    public boolean isWhiteToMove() {
        return whiteToMove;
    }

    public int getFullmove() {
        return fullmove;
    }

    /** True if the side to move is in check. */
    public boolean inCheck() {
        int king = kingSquare(whiteToMove);
        return king >= 0 && isAttacked(king, !whiteToMove);
    }

    public Status status() {
        if (legalMoves().isEmpty()) {
            return inCheck() ? Status.CHECKMATE : Status.STALEMATE;
        }
        if (halfmoveClock >= 100) {
            return Status.DRAW_FIFTY_MOVES;
        }
        if (insufficientMaterial()) {
            return Status.DRAW_MATERIAL;
        }
        String last = history.isEmpty() ? null : history.get(history.size() - 1);
        if (last != null && history.stream().filter(last::equals).count() >= 3) {
            return Status.DRAW_REPETITION;
        }
        return Status.ONGOING;
    }

    /** Only kings, or kings and one knight/bishop: nobody can mate. */
    private boolean insufficientMaterial() {
        int minors = 0;
        for (int piece : board) {
            int type = Math.abs(piece);
            if (type == PAWN || type == ROOK || type == QUEEN) {
                return false;
            }
            if (type == KNIGHT || type == BISHOP) {
                minors++;
            }
        }
        return minors <= 1;
    }

    // ------------------------------------------------------------------
    // Legal moves
    // ------------------------------------------------------------------

    /** All legal moves for the side to move. */
    public List<Move> legalMoves() {
        return keepLegal(pseudoLegalMoves());
    }

    /** Only the legal moves that take a piece or promote a pawn (bots use this to calm a search down). */
    public List<Move> legalCaptures() {
        List<Move> loud = new ArrayList<>();
        for (Move move : pseudoLegalMoves()) {
            if (isCapture(move)) {
                loud.add(move);
            }
        }
        return keepLegal(loud);
    }

    /** True if the move takes a piece (also en passant) or promotes a pawn. */
    public boolean isCapture(Move move) {
        boolean enPassant = Math.abs(board[move.from()]) == PAWN && move.to() == enPassantSquare
                && move.from() % 8 != move.to() % 8;
        return board[move.to()] != 0 || move.promotion() != 0 || enPassant;
    }

    /** Throws away every move that would leave our own king attacked. */
    private List<Move> keepLegal(List<Move> candidates) {
        boolean mover = whiteToMove;
        List<Move> legal = new ArrayList<>();
        for (Move move : candidates) {
            ChessGame next = copy();
            next.playQuick(move);
            int king = next.kingSquare(mover);
            if (king < 0 || !next.isAttacked(king, !mover)) { // our king must not be attacked afterwards
                legal.add(move);
            }
        }
        return legal;
    }

    /** Legal moves of the piece on one square (used to show the possible targets). */
    public List<Move> legalMovesFrom(int square) {
        List<Move> result = new ArrayList<>();
        for (Move move : legalMoves()) {
            if (move.from() == square) {
                result.add(move);
            }
        }
        return result;
    }

    /** Moves that follow the piece rules but may leave our own king in check. */
    private List<Move> pseudoLegalMoves() {
        List<Move> moves = new ArrayList<>(48);
        int side = whiteToMove ? 1 : -1;
        for (int square = 0; square < 64; square++) {
            int piece = board[square];
            if (piece * side <= 0) {
                continue; // empty or an enemy piece
            }
            switch (Math.abs(piece)) {
                case PAWN -> pawnMoves(moves, square, side);
                case KNIGHT -> stepMoves(moves, square, side, KNIGHT_DF, KNIGHT_DR);
                case BISHOP -> slideMoves(moves, square, side, DIAG_DF, DIAG_DR);
                case ROOK -> slideMoves(moves, square, side, ORTH_DF, ORTH_DR);
                case QUEEN -> slideMoves(moves, square, side, ALL_DF, ALL_DR);
                default -> {
                    stepMoves(moves, square, side, ALL_DF, ALL_DR);
                    castlingMoves(moves, side);
                }
            }
        }
        return moves;
    }

    private void pawnMoves(List<Move> moves, int square, int side) {
        int file = square % 8;
        int rank = square / 8;
        int startRank = side == 1 ? 1 : 6;

        int one = square + 8 * side;
        if (board[one] == 0) {
            addPawnMove(moves, square, one);
            if (rank == startRank && board[one + 8 * side] == 0) {
                moves.add(new Move(square, one + 8 * side)); // two steps from the start rank
            }
        }
        for (int df = -1; df <= 1; df += 2) {
            int newFile = file + df;
            if (newFile < 0 || newFile > 7) {
                continue;
            }
            int target = one - file + newFile; // the square diagonally in front
            if (board[target] * side < 0 || target == enPassantSquare) {
                addPawnMove(moves, square, target);
            }
        }
    }

    /** A pawn that reaches the last rank must become a queen, rook, bishop or knight. */
    private void addPawnMove(List<Move> moves, int from, int to) {
        int lastRank = to / 8;
        if (lastRank == 0 || lastRank == 7) {
            moves.add(new Move(from, to, QUEEN));
            moves.add(new Move(from, to, ROOK));
            moves.add(new Move(from, to, BISHOP));
            moves.add(new Move(from, to, KNIGHT));
        } else {
            moves.add(new Move(from, to));
        }
    }

    /** Knight and king: one jump per direction. */
    private void stepMoves(List<Move> moves, int square, int side, int[] dfs, int[] drs) {
        for (int d = 0; d < dfs.length; d++) {
            int file = square % 8 + dfs[d];
            int rank = square / 8 + drs[d];
            if (file < 0 || file > 7 || rank < 0 || rank > 7) {
                continue;
            }
            int target = rank * 8 + file;
            if (board[target] * side <= 0) { // empty or enemy
                moves.add(new Move(square, target));
            }
        }
    }

    /** Bishop, rook, queen: go on until the edge or a piece. */
    private void slideMoves(List<Move> moves, int square, int side, int[] dfs, int[] drs) {
        for (int d = 0; d < dfs.length; d++) {
            int file = square % 8 + dfs[d];
            int rank = square / 8 + drs[d];
            while (file >= 0 && file <= 7 && rank >= 0 && rank <= 7) {
                int target = rank * 8 + file;
                if (board[target] * side > 0) {
                    break; // own piece blocks
                }
                moves.add(new Move(square, target));
                if (board[target] != 0) {
                    break; // capture, cannot jump over it
                }
                file += dfs[d];
                rank += drs[d];
            }
        }
    }

    /** The king may not castle out of, through or (checked later) into check. */
    private void castlingMoves(List<Move> moves, int side) {
        boolean white = side == 1;
        boolean kingSide = white ? whiteKingSide : blackKingSide;
        boolean queenSide = white ? whiteQueenSide : blackQueenSide;
        int home = white ? 0 : 56; // a1 or a8
        if ((!kingSide && !queenSide) || board[home + 4] != side * KING) {
            return;
        }
        boolean enemyIsWhite = !white;
        if (kingSide && board[home + 7] == side * ROOK && board[home + 5] == 0 && board[home + 6] == 0
                && !isAttacked(home + 4, enemyIsWhite) && !isAttacked(home + 5, enemyIsWhite)) {
            moves.add(new Move(home + 4, home + 6));
        }
        if (queenSide && board[home] == side * ROOK && board[home + 1] == 0 && board[home + 2] == 0
                && board[home + 3] == 0
                && !isAttacked(home + 4, enemyIsWhite) && !isAttacked(home + 3, enemyIsWhite)) {
            moves.add(new Move(home + 4, home + 2));
        }
    }

    // ------------------------------------------------------------------
    // Attacks
    // ------------------------------------------------------------------

    private int kingSquare(boolean white) {
        int king = white ? KING : -KING;
        for (int square = 0; square < 64; square++) {
            if (board[square] == king) {
                return square;
            }
        }
        return -1;
    }

    /** Is this square attacked by a piece of the given colour? */
    private boolean isAttacked(int square, boolean byWhite) {
        int side = byWhite ? 1 : -1;
        int file = square % 8;
        int rank = square / 8;

        // pawns attack diagonally forward, so the attacker stands one rank "behind" the square
        int pawnRank = rank - side;
        if (pawnRank >= 0 && pawnRank < 8) {
            for (int df = -1; df <= 1; df += 2) {
                int f = file + df;
                if (f >= 0 && f <= 7 && board[pawnRank * 8 + f] == side * PAWN) {
                    return true;
                }
            }
        }
        if (jumpAttack(file, rank, KNIGHT_DF, KNIGHT_DR, side * KNIGHT)) {
            return true;
        }
        if (jumpAttack(file, rank, ALL_DF, ALL_DR, side * KING)) {
            return true;
        }
        return rayAttack(file, rank, DIAG_DF, DIAG_DR, side * BISHOP, side * QUEEN)
                || rayAttack(file, rank, ORTH_DF, ORTH_DR, side * ROOK, side * QUEEN);
    }

    private boolean jumpAttack(int file, int rank, int[] dfs, int[] drs, int piece) {
        for (int d = 0; d < dfs.length; d++) {
            int f = file + dfs[d];
            int r = rank + drs[d];
            if (f >= 0 && f <= 7 && r >= 0 && r <= 7 && board[r * 8 + f] == piece) {
                return true;
            }
        }
        return false;
    }

    private boolean rayAttack(int file, int rank, int[] dfs, int[] drs, int pieceA, int pieceB) {
        for (int d = 0; d < dfs.length; d++) {
            int f = file + dfs[d];
            int r = rank + drs[d];
            while (f >= 0 && f <= 7 && r >= 0 && r <= 7) {
                int piece = board[r * 8 + f];
                if (piece != 0) {
                    if (piece == pieceA || piece == pieceB) {
                        return true;
                    }
                    break; // the first piece on the ray blocks everything behind it
                }
                f += dfs[d];
                r += drs[d];
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Playing a move
    // ------------------------------------------------------------------

    /**
     * Plays a legal move and remembers the position (for the repetition rule).
     * @throws IllegalArgumentException if the move is not legal
     */
    public void play(Move move) {
        if (!legalMoves().contains(move)) {
            throw new IllegalArgumentException("Illegal move " + move);
        }
        playQuick(move);
        history.add(positionKey());
    }

    /**
     * Plays a move WITHOUT checking that it is legal and without keeping history.
     * Only for searching (bots) - normal code must use play().
     */
    public void playQuick(Move move) {
        int side = whiteToMove ? 1 : -1;
        int piece = board[move.from()];
        int type = Math.abs(piece);
        boolean capture = board[move.to()] != 0;
        boolean fileChanged = move.from() % 8 != move.to() % 8;

        if (type == PAWN && fileChanged && move.to() == enPassantSquare && !capture) {
            board[move.to() - 8 * side] = 0; // en passant: remove the pawn that moved two steps
            capture = true;
        }
        if (type == KING && Math.abs(move.to() - move.from()) == 2) {
            if (move.to() > move.from()) { // king side: the rook jumps from h to f
                board[move.from() + 1] = board[move.from() + 3];
                board[move.from() + 3] = 0;
            } else {                       // queen side: the rook jumps from a to d
                board[move.from() - 1] = board[move.from() - 4];
                board[move.from() - 4] = 0;
            }
        }

        board[move.to()] = move.promotion() != 0 ? side * move.promotion() : piece;
        board[move.from()] = 0;

        enPassantSquare = (type == PAWN && Math.abs(move.to() - move.from()) == 16)
                ? (move.from() + move.to()) / 2 : -1;
        updateCastlingRights(move.from(), move.to());
        halfmoveClock = (type == PAWN || capture) ? 0 : halfmoveClock + 1;
        if (!whiteToMove) {
            fullmove++;
        }
        whiteToMove = !whiteToMove;
    }

    /** Moving the king or a rook, or capturing a rook, removes castling rights. */
    private void updateCastlingRights(int from, int to) {
        if (from == 4 || to == 4) {
            whiteKingSide = false;
            whiteQueenSide = false;
        }
        if (from == 60 || to == 60) {
            blackKingSide = false;
            blackQueenSide = false;
        }
        if (from == 0 || to == 0) {
            whiteQueenSide = false;
        }
        if (from == 7 || to == 7) {
            whiteKingSide = false;
        }
        if (from == 56 || to == 56) {
            blackQueenSide = false;
        }
        if (from == 63 || to == 63) {
            blackKingSide = false;
        }
    }

    // ------------------------------------------------------------------
    // Text
    // ------------------------------------------------------------------

    /**
     * Move text for the move log, for example "Ng1-f3", "exd5" is written "e4xd5",
     * "O-O" for castling, "e7-e8=Q" for promotion, "+" for check and "#" for mate.
     * Call it BEFORE play(), because it looks at the position before the move.
     */
    public String notation(Move move) {
        int piece = board[move.from()];
        int type = Math.abs(piece);
        String text;
        if (type == KING && Math.abs(move.to() - move.from()) == 2) {
            text = move.to() > move.from() ? "O-O" : "O-O-O";
        } else {
            boolean capture = board[move.to()] != 0
                    || (type == PAWN && move.to() == enPassantSquare && move.from() % 8 != move.to() % 8);
            text = (type == PAWN ? "" : String.valueOf(" PNBRQK".charAt(type)))
                    + Move.squareName(move.from()) + (capture ? "x" : "-") + Move.squareName(move.to());
            if (move.promotion() != 0) {
                text += "=" + " PNBRQK".charAt(move.promotion());
            }
        }
        ChessGame next = copy();
        next.playQuick(move);
        if (next.inCheck()) {
            text += next.legalMoves().isEmpty() ? "#" : "+";
        }
        return text;
    }

    /** Everything that makes two positions "the same" for the repetition rule. */
    private String positionKey() {
        StringBuilder key = new StringBuilder(80);
        for (int piece : board) {
            key.append((char) ('a' + piece + 6)); // one letter per square
        }
        key.append(whiteToMove ? 'w' : 'b');
        key.append(whiteKingSide ? 'K' : '-').append(whiteQueenSide ? 'Q' : '-');
        key.append(blackKingSide ? 'k' : '-').append(blackQueenSide ? 'q' : '-');
        key.append(enPassantSquare);
        return key.toString();
    }
}
