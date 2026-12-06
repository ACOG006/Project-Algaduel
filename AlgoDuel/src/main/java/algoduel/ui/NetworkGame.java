package algoduel.ui;

import algoduel.net.NetSession;

/**
 * A game played over the local network: which game, which side THIS computer plays
 * (0 = white, 1 = black), both nicknames, the time for each player in seconds (0 = no clock, chosen by the host),
 * and the open connection to the other player.
 */
record NetworkGame(GameType game, int localSide, String me, String opponent, int seconds, NetSession session) {
}
