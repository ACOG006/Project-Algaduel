package algoduel.ui;

import algoduel.bots.Level;
import algoduel.i18n.I18n;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * The home screen (the menu of the app): a header with two tabs, and on the Home tab a short intro,
 * the bot levels and one card per board game. Pressing a card opens that game in its own window.
 */
public final class HomeFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String HOME = "home";
    private static final String ARENA = "arena";
    private static final String LAN = "lan";

    private final CardLayout pages = new CardLayout();
    private final JPanel content = new JPanel(pages);
    private final JButton homeTab = tab();
    private final JButton arenaTab = tab();
    private final JButton lanTab = tab();
    private final JScrollPane homeScroll = new JScrollPane();
    private final JLabel note = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
    private String page = HOME;

    public HomeFrame() {
        super();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);

        content.setBackground(Theme.BG);
        homeScroll.setViewportView(buildHomePage());
        homeScroll.setBorder(BorderFactory.createEmptyBorder());
        homeScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        homeScroll.getViewport().setBackground(Theme.BG);
        homeScroll.getVerticalScrollBar().setUnitIncrement(24);
        content.add(homeScroll, HOME);
        content.add(new NetworkPanel(), LAN);
        add(content, BorderLayout.CENTER);

        homeTab.addActionListener(event -> showPage(HOME));
        arenaTab.addActionListener(event -> showPage(ARENA));
        lanTab.addActionListener(event -> showPage(LAN));
        I18n.addListener(this::refreshTexts); // redraw everything when the language changes
        refreshTexts();

        setPreferredSize(new Dimension(1180, 800));
        pack();
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);
    }

    /** Sets the window title, tab names and the home page again in the current language. */
    private void refreshTexts() {
        setTitle(I18n.t("app.title"));
        homeTab.setText(I18n.t("nav.home"));
        arenaTab.setText(I18n.t("nav.arena"));
        lanTab.setText(I18n.t("nav.lan"));
        homeScroll.setViewportView(buildHomePage());
        showPage(page);
    }

    private void showPage(String page) {
        this.page = page;
        pages.show(content, page);
        homeTab.setForeground(page.equals(HOME) ? Theme.GOLD : Theme.MUTED);
        arenaTab.setForeground(page.equals(ARENA) ? Theme.GOLD : Theme.MUTED);
        lanTab.setForeground(page.equals(LAN) ? Theme.GOLD : Theme.MUTED);
    }

    // ------------------------------------------------------------------
    // Header
    // ------------------------------------------------------------------

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BG);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE), new EmptyBorder(14, 28, 14, 28)));

        JLabel logo = new JLabel("<html>Algo<span style='color:#f2b632'>Duel</span></html>");
        logo.setFont(Theme.font(Font.BOLD, 24));
        logo.setForeground(Theme.TEXT);

        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 0));
        tabs.setOpaque(false);
        tabs.add(homeTab);
        tabs.add(lanTab);

        LanguageBar languages = new LanguageBar();
        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        east.setOpaque(false);
        east.add(note);
        east.add(languages);
        header.add(logo, BorderLayout.WEST);
        header.add(tabs, BorderLayout.CENTER);
        header.add(east, BorderLayout.EAST);
        return header;
    }

    private static JButton tab() {
        JButton button = new JButton();
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setFont(Theme.font(Font.BOLD, 14));
        button.setForeground(Theme.MUTED);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    // ------------------------------------------------------------------
    // Home page
    // ------------------------------------------------------------------

    private JPanel buildHomePage() {
        JPanel page = new JPanel(new BorderLayout(0, 26));
        page.setBackground(Theme.BG);
        page.setBorder(new EmptyBorder(24, 28, 28, 28));

        JPanel top = new JPanel(new GridBagLayout());
        top.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridy = 0;
        c.gridx = 0;
        c.weightx = 2;
        c.insets = new java.awt.Insets(0, 0, 0, 16);
        top.add(buildHero(), c);
        c.gridx = 1;
        c.weightx = 1;
        c.insets = new java.awt.Insets(0, 0, 0, 0);
        top.add(buildLevelsCard(), c);
        page.add(top, BorderLayout.NORTH);

        JPanel games = new JPanel(new BorderLayout(0, 14));
        games.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Theme.label(I18n.t("home.choose"), Font.BOLD, 24, Theme.TEXT);
        JLabel subtitle = Theme.label(I18n.t("home.choose.sub"),
                Font.PLAIN, 13, Theme.MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(subtitle);
        games.add(titles, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, GameType.values().length, 16, 0));
        cards.setOpaque(false);
        for (GameType type : GameType.values()) {
            cards.add(new GameCard(type));
        }
        games.add(cards, BorderLayout.CENTER);
        page.add(games, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildHero() {
        RoundPanel hero = new RoundPanel(Theme.PANEL_ALT, Theme.LINE, 22);
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(new EmptyBorder(22, 26, 22, 26));

        JLabel caption = Theme.label(I18n.t("hero.caption"), Font.BOLD, 11, Theme.GOLD);
        JLabel title = new JLabel("<html>" + I18n.t("hero.title").replace("\n", "<br>") + "</html>");
        title.setFont(Theme.font(Font.BOLD, 30));
        title.setForeground(Theme.TEXT);
        JLabel text = new JLabel("<html><body style='width:430px'>" + I18n.t("hero.text") + "</body></html>");
        text.setFont(Theme.font(Font.PLAIN, 13));
        text.setForeground(Theme.MUTED);
        JLabel link = Theme.label(I18n.t("hero.link") + "  " + new DeepLink(GameType.CHESS, Mode.BOT_VS_BOT, Level.MASTER).toUri(),
                Font.PLAIN, 11, Theme.MUTED);

        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setOpaque(false);
        buttons.add(heroButton(I18n.t("hero.btn.bot"), true, new DeepLink(GameType.CHESS, Mode.BOT_VS_PLAYER, Level.PRO)));
        buttons.add(javax.swing.Box.createRigidArea(new Dimension(10, 0)));
        buttons.add(heroButton(I18n.t("hero.btn.pvp"), false, new DeepLink(GameType.CHESS, Mode.PLAYER_VS_PLAYER, Level.PRO)));
        buttons.add(javax.swing.Box.createRigidArea(new Dimension(10, 0)));
        buttons.add(heroButton(I18n.t("hero.btn.bvb"), false, new DeepLink(GameType.CHESS, Mode.BOT_VS_BOT, Level.MASTER)));

        for (JLabel label : new JLabel[] {caption, title, text, link}) {
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(caption);
        hero.add(javax.swing.Box.createRigidArea(new Dimension(0, 8)));
        hero.add(title);
        hero.add(javax.swing.Box.createRigidArea(new Dimension(0, 10)));
        hero.add(text);
        hero.add(javax.swing.Box.createRigidArea(new Dimension(0, 18)));
        hero.add(buttons);
        hero.add(javax.swing.Box.createRigidArea(new Dimension(0, 14)));
        hero.add(link);
        return hero;
    }

    /** A button that opens chess with the given mode (a deep link). */
    private static JButton heroButton(String text, boolean primary, DeepLink link) {
        JButton button = Theme.button(text, primary);
        button.setPreferredSize(new Dimension(150, 38));
        button.addActionListener(event -> GameLauncher.open(link));
        return button;
    }

    private JPanel buildLevelsCard() {
        RoundPanel card = new RoundPanel(Theme.PANEL, Theme.LINE, 22);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel title = Theme.label(I18n.t("levels.title"), Font.BOLD, 16, Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);
        card.add(javax.swing.Box.createRigidArea(new Dimension(0, 10)));

        Color[] colors = {Theme.GOLD, new Color(0xc084fc), Theme.GREEN, Theme.MUTED};
        Level[] levels = Level.values();
        for (int i = 0; i < levels.length; i++) {
            card.add(levelRow(levels[i], colors[i]));
            card.add(javax.swing.Box.createRigidArea(new Dimension(0, 8)));
        }
        return card;
    }

    private static JPanel levelRow(Level level, Color color) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel dot = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(2, 6, 10, 10);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(16, 22));
        JPanel texts = new JPanel(new GridLayout(2, 1));
        texts.setOpaque(false);
        texts.add(Theme.label(level.label(), Font.BOLD, 13, Theme.TEXT));
        texts.add(Theme.label(level.description(), Font.PLAIN, 11, Theme.MUTED));
        row.add(dot, BorderLayout.WEST);
        row.add(texts, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        return row;
    }
}
