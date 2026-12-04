# Project-Algaduel
# AlgoDuel - chess and checkers bot arena (Java desktop app)

Bots with different strength play chess and Russian checkers against each other in a multithreaded
tournament, or against you. Pure Java 21 + Swing window, no web server, no web page.
The whole app is in **three languages: Kazakh, Russian and English**.

## Run it in VS Code

1. Install JDK 21 and the **Extension Pack for Java** (it includes Maven and the test runner).
2. `File > Open Folder...` and choose this folder. Wait until the Java project is imported.
3. Open `src/main/java/algoduel/ui/AlgoDuelApp.java` (it opens the home menu) and press **Run** above `main`.
4. Run the tests from the **Testing** view (beaker icon), or in a terminal: `mvn test`.

Command line:

```
mvn package                      # build + test, creates target/algoduel.jar
java -jar target/algoduel.jar    # start the window
```

## What the app does

- **Languages**: buttons **ҚАЗ / РУС / ENG** (top right of the menu and of every game window). The whole app changes at once, without restart, and remembers your choice. All texts are in `src/main/resources/algoduel/messages_kk|ru|en.properties` (UTF-8).
- **Home menu**: two cards - **Chess** and **Checkers** (both playable) - a **Bot Arena** tab (tournament of the four bot levels on several threads, for the game you choose) and a **Local multiplayer** tab (see below).
- **Deep linking**: pressing a card builds a `DeepLink` and `GameLauncher` opens that game in its **own window**.
- **Three modes** in every game window: *Bot vs Player*, *Player vs Player*, *Bot vs Bot*.
- **Four bot levels**: Grandmaster, Master, Pro, Newbie (separate level for each side in Bot vs Bot).
- **Steps**: every move is written to the step list (chess "Ng1-f3", checkers "c3-d4" or "c3:e5:g7" for a capture); in Bot vs Bot you can choose how long each step stays visible, and pause.
- Clocks, resign, draw offer, last-move highlight, board flips when you play Black.
- **Checkers (Russian rules)**: capture is compulsory, men also capture backwards, flying kings, a multi-jump must be finished, a man that reaches the last row during a jump becomes a king and goes on as a king, a taken piece is removed only after the move ends (Turkish strike). Draw: 15 moves of each side with kings only, or the same position three times. A side with no moves loses. To play: click a piece (pieces that may move have a gold ring), click a dot; for a multi-jump click the landing squares one after another.

## Local multiplayer (two computers, login with a PIN)

Open the **Local multiplayer** tab on both computers. They must be in the same network.

1. **Host** (computer 1): choose the game, your colour and the **time control** (Blitz 5:00, Bullet 1:00, Rapid 10:00 or no clock), type a nickname and a PIN (4-16 characters), press **Start hosting**. The card shows the address(es) of this computer, for example `192.168.43.1 (wlan0)`.
2. **Guest** (computer 2): type that address, a nickname and **the same PIN**, press **Connect and log in**.
3. If the PIN is right, both computers open the game window at once. The guest plays the other colour, the board turns so your own side is at the bottom, only the player whose turn it is can click, and every move appears on both screens. **Resign** works; the clocks of both players run on both screens (the guest gets the host's time setting at login, and every move carries the mover's remaining time so the two screens stay in step; a player whose time ends loses on both computers); closing the window tells the other player that you left. A wrong PIN is refused and the host keeps waiting.

Which networks work: anything that gives both computers an IP address - the same Wi-Fi, the **hotspot** of a phone or of one computer, an Ethernet cable, or **Bluetooth tethering (PAN)**. For Bluetooth: pair the two devices, switch on "Bluetooth tethering / network access" on one of them, then use the address shown in the host card. Java has no built-in Bluetooth chat (RFCOMM), so Bluetooth is used as a network cable, not directly.

How it works (package `net`): `GameHost` is the local server (one `ServerSocket`, default port 45045, waits in a background thread), `GameJoin` is the guest, `NetSession` sends and receives lines, `Protocol` holds the message rules and checks. Messages: `MOVE <move> <secondsLeft>`, `RESIGN`, `FLAG` (my time is over). Login: the host sends a random one-time value (nonce) and the time setting; the guest answers with `SHA-256(nonce:PIN)`, so the **PIN is never sent** and an old answer cannot be reused. Every nickname, PIN, port and move text is validated; lines are limited to 200 characters; the host checks that each move from the other computer is **legal** and stops the game if it is not.

Limits: the traffic is **not encrypted** (use a trusted network); the firewall of the host must allow the port; both computers need this Java program (a phone cannot join); one network game at a time; no pause, new game or draw offer in a network game; the time is the same for both players, only the host can choose it, and there is no increment.

Deep link text (also accepted on the command line):

```
java -jar target/algoduel.jar algoduel://chess?mode=botvsbot&level=master
java -jar target/algoduel.jar checkers?mode=pvp
```

Modes: `botvsplayer`, `playervsplayer`, `botvsbot` (short: `bvp`, `pvp`, `bvb`). Levels: `grandmaster` (`gm`), `master`, `pro`, `newbie`. Links do not depend on the language.

## Project layout

