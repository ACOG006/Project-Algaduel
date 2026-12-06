package algoduel.ui;

import algoduel.i18n.I18n;
import algoduel.net.GameHost;
import algoduel.net.GameJoin;
import algoduel.net.LocalAddresses;
import algoduel.net.LoginRefusedException;
import algoduel.net.Protocol;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * "Local network" tab: play with a person on another computer in the same network
 * (Wi-Fi, phone hotspot, cable, Bluetooth tethering).
 *
 * One person HOSTS: chooses the game and colour, a nickname and a PIN, and tells the other person
 * the address shown here. The other person JOINS: types the address, a nickname and the same PIN.
 * When the login is accepted, both computers open the game window.
 *
 * Waiting and connecting run in background threads; every result comes back to the Swing thread.
 * The status lines are Suppliers, so they are written again when the language changes.
 */
@SuppressWarnings("serial")
final class NetworkPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** One entry of the colour box: the side number and the key of its text. */
    private record SideChoice(int side, String key) {
        @Override
        public String toString() {
            return I18n.t(key);
        }
    }

    /** One entry of the time box: the key of its text and the seconds for each player (0 = no clock). */
    private record TimeChoice(String key, int seconds) {
        @Override
        public String toString() {
            return I18n.t(key);
        }
    }

    // ---- host card ----
    private final JComboBox<GameType> hostGame = Theme.style(new JComboBox<>(GameType.values()));
    private final JComboBox<SideChoice> hostSide = Theme.style(new JComboBox<>(new SideChoice[] {
            new SideChoice(0, "panel.colour.white"), new SideChoice(1, "panel.colour.black")}));
    private final JComboBox<TimeChoice> hostTime = Theme.style(new JComboBox<>(new TimeChoice[] {
            new TimeChoice("time.blitz", 300), new TimeChoice("time.bullet", 60),
            new TimeChoice("time.rapid", 600), new TimeChoice("time.none", 0)}));
    private final JTextField hostNick = field("Host");
    private final JTextField hostPin = field("");
    private final JSpinner hostPort = port();
    private final JButton hostButton = Theme.button("", true);
    private final JLabel hostStatusLabel = Theme.label("", Font.BOLD, 13, Theme.GOLD);
    private final JLabel addressesLabel = Theme.label("", Font.PLAIN, 12, Theme.TEXT);

    // ---- join card ----
    private final JTextField joinAddress = field("");
    private final JSpinner joinPort = port();
    private final JTextField joinNick = field("Guest");
    private final JPasswordField joinPin = new JPasswordField();
    private final JButton joinButton = Theme.button("", true);
    private final JLabel joinStatusLabel = Theme.label("", Font.BOLD, 13, Theme.GOLD);

    private final List<Runnable> relabelers = new ArrayList<>();
    private final Runnable languageListener = this::refreshTexts;
    private Supplier<String> hostStatus = () -> I18n.t("net.host.idle");
    private Supplier<String> joinStatus = () -> I18n.t("net.join.idle");
    private GameHost waitingHost; // not null while the host waits for a friend

    NetworkPanel() {
        style(joinPin);
        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = Theme.label("", Font.BOLD, 20, Theme.TEXT);
        JLabel intro = Theme.label("", Font.PLAIN, 13, Theme.MUTED);
        JLabel tip = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        relabelers.add(() -> title.setText(I18n.t("net.title")));
        relabelers.add(() -> intro.setText("<html><body style='width:820px'>" + I18n.t("net.intro") + "</body></html>"));
        relabelers.add(() -> tip.setText("<html><body style='width:820px'>" + I18n.t("net.tip") + "</body></html>"));
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        for (JLabel label : List.of(title, intro, tip)) {
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            north.add(label);
            north.add(Box.createRigidArea(new Dimension(0, 6)));
        }
        add(north, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 2, 16, 0));
        cards.setOpaque(false);
        cards.add(hostCard());
        cards.add(joinCard());
        add(cards, BorderLayout.CENTER);

        hostButton.addActionListener(event -> toggleHosting());
        joinButton.addActionListener(event -> join());
        refreshTexts();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        I18n.addListener(languageListener);
        refreshTexts();
    }

    @Override
    public void removeNotify() {
        I18n.removeListener(languageListener);
        super.removeNotify();
    }

    // ------------------------------------------------------------------
    // Host
    // ------------------------------------------------------------------

    private void toggleHosting() {
        if (waitingHost != null) {
            stopHosting();
            hostStatus = () -> I18n.t("net.host.idle");
            refreshTexts();
            return;
        }
        String nick = hostNick.getText().trim();
        String pin = hostPin.getText().trim();
        int port = (Integer) hostPort.getValue();
        if (!Protocol.validNick(nick) || !Protocol.validPin(pin) || !Protocol.validPort(port)) {
            hostStatus = () -> I18n.t("net.err.input");
            refreshTexts();
            return;
        }
        GameType game = (GameType) hostGame.getSelectedItem();
        int side = ((SideChoice) hostSide.getSelectedItem()).side();
        int seconds = ((TimeChoice) hostTime.getSelectedItem()).seconds();
        GameHost host = new GameHost(game.id(), side, nick, pin, seconds);
        try {
            host.start(port,
                    guest -> SwingUtilities.invokeLater(() -> guestArrived(host, game, side, seconds, nick, guest)),
                    reason -> SwingUtilities.invokeLater(() -> hostFailed(host, reason)));
        } catch (IOException e) {
            String reason = String.valueOf(e.getMessage());
            hostStatus = () -> I18n.t("net.err.port", reason);
            refreshTexts();
            return;
        }
        waitingHost = host;
        hostStatus = () -> I18n.t("net.host.waiting", String.valueOf(port));
        refreshTexts();
    }

    private void stopHosting() {
        if (waitingHost != null) {
            waitingHost.cancel();
            waitingHost = null;
        }
    }

    private void guestArrived(GameHost host, GameType game, int side, int seconds, String nick, GameHost.Guest guest) {
        if (waitingHost != host) {
            guest.session().close(); // the host stopped waiting a moment ago
            return;
        }
        waitingHost = null;
        boolean opened = GameLauncher.openNetwork(new NetworkGame(game, side, nick, guest.nick(), seconds, guest.session()));
        String guestNick = guest.nick();
        hostStatus = opened ? () -> I18n.t("net.host.connected", guestNick) : () -> I18n.t("net.err.busy");
        refreshTexts();
    }

    private void hostFailed(GameHost host, String reason) {
        if (waitingHost == host) {
            waitingHost = null;
            hostStatus = () -> I18n.t("net.err.failed", reason);
            refreshTexts();
        }
    }

    // ------------------------------------------------------------------
    // Guest
    // ------------------------------------------------------------------

    private void join() {
        String address = joinAddress.getText().trim();
        String nick = joinNick.getText().trim();
        String pin = new String(joinPin.getPassword());
        int port = (Integer) joinPort.getValue();
        if (address.isEmpty() || !Protocol.validNick(nick) || !Protocol.validPin(pin) || !Protocol.validPort(port)) {
            joinStatus = () -> I18n.t("net.err.input");
            refreshTexts();
            return;
        }
        joinButton.setEnabled(false);
        joinStatus = () -> I18n.t("net.join.connecting", address, String.valueOf(port));
        refreshTexts();

        new SwingWorker<GameJoin.Joined, Void>() {
            @Override
            protected GameJoin.Joined doInBackground() throws IOException {
                return GameJoin.connect(address, port, nick, pin); // blocks until logged in
            }

            @Override
            protected void done() {
                joinButton.setEnabled(true);
                try {
                    GameJoin.Joined joined = get();
                    GameType game = GameType.fromId(joined.game()).orElse(null);
                    if (game == null) {
                        joined.session().close();
                        joinStatus = () -> I18n.t("net.err.connect", joined.game());
                    } else if (GameLauncher.openNetwork(
                            new NetworkGame(game, joined.mySide(), nick, joined.hostNick(), joined.seconds(), joined.session()))) {
                        joinStatus = () -> I18n.t("net.join.connected", joined.hostNick());
                    } else {
                        joinStatus = () -> I18n.t("net.err.busy");
                    }
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    String reason = String.valueOf(cause.getMessage());
                    joinStatus = cause instanceof LoginRefusedException
                            ? () -> I18n.t("net.err.denied")
                            : () -> I18n.t("net.err.connect", reason);
                }
                refreshTexts();
            }
        }.execute();
    }

    // ------------------------------------------------------------------
    // Texts and layout
    // ------------------------------------------------------------------

    private void refreshTexts() {
        for (Runnable relabel : relabelers) {
            relabel.run();
        }
        hostButton.setText(I18n.t(waitingHost != null ? "net.host.stop" : "net.host.start"));
        joinButton.setText(I18n.t("net.join.connect"));
        hostStatusLabel.setText(hostStatus.get());
        joinStatusLabel.setText(joinStatus.get());
        hostGame.repaint();
        hostSide.repaint();
        hostTime.repaint();
        setEditableWhileWaiting(waitingHost == null);

        List<String> addresses = LocalAddresses.list();
        addressesLabel.setText(addresses.isEmpty()
                ? "<html>" + I18n.t("net.addresses.none") + "</html>"
                : "<html>" + I18n.t("net.addresses") + "<br>" + String.join("<br>", addresses) + "</html>");
        revalidate();
        repaint();
    }

    private void setEditableWhileWaiting(boolean editable) {
        for (JComponent component : List.of(hostGame, hostSide, hostTime, hostNick, hostPin, hostPort)) {
            component.setEnabled(editable);
        }
    }

    private JPanel hostCard() {
        JPanel card = card("net.host.title");
        card.add(row("net.game", hostGame));
        card.add(row("net.colour", hostSide));
        card.add(row("net.time", hostTime));
        card.add(row("net.nick", hostNick));
        card.add(row("net.pin", hostPin));
        card.add(row("net.port", hostPort));
        card.add(left(hostButton));
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(left(hostStatusLabel));
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(left(addressesLabel));
        return card;
    }

    private JPanel joinCard() {
        JPanel card = card("net.join.title");
        card.add(row("net.address", joinAddress));
        card.add(row("net.port", joinPort));
        card.add(row("net.nick", joinNick));
        card.add(row("net.pin", joinPin));
        card.add(left(joinButton));
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(left(joinStatusLabel));
        return card;
    }

    private JPanel card(String titleKey) {
        RoundPanel card = new RoundPanel(Theme.PANEL, Theme.LINE, 18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel title = Theme.label("", Font.BOLD, 16, Theme.TEXT);
        relabelers.add(() -> title.setText(I18n.t(titleKey)));
        card.add(left(title));
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        return card;
    }

    private JPanel row(String captionKey, JComponent control) {
        JLabel caption = Theme.label("", Font.PLAIN, 11, Theme.MUTED);
        relabelers.add(() -> caption.setText(I18n.t(captionKey)));
        JPanel panel = new JPanel(new BorderLayout(0, 3));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 0, 8, 0));
        panel.add(caption, BorderLayout.NORTH);
        panel.add(control, BorderLayout.CENTER);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height + 12));
        return panel;
    }

    private static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    private static JTextField field(String text) {
        JTextField field = new JTextField(text);
        style(field);
        return field;
    }

    private static JSpinner port() {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(Protocol.DEFAULT_PORT, 1024, 65535, 1));
        spinner.setEditor(new JSpinner.NumberEditor(spinner, "#")); // 45045, without a thousands separator
        style(((JSpinner.DefaultEditor) spinner.getEditor()).getTextField());
        spinner.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        return spinner;
    }

    private static void style(JTextField field) {
        field.setBackground(Theme.PANEL_ALT);
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.TEXT);
        field.setFont(Theme.font(Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE), new EmptyBorder(5, 8, 5, 8)));
    }
}
