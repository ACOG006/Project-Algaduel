package algoduel.net;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the login and the move exchange, on real sockets of this computer (port 0 = any free port). */
class NetworkTest {

    private static final int WAIT_SECONDS = 10;

    /** Starts a host and returns the future of its guest. */
    private static CompletableFuture<GameHost.Guest> startHost(GameHost host) throws IOException {
        CompletableFuture<GameHost.Guest> guest = new CompletableFuture<>();
        host.start(0, guest::complete, reason -> guest.completeExceptionally(new IOException(reason)));
        return guest;
    }

    // ---------- the rules of the protocol ----------

    @Test
    void nicknamesAreChecked() {
        assertTrue(Protocol.validNick("Aidos_01"));
        assertTrue(Protocol.validNick("Қайрат"));
        assertTrue(Protocol.validNick("a"));
        assertTrue(Protocol.validNick("1234567890123456"));   // 16 = longest
        assertFalse(Protocol.validNick("12345678901234567")); // 17
        assertFalse(Protocol.validNick(""));
        assertFalse(Protocol.validNick("two words"));
        assertFalse(Protocol.validNick("a\nLOGIN x y"));
        assertFalse(Protocol.validNick(null));
    }

    @Test
    void pinsAreChecked() {
        assertTrue(Protocol.validPin("1234"));
        assertTrue(Protocol.validPin("1234567890123456"));
        assertFalse(Protocol.validPin("123"));
        assertFalse(Protocol.validPin("12345678901234567"));
        assertFalse(Protocol.validPin("12 34"));
        assertFalse(Protocol.validPin(null));
    }

    @Test
    void onlyMoveTextIsAccepted() {
        assertTrue(Protocol.validMove("e2e4"));
        assertTrue(Protocol.validMove("e7e8q"));
        assertTrue(Protocol.validMove("c3-d4"));
        assertTrue(Protocol.validMove("c3:e5:g7"));
        assertFalse(Protocol.validMove("e2"));
        assertFalse(Protocol.validMove("e2e4\nRESIGN"));
        assertFalse(Protocol.validMove("<script>"));
        assertFalse(Protocol.validMove(null));
    }

    @Test
    void timeIsBetweenZeroAndTwoHours() {
        assertTrue(Protocol.validSeconds(0));
        assertTrue(Protocol.validSeconds(7200));
        assertFalse(Protocol.validSeconds(-1));
        assertFalse(Protocol.validSeconds(7201));
    }

    @Test
    void guestReceivesTheTimeChosenByTheHost() throws Exception {
        for (int seconds : new int[] {0, 60, 600, 7200}) {
            GameHost host = new GameHost("chess", 0, "Host", "4321", seconds);
            CompletableFuture<GameHost.Guest> guestFuture = startHost(host);
            GameJoin.Joined joined = GameJoin.connect("127.0.0.1", host.port(), "Guest", "4321");
            GameHost.Guest guest = guestFuture.get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertEquals(seconds, joined.seconds());
            joined.session().close();
            guest.session().close();
        }
    }

    @Test
    void portsAreChecked() {
        assertTrue(Protocol.validPort(45045));
        assertTrue(Protocol.validPort(1024));
        assertTrue(Protocol.validPort(65535));
        assertFalse(Protocol.validPort(1023));
        assertFalse(Protocol.validPort(65536));
    }

    @Test
    void proofDependsOnNonceAndPin() {
        String proof = Protocol.proof("nonce1", "1234");
        assertEquals(proof, Protocol.proof("nonce1", "1234"));
        assertNotEquals(proof, Protocol.proof("nonce2", "1234"));
        assertNotEquals(proof, Protocol.proof("nonce1", "1235"));
        assertFalse(proof.contains("1234"));
        assertTrue(Protocol.sameProof(proof, proof));
        assertFalse(Protocol.sameProof(proof, "other"));
    }

    @Test
    void hostRefusesBadSettings() {
        assertThrows(IllegalArgumentException.class, () -> new GameHost("chess", 0, "bad nick", "1234", 300));
        assertThrows(IllegalArgumentException.class, () -> new GameHost("chess", 0, "Host", "1234", -1));
        assertThrows(IllegalArgumentException.class, () -> new GameHost("chess", 0, "Host", "1234", 7201));
        assertThrows(IllegalArgumentException.class, () -> new GameHost("chess", 0, "Host", "12", 300));
        assertThrows(IllegalArgumentException.class, () -> new GameHost("chess", 2, "Host", "1234", 300));
    }