| Package | Files |
|---|---|
| `chess` | `ChessGame` (full rules: castling, en passant, promotion, check, mate, draws), `Move`, `ChessBot` (alpha-beta search) |
| `checkers` | `CheckersGame` (Russian rules), `CheckersMove`, `CheckersBot` (alpha-beta search) |
| `bots` | `GameBot` (Strategy interface), `BotFactory` (Factory), `Level` |
| `engine`, `history`, `log` | `GameResult`, `GameRecord`, `HistoryStore` (games in a file), `GameLogger` (Singleton, `logs/algoduel.log`) |
| `tournament`, `db`, `bench` | `GameArena` (template for one game) + `ChessArena`, `CheckersArena`, `TournamentRunner` (thread pool), `Standings`, `ResultRepository` (optional JDBC), `Benchmark` |
| `net` | `Protocol` (rules and checks), `GameHost` (local server), `GameJoin`, `NetSession`, `LocalAddresses`, `LoginRefusedException` |
| `i18n` | `I18n` (Kazakh, Russian, English; live switching) |
| `ui` | `AlgoDuelApp` (main), `HomeFrame`, `GameCard`, `GameLauncher`, `DeepLink`, `LanguageBar`, `AbstractGamePanel` (modes, clocks, steps), `ChessPanel` + `ChessBoardView`, `CheckersPanel` + `CheckersBoardView`, `ArenaPanel`, `NetworkPanel` + `NetworkGame` (local multiplayer), `Theme` |

How the levels work (both games):

| Level | Chess | Checkers |
|---|---|---|
| Newbie | 1 move deep, 30% random moves, big noise | 1 move deep, 30% random moves |
| Pro | 1 move deep + capture search | 3 moves deep |
| Master | 3 moves deep (about 1 s) | up to 7 moves deep (about 1 s) |
| Grandmaster | deepens until 2 s are used | up to 16 moves deep (about 2 s) |

Tests (`mvn test`, 116 tests): `CheckersGameTest` (37 tests: start position, perft counts, compulsory and backward capture, multi-jump, Turkish strike, kings, draws), `ChessGameTest` (perft counts of the standard test positions, castling, en passant, promotion, mate, draws), `ChessBotTest`, `CheckersBotTest`, `I18nTest` (all three languages have the same keys and placeholders), `DeepLinkTest`, `HistoryStoreTest`, `TournamentRunnerTest`, `NetworkTest` (login with good and wrong PIN, the time setting reaching the guest, both colours, a stopped host, a used port, moves in both directions, close detection - on real sockets of your own computer).

## Patterns

- **Strategy** - `GameBot<G, M>` and its bots (`ChessBot`, `CheckersBot`).
- **Factory** - `BotFactory.chess(...)` / `BotFactory.checkers(...)`; a new bot is created for every game.
- **Singleton** - `GameLogger.getInstance()`.
- **Template Method** - `GameArena.play(...)` is the same for every game; `ChessArena` and `CheckersArena` only say how to start a game and how to read its result.
- **Inheritance / polymorphism** (also: `AbstractGamePanel` shows a network game with the same code as a bot game; only `playRemoteMove` is game specific) - the tournament calls `bot.chooseMove(...)` and does not know which game or bot it is; both game screens extend `AbstractGamePanel`.
- **Encapsulation** - `ChessGame` and `CheckersGame` keep all state private; they can only change through `play()`.

## Security and resources

- No API key or database password is in the code. The database is optional and is configured only
  with environment variables: `ALGODUEL_DB_URL`, `ALGODUEL_DB_USER`, `ALGODUEL_DB_PASSWORD`
  (you also need your database's JDBC driver jar on the classpath).
- All SQL in `ResultRepository` uses `PreparedStatement` with `?` placeholders.
- Files, JDBC connections, statements and the thread pool are closed with try-with-resources.

## Measurement for the report

Time benchmark (checkers tournament on 1 thread and on all cores):

```
mvn package -DskipTests
java -cp target/classes algoduel.bench.Benchmark 6
```

JDK Flight Recorder (take a screenshot of the opened file for the report):

```
java -XX:StartFlightRecording=filename=algoduel.jfr,settings=profile -cp target/classes algoduel.bench.Benchmark 6
```

Open `algoduel.jfr` in JDK Mission Control, or in VS Code with the "JFR" viewer extension
(look at *Method Profiling*, *Memory* and *Garbage Collection*).

Sample result from the development sandbox (2 cores, 12 games, levels Newbie / Pro / Master, bots think 5% of normal time):

| Threads | Time | Games per second |
|---|---|---|
| 1 | 2994 ms | 4.0 |
| 2 | 1610 ms | 7.5 |

Speed-up is 1.86x on 2 cores. The heap number printed by the benchmark changes a lot
between runs because it depends on when the garbage collector runs - use JFR for memory evidence.
Run it on your own machine and put your own numbers in the report.

Bot strength check (sandbox, 4 games each, colours alternate): checkers Master beat Newbie 4-0 and Grandmaster beat Pro 4-0.

## Ideas for the Live Check

- New lambda filter: count the capturing moves of a position with `game.legalMoves().stream().filter(CheckersMove::isCapture).count()`.
- New test: a boundary case in `CheckersGameTest` (copy a similar test, change the `position(...)` pieces).
- Variable trace: put a breakpoint in `CheckersGame.extendCapture` and watch `path` and `captured` grow during a multi-jump.
- New language text: add a key to the three `messages_*.properties` files; `I18nTest` fails if one language is missing it.
