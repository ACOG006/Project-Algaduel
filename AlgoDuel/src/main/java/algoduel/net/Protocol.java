package algoduel.net;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * The rules of the text protocol between the host and the guest (one line = one message).
 *
 *   host  -> guest : HELLO <nonce> <game> <guestSide> <hostNick> <seconds>   (seconds per player, 0 = no clock)
 *   guest -> host  : LOGIN <nick> <proof>        proof = SHA-256(nonce + ":" + pin)
 *   host  -> guest : OK            or   DENIED
 *   then both sides: MOVE <move> <secondsLeft> | RESIGN | FLAG   (FLAG: my time is over)
 *                    closing the connection means: I left the game
 *
 * The PIN itself is never sent, only the proof, and the nonce is new for every connection,
 * so an old proof cannot be used again. The traffic is NOT encrypted: use it on a trusted local network.
 */
public final class Protocol {

    public static final int DEFAULT_PORT = 45045;
    public static final int MAX_LINE = 200;           // longer lines are refused (a checkers move is under 100 characters)
    public static final int LOGIN_TIMEOUT_MS = 15_000;

    private static final Pattern NICK = Pattern.compile("[\\p{L}\\p{N}_-]{1,16}");
    private static final Pattern MOVE = Pattern.compile("[a-h1-8:\\-qrbn]{4,80}");

    private Protocol() {
    }

    public static boolean validNick(String nick) {
        return nick != null && NICK.matcher(nick).matches();
    }

    /** A PIN is 4 to 16 characters without spaces. */
    public static boolean validPin(String pin) {
        return pin != null && pin.length() >= 4 && pin.length() <= 16 && pin.chars().noneMatch(Character::isWhitespace);
    }

    /** Moves are written like "e2e4", "c3-d4" or "c3:e5:g7": only these characters are allowed. */
    public static boolean validMove(String move) {
        return move != null && MOVE.matcher(move).matches();
    }

    /** Time for each player: 0 (no clock) up to 2 hours. */
    public static boolean validSeconds(int seconds) {
        return seconds >= 0 && seconds <= 7200;
    }

    public static boolean validPort(int port) {
        return port >= 1024 && port <= 65535;
    }

    /** The proof that the guest knows the PIN. */
    public static String proof(String nonce, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((nonce + ":" + pin).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every Java installation", e);
        }
    }

    /** Compares two proofs in constant time, so the time does not tell how many characters were right. */
    public static boolean sameProof(String expected, String given) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }
}
