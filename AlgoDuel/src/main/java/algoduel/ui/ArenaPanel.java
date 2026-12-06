package algoduel.ui;

import algoduel.bots.Level;
import algoduel.db.ResultRepository;
import algoduel.history.GameRecord;
import algoduel.history.HistoryStore;
import algoduel.i18n.I18n;
import algoduel.log.GameLogger;
import algoduel.tournament.CheckersArena;
import algoduel.tournament.ChessArena;
import algoduel.tournament.GameArena;
import algoduel.tournament.Standings;
import algoduel.tournament.TournamentRunner;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * "Bot Arena" tab: a tournament of one game (chess or checkers) where all four bot levels play each
 * other on several threads. Every finished game goes to the history file (and to the database, if
 * one is configured). The long work runs in a SwingWorker so the window stays responsive.
 *
 * The text in the output box is kept as a Supplier, so it is written again when the language changes.
 */
@SuppressWarnings("serial")
final class ArenaPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final Path HISTORY_FILE = Path.of("history", "games.txt");
    private static final double ARENA_TIME_FACTOR = 0.1; // bots think 10% of their normal time, so a tournament ends soon

    private final HistoryStore history = new HistoryStore(HISTORY_FILE);
    private final Optional<ResultRepository> database = ResultRepository.fromEnvironment();

    private final JComboBox<GameType> gameBox = Theme.style(new JComboBox<>(GameType.values()));
    private final JSpinner gamesSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 1000, 1));
    private final JSpinner threadsSpinner = new JSpinner(
            new SpinnerNumberModel(Runtime.getRuntime().availableProcessors(), 1, 64, 1));
    private final JLabel gameLabel = Theme.label("", Font.PLAIN, 13, Theme.TEXT);
    private final JLabel introLabel = Theme.label("", Font.PLAIN, 13, Theme.TEXT);
    private final JLabel threadsLabel = Theme.label("", Font.PLAIN, 13, Theme.TEXT);
    private final JLabel noteLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
    private final JButton tournamentButton = Theme.button("", true);
    private final JButton historyButton = Theme.button("", false);
    private final JTextArea output = new JTextArea();
    private final JProgressBar progress = new JProgressBar();
    private Supplier<String> view = this::startText;

    ArenaPanel() {
        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        top.setOpaque(false);
        top.add(gameLabel);
        top.add(gameBox);
        top.add(introLabel);
        top.add(gamesSpinner);
        top.add(threadsLabel);
        top.add(threadsSpinner);
        top.add(tournamentButton);
        top.add(historyButton);
        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.add(top, BorderLayout.CENTER);
        north.add(noteLabel, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        output.setEditable(false);
        output.setBackground(Theme.PANEL);
        output.setForeground(Theme.TEXT);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        output.setBorder(new EmptyBorder(12, 14, 12, 14));
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        add(scroll, BorderLayout.CENTER);

        progress.setStringPainted(true);
        progress.setForeground(Theme.GREEN_DARK);
        progress.setBackground(Theme.PANEL);
        add(progress, BorderLayout.SOUTH);

        tournamentButton.addActionListener(event -> runTournament());
        historyButton.addActionListener(event -> showHistory());
        I18n.addListener(this::refreshTexts);
        refreshTexts();
    }

    private void refreshTexts() {
        gameLabel.setText(I18n.t("arena.game"));
        introLabel.setText(I18n.t("arena.intro"));
        threadsLabel.setText(I18n.t("arena.threads"));
        noteLabel.setText(I18n.t("arena.note"));
        tournamentButton.setText(I18n.t("arena.run"));
        historyButton.setText(I18n.t("arena.history"));
        gameBox.repaint();
        output.setText(view.get());
        output.setCaretPosition(0);
    }

    private String startText() {
        return I18n.t("arena.start") + "\n" + I18n.t(database.isEmpty() ? "arena.db.off" : "arena.db.on") + "\n";
    }

    private void show(Supplier<String> newView) {
        view = newView;
        output.setText(view.get());
        output.setCaretPosition(0);
    }

    private void setBusy(boolean busy) {
        tournamentButton.setEnabled(!busy);
        historyButton.setEnabled(!busy);
        gameBox.setEnabled(!busy);
    }

    private static GameArena<?, ?> arenaOf(GameType type) {
        return switch (type) {
            case CHESS -> new ChessArena();
            case CHECKERS -> new CheckersArena();
        };
    }

    private void runTournament() {
        List<Level> levels = List.of(Level.values());
        int games = (Integer) gamesSpinner.getValue();
        int threads = (Integer) threadsSpinner.getValue();

        TournamentRunner runner = new TournamentRunner(arenaOf((GameType) gameBox.getSelectedItem()),
                threads, games, System.nanoTime(), ARENA_TIME_FACTOR);
        AtomicInteger finished = new AtomicInteger();
        progress.setMaximum(runner.totalGames(levels.size()));
        progress.setValue(0);
        setBusy(true);
        show(() -> I18n.t("arena.running", threads));

        // listener 1: progress bar
        runner.addListener(record -> {
            int count = finished.incrementAndGet();
            SwingUtilities.invokeLater(() -> progress.setValue(count));
        });
        // listener 2: history file
        runner.addListener(record -> {
            try {
                history.append(record);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });

        new SwingWorker<List<GameRecord>, Void>() {
            private long millis;

            @Override
            protected List<GameRecord> doInBackground() throws Exception {
                ResultRepository db = prepareDatabase();
                if (db != null) { // listener 3: database (only if configured)
                    runner.addListener(record -> {
                        try {
                            db.save(record);
                        } catch (SQLException e) {
                            throw new IllegalStateException(e);
                        }
                    });
                }
                long start = System.nanoTime();
                List<GameRecord> records = runner.run(levels);
                millis = (System.nanoTime() - start) / 1_000_000;
                return records;
            }

            @Override
            protected void done() {
                try {
                    List<GameRecord> records = get();
                    show(() -> standingsText(records, millis, threads));
                } catch (Exception e) {
                    String reason = String.valueOf(e.getMessage());
                    show(() -> I18n.t("arena.history.error", reason));
                }
                setBusy(false);
            }
        }.execute();
    }

    /** Creates the table if a database is configured. Returns null if there is none or it does not work. */
    private ResultRepository prepareDatabase() {
        if (database.isEmpty()) {
            return null;
        }
        try {
            database.get().createTableIfMissing();
            return database.get();
        } catch (SQLException e) {
            GameLogger.getInstance().log("Database not available: " + e.getMessage());
            return null;
        }
    }

    private static String levelName(String name) {
        return Level.parse(name).label();
    }

    private static String standingsText(List<GameRecord> records, long millis, int threads) {
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT, "%-14s %5s %5s %5s %8s%n",
                I18n.t("arena.col.bot"), I18n.t("arena.col.win"), I18n.t("arena.col.draw"),
                I18n.t("arena.col.loss"), I18n.t("arena.col.points")));
        for (Standings.Row row : Standings.from(records)) {
            text.append(String.format(Locale.ROOT, "%-14s %5d %5d %5d %8.1f%n",
                    levelName(row.bot()), row.wins(), row.draws(), row.losses(), row.points()));
        }
        text.append('\n').append(I18n.t("arena.done", records.size(), millis, threads)).append('\n');
        return text.toString();
    }

    private void showHistory() {
        try {
            List<GameRecord> all = history.readAll();
            show(() -> historyText(all));
        } catch (IOException | IllegalArgumentException e) {
            String reason = String.valueOf(e.getMessage());
            show(() -> I18n.t("arena.history.error", reason));
        }
    }

    private static String historyText(List<GameRecord> all) {
        StringBuilder text = new StringBuilder(I18n.t("arena.history.title", HISTORY_FILE, all.size())).append('\n');
        for (int i = Math.max(0, all.size() - 15); i < all.size(); i++) {
            GameRecord record = all.get(i);
            text.append(String.format(Locale.ROOT, "%s: %s - %s -> %s (%d)%n", record.game(),
                    levelName(record.white()), levelName(record.black()), record.result(), record.moves().size()));
        }
        return text.toString();
    }
}