    @Test
    void guestRefusesBadSettingsBeforeConnecting() {
        assertThrows(IllegalArgumentException.class, () -> GameJoin.connect("127.0.0.1", 45045, "bad nick", "1234"));
        assertThrows(IllegalArgumentException.class, () -> GameJoin.connect("127.0.0.1", 80, "Guest", "1234"));
        assertThrows(IllegalArgumentException.class, () -> GameJoin.connect(" ", 45045, "Guest", "1234"));
    }

    // ---------- login on real sockets ----------

    @Test
    void goodLoginConnectsAndSidesAreOpposite() throws Exception {
        GameHost host = new GameHost("checkers", 0, "Host", "4321", 300);
        CompletableFuture<GameHost.Guest> guestFuture = startHost(host);
        GameJoin.Joined joined = GameJoin.connect("127.0.0.1", host.port(), "Guest", "4321");
        GameHost.Guest guest = guestFuture.get(WAIT_SECONDS, TimeUnit.SECONDS);
        try {
            assertEquals("Guest", guest.nick());
            assertEquals("Host", joined.hostNick());
            assertEquals("checkers", joined.game());
            assertEquals(1, joined.mySide()); // the host plays white, so the guest plays black
        } finally {
            joined.session().close();
            guest.session().close();
        }
    }

    @Test
    void hostPlayingBlackGivesWhiteToGuest() throws Exception {
        GameHost host = new GameHost("chess", 1, "Host", "4321", 300);
        CompletableFuture<GameHost.Guest> guestFuture = startHost(host);
        GameJoin.Joined joined = GameJoin.connect("127.0.0.1", host.port(), "Guest", "4321");
        GameHost.Guest guest = guestFuture.get(WAIT_SECONDS, TimeUnit.SECONDS);
        try {
            assertEquals(0, joined.mySide());
        } finally {
            joined.session().close();
            guest.session().close();
        }
    }

    @Test
    void wrongPinIsRefusedAndHostKeepsWaitingForTheRightGuest() throws Exception {
        GameHost host = new GameHost("chess", 0, "Host", "4321", 300);
        CompletableFuture<GameHost.Guest> guestFuture = startHost(host);

        IOException refused = assertThrows(IOException.class,
                () -> GameJoin.connect("127.0.0.1", host.port(), "Intruder", "0000"));
        assertTrue(refused.getMessage().contains("refused"));
        assertFalse(guestFuture.isDone(), "a wrong PIN must not start the game");

        GameJoin.Joined joined = GameJoin.connect("127.0.0.1", host.port(), "Friend", "4321");
        GameHost.Guest guest = guestFuture.get(WAIT_SECONDS, TimeUnit.SECONDS);
        assertEquals("Friend", guest.nick());
        joined.session().close();
        guest.session().close();
    }

    @Test
    void cancelledHostCannotBeJoined() throws Exception {
        GameHost host = new GameHost("chess", 0, "Host", "4321", 300);
        startHost(host);
        int port = host.port();
        host.cancel();
        Thread.sleep(200);
        assertThrows(IOException.class, () -> GameJoin.connect("127.0.0.1", port, "Guest", "4321"));
    }

    @Test
    void usedPortGivesAnErrorAtOnce() throws Exception {
        GameHost first = new GameHost("chess", 0, "Host", "4321", 300);
        startHost(first);
        GameHost second = new GameHost("chess", 0, "Host2", "4321", 300);
        try {
            assertThrows(IOException.class, () -> second.start(first.port(), g -> { }, reason -> { }));
        } finally {
            first.cancel();
        }
    }

    // ---------- playing ----------

    @Test
    void messagesTravelBothWaysAndClosingIsReported() throws Exception {
        GameHost host = new GameHost("chess", 0, "Host", "4321", 300);
        CompletableFuture<GameHost.Guest> guestFuture = startHost(host);
        GameJoin.Joined joined = GameJoin.connect("127.0.0.1", host.port(), "Guest", "4321");
        GameHost.Guest guest = guestFuture.get(WAIT_SECONDS, TimeUnit.SECONDS);

        BlockingQueue<String> atHost = new LinkedBlockingQueue<>();
        BlockingQueue<String> atGuest = new LinkedBlockingQueue<>();
        CompletableFuture<Boolean> hostSawClose = new CompletableFuture<>();
        guest.session().listen(atHost::add, () -> hostSawClose.complete(true));
        joined.session().listen(atGuest::add, () -> { });

        guest.session().send("MOVE e2e4");
        joined.session().send("MOVE e7e5");
        assertEquals("MOVE e2e4", atGuest.poll(WAIT_SECONDS, TimeUnit.SECONDS));
        assertEquals("MOVE e7e5", atHost.poll(WAIT_SECONDS, TimeUnit.SECONDS));

        joined.session().close();
        assertTrue(hostSawClose.get(WAIT_SECONDS, TimeUnit.SECONDS));
        assertTrue(guest.session().isClosed());
    }
}
