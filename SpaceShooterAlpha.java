import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;      // [TV2] vẽ Acid Hydra
import java.awt.geom.QuadCurve2D; // [TV2] vẽ cổ Acid Hydra
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class SpaceShooterAlpha extends JFrame {

    private static final String GAME_TITLE = "Fighting: The Last Night";
    private static final int CHAPTER_COUNT = 4;
    private static final int STAGES_PER_CHAPTER = 4;

    private static final Color BG_DARK = new Color(8, 12, 26);
    private static final Color BG_PANEL = new Color(15, 22, 44);
    private static final Color BG_CARD = new Color(22, 32, 62);
    private static final Color ACCENT_CYAN = new Color(56, 189, 248);
    private static final Color ACCENT_GOLD = new Color(250, 204, 21);
    private static final Color ACCENT_GREEN = new Color(74, 222, 128);
    private static final Color ACCENT_RED = new Color(248, 113, 113);
    private static final Color ACCENT_PURPLE = new Color(192, 132, 252);
    private static final Color TEXT_MAIN = Color.WHITE;
    private static final Color TEXT_MUTED = new Color(203, 213, 225);

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel mainContainer = new JPanel(cardLayout);
    private JPanel topHeaderPanel;

    // Trạng thái người chơi: bắt đầu từ màn 1-1 nếu chưa có bản lưu
    private int gold = 0;
    private int unlockedStageIndex = 1;
    private int selectedStageIndex = 1;
    private int viewedChapter = 1;
    private int weaponLevel = 1;
    private int shieldLevel = 1;
    private int currentWeaponIndex = 2;  // Scatter Blaster (5 tia tỏa quạt)
    private String selectedDecal = "Vệt sáng Xanh";

    // Thiết lập đồ họa
    private int graphicsQualityIndex = 1; // 0: Thấp, 1: Trung bình, 2: Cao
    private int targetFps = 60;
    private boolean glowEffectsEnabled = true;

    private final String[] weaponShortNames = {
            "1. Plasma",
            "2. Homing",
            "3. Scatter"
    };
    private final Color[] weaponColors = {
            ACCENT_CYAN,
            ACCENT_GOLD,
            ACCENT_RED
    };

    // Mỗi chương là 1 hành tinh riêng biệt không trùng lặp
    private final String[] chapterPlanetNames = {
            "Sao Thủy (Mercury)",
            "Sao Kim (Venus)",
            "Sao Mộc (Jupiter)",
            "Sao Diêm Vương (Pluto)"
    };

    private final String[] chapterTitles = {
            "Chương 1: Sao Thủy",
            "Chương 2: Sao Kim",
            "Chương 3: Sao Mộc",
            "Chương 4: Sao Diêm Vương"
    };

    private final List<StageInfo> stages = new ArrayList<>();
    private final List<MailItem> mailList = new ArrayList<>();
    private final List<QuestItem> questList = new ArrayList<>();

    // Thành phần UI động
    private StarfieldBackgroundPanel rootBg;
    private JLabel goldLabel;
    private JButton btnTopMail;
    private JLabel chapterHeaderLabel;
    private StageMapCanvas stageMapCanvas;
    private JLabel selectedStageSummaryLabel;
    private ShipPreviewCanvas shipPreviewCanvas;
    private JLabel hangarCompactLabel;
    private JLabel questBarTitleLabel;
    private JProgressBar questBarProgress;
    private JButton btnQuickClaimQuest;
    private JButton btnOpenQuestModal;
    private CenterGameArenaPanel centerArenaPanel;

    public SpaceShooterAlpha() {
        setTitle(GAME_TITLE.toUpperCase());
        setSize(1220, 740);
        setMinimumSize(new Dimension(1040, 650));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExitGame();
            }
        });

        rootBg = new StarfieldBackgroundPanel();
        rootBg.setLayout(new BorderLayout());
        setContentPane(rootBg);

        initSampleData();
        loadProgress();

        topHeaderPanel = createTopHeader();
        topHeaderPanel.setVisible(false);
        rootBg.add(topHeaderPanel, BorderLayout.NORTH);

        centerArenaPanel = new CenterGameArenaPanel();

        mainContainer.setOpaque(false);
        mainContainer.add(createHomeMenuPanel(), "HOME");
        mainContainer.add(createMainLobbyPanel(), "LOBBY");

        rootBg.add(mainContainer, BorderLayout.CENTER);
        cardLayout.show(mainContainer, "HOME");
    }

    private void shutdownAllTimers() {
        if (rootBg != null) rootBg.stopTimer();
        if (stageMapCanvas != null) stageMapCanvas.stopTimer();
        if (shipPreviewCanvas != null) shipPreviewCanvas.stopTimer();
        if (centerArenaPanel != null) centerArenaPanel.stopTimer();
    }

    private void initSampleData() {
        // 4 Chương = 4 Hành tinh riêng biệt; mỗi chương có 4 màn tiến dần vào bề mặt hành tinh
        String[][] stageNamesPerChapter = {
                // Chương 1: Sao Thủy
                {"Quỹ Đạo Sao Thủy", "Vành Đai Nhiệt", "Hẻm Núi Dung Nham", "Trạm Solar Warden"},
                // Chương 2: Sao Kim
                {"Tầng Mây Axit", "Bão Lưu Huỳnh", "Khu Khí Quyển Độc", "Trạm Acid Hydra"},
                // Chương 3: Sao Mộc
                {"Vành Bụi Sao Mộc", "Vòng Xoáy Trọng Lực", "Tâm Bão Khí Khổng Lồ", "Trạm Storm Leviathan"},
                // Chương 4: Sao Diêm Vương
                {"Vành Đai Băng Giá", "Đồng Bằng Sputnik", "Bóng Tối Vĩnh Cửu", "Trạm Trung Tâm ARES"}
        };
        String[] stageDifficulties = {
                "Dễ (Tiếp cận 50%)",
                "Trung bình (Áp sát 70%)",
                "Khó (Cận quỹ đạo 85%)",
                "Boss Trạm (Bề mặt 100%)"
        };
        int[] baseGoals = {60, 80, 100, 120};
        int[] baseRewards = {180, 250, 380, 600};

        int globalIndex = 1;
        for (int c = 1; c <= CHAPTER_COUNT; c++) {
            for (int m = 1; m <= STAGES_PER_CHAPTER; m++) {
                boolean isBoss = (m == STAGES_PER_CHAPTER);
                String name = stageNamesPerChapter[c - 1][m - 1];
                String diff = stageDifficulties[m - 1];
                int goal = c == 4 ? new int[]{30, 40, 50, 60}[m - 1] : c == 3 ? new int[]{20, 30, 40, 50}[m - 1] : c == 2 ? 20 + m * 5 : (c == 1 && m == 1) ? 40 : baseGoals[m - 1] + (c - 1) * 20;
                int reward = baseRewards[m - 1] + (c - 1) * 100;
                stages.add(new StageInfo(globalIndex, c, m, name, diff, goal, reward, isBoss));
                globalIndex++;
            }
        }

        mailList.add(new MailItem(
                "Nhiệm vụ Chương 3: Trạm Sao Mộc",
                "Chỉ huy Lena Vo",
                "Thiếu tá Kai Nguyen, chiến cơ Aurora đang tiến sâu vào Sao Mộc qua 4 chặng (50% → 70% → 85% → bề mặt trạm). "
                        + "Hãy dùng súng Scatter Blaster (5 tia tỏa quạt, mạnh ở cự ly gần), vượt qua đội hình Drone và đánh bại Storm Leviathan!",
                200,
                false,
                false
        ));
        mailList.add(new MailItem(
                "Cảnh báo Trọng Lực & Tâm Bão",
                "Dr. Minh Tran",
                "Sao Mộc có lực hút kéo tàu về giữa màn hình. Khi Storm Leviathan mở Tâm Bão mỗi 15 giây, hãy bay ngược ra ngoài và nhắm bắn vào lõi giữa của nó!",
                150,
                false,
                false
        ));
        mailList.add(new MailItem(
                "Hệ thống 4 Hành Tinh Pantheon",
                "Bộ Chỉ Huy",
                "Bản đồ chiến dịch gồm 4 chương tương ứng 4 hành tinh riêng biệt: Chương 1 Sao Thủy, Chương 2 Sao Kim, Chương 3 Sao Mộc, Chương 4 Sao Diêm Vương.",
                0,
                true,
                true
        ));

        questList.add(new QuestItem("Q_LOGIN", "Nhiệm vụ ngày", "Đăng nhập & kiểm tra hòm thông báo", 1, 1, 100, false));
        questList.add(new QuestItem("Q_UPGRADE", "Nhiệm vụ ngày", "Nâng cấp trang bị trong Kho Đồ", 0, 1, 150, false));
        questList.add(new QuestItem("Q_STAGE_ANY", "Nhiệm vụ trận", "Hoàn thành màn chơi bất kỳ", 0, 1, 250, false));
        questList.add(new QuestItem("Q_JUPITER", "Nhiệm vụ trận", "Chiếm lại Trạm Sao Mộc (Chương 3)", 0, 1, 500, false));
    }

    // =========================================================================
    // 1. MÀN HÌNH BẮT ĐẦU CHƠI
    // =========================================================================
    private JPanel createHomeMenuPanel() {
        JPanel home = new JPanel(new BorderLayout());
        home.setOpaque(false);

        JPanel topRightWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topRightWrapper.setOpaque(false);
        topRightWrapper.setBorder(new EmptyBorder(38, 40, 0, 56));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel titleTop = new JLabel("FIGHTING:", SwingConstants.RIGHT);
        titleTop.setFont(new Font("SansSerif", Font.BOLD, 40));
        titleTop.setForeground(ACCENT_CYAN);
        titleTop.setAlignmentX(Component.RIGHT_ALIGNMENT);

        JLabel titleMain = new JLabel("THE LAST NIGHT", SwingConstants.RIGHT);
        titleMain.setFont(new Font("SansSerif", Font.BOLD, 68));
        titleMain.setForeground(Color.WHITE);
        titleMain.setAlignmentX(Component.RIGHT_ALIGNMENT);

        JPanel accentLine = new JPanel();
        accentLine.setBackground(ACCENT_GOLD);
        accentLine.setPreferredSize(new Dimension(380, 4));
        accentLine.setMaximumSize(new Dimension(380, 4));
        accentLine.setAlignmentX(Component.RIGHT_ALIGNMENT);

        JLabel subtitle = new JLabel("DỰ ÁN PANTHEON • CHIẾN CƠ AURORA", SwingConstants.RIGHT);
        subtitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        subtitle.setForeground(TEXT_MUTED);
        subtitle.setAlignmentX(Component.RIGHT_ALIGNMENT);

        titleBox.add(titleTop);
        titleBox.add(titleMain);
        titleBox.add(Box.createVerticalStrut(10));
        titleBox.add(accentLine);
        titleBox.add(Box.createVerticalStrut(10));
        titleBox.add(subtitle);

        topRightWrapper.add(titleBox);
        home.add(topRightWrapper, BorderLayout.NORTH);

        JPanel bottomLeftWrapper = new JPanel(new BorderLayout());
        bottomLeftWrapper.setOpaque(false);
        bottomLeftWrapper.setBorder(new EmptyBorder(0, 68, 64, 0));

        JPanel menuList = new JPanel();
        menuList.setLayout(new BoxLayout(menuList, BoxLayout.Y_AXIS));
        menuList.setOpaque(false);

        menuList.add(createStartMenuTrigger("BẮT ĐẦU", ACCENT_GREEN, 42, () -> {
            topHeaderPanel.setVisible(true);
            refreshAllLobbyUI();
            cardLayout.show(mainContainer, "LOBBY");
            centerArenaPanel.requestFocusInWindow();
        }));
        menuList.add(Box.createVerticalStrut(16));

        menuList.add(createStartMenuTrigger("ĐỒ HỌA", ACCENT_CYAN, 30, this::openGraphicsSettingsDialog));
        menuList.add(Box.createVerticalStrut(14));

        menuList.add(createStartMenuTrigger("CREDITS", ACCENT_GOLD, 30, this::openCreditDialog));
        menuList.add(Box.createVerticalStrut(14));

        menuList.add(createStartMenuTrigger("THOÁT GAME", ACCENT_RED, 30, this::confirmExitGame));

        bottomLeftWrapper.add(menuList, BorderLayout.SOUTH);
        home.add(bottomLeftWrapper, BorderLayout.WEST);

        return home;
    }

    private JLabel createStartMenuTrigger(String labelText, Color hoverAccent, int fontSize, Runnable onClick) {
        JLabel text = new JLabel(labelText, SwingConstants.LEFT);
        text.setFont(new Font("SansSerif", Font.BOLD, fontSize));
        text.setForeground(Color.WHITE);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.setCursor(new Cursor(Cursor.HAND_CURSOR));
        text.setBorder(new EmptyBorder(6, 4, 6, 20));

        text.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                text.setForeground(hoverAccent);
                text.setText("> " + labelText);
                text.setBorder(new EmptyBorder(6, 18, 6, 20));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                text.setForeground(Color.WHITE);
                text.setText(labelText);
                text.setBorder(new EmptyBorder(6, 4, 6, 20));
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
            }
        });
        return text;
    }

    // =========================================================================
    // 2. THANH TRÊN CÙNG TRONG SẢNH CHÍNH
    // =========================================================================
    private JPanel createTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(56, 189, 248, 90)),
                new EmptyBorder(10, 18, 10, 18)
        ));

        JPanel leftBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        leftBox.setOpaque(false);

        JLabel title = new JLabel(GAME_TITLE);
        title.setFont(new Font("SansSerif", Font.BOLD, 19));
        title.setForeground(ACCENT_CYAN);

        JButton btnBackHome = createStyledButton("Menu chính", TEXT_MUTED, false);
        btnBackHome.addActionListener(e -> {
            centerArenaPanel.stopCombatToStandby();
            topHeaderPanel.setVisible(false);
            cardLayout.show(mainContainer, "HOME");
        });

        leftBox.add(title);
        leftBox.add(btnBackHome);

        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightBox.setOpaque(false);

        goldLabel = new JLabel("Lõi Dữ Liệu (Vàng): " + gold);
        goldLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        goldLabel.setForeground(ACCENT_GOLD);
        goldLabel.setBorder(new EmptyBorder(0, 6, 0, 6));

        btnTopMail = createStyledButton("Hòm thông báo", ACCENT_GOLD, false);
        btnTopMail.addActionListener(e -> openMailDialog());
        updateMailButtonBadge();

        JButton btnQuickSettings = createStyledButton("Đồ họa", ACCENT_CYAN, false);
        btnQuickSettings.addActionListener(e -> openGraphicsSettingsDialog());

        rightBox.add(goldLabel);
        rightBox.add(btnTopMail);
        rightBox.add(btnQuickSettings);

        header.add(leftBox, BorderLayout.WEST);
        header.add(rightBox, BorderLayout.EAST);
        return header;
    }

    // =========================================================================
    // 3. MÀN HÌNH SẢNH CHÍNH SAU KHI ẤN BẮT ĐẦU
    // =========================================================================
    private JPanel createMainLobbyPanel() {
        JPanel lobby = new JPanel(new BorderLayout(12, 10));
        lobby.setOpaque(false);
        lobby.setBorder(new EmptyBorder(12, 14, 12, 14));

        lobby.add(createLeftStageSidePanel(), BorderLayout.WEST);
        lobby.add(centerArenaPanel, BorderLayout.CENTER);
        lobby.add(createRightHangarSidePanel(), BorderLayout.EAST);
        lobby.add(createBottomQuestBarPanel(), BorderLayout.SOUTH);

        return lobby;
    }

    private JPanel createLeftStageSidePanel() {
        JPanel wrapper = createSideContainer("MÀN CHƠI", ACCENT_CYAN, 238);

        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(6, 10, 10, 10));

        JPanel chapterNav = new JPanel(new BorderLayout(4, 0));
        chapterNav.setOpaque(false);

        JButton btnPrevChap = createStyledButton("<", ACCENT_CYAN, false);
        btnPrevChap.setMargin(new Insets(2, 6, 2, 6));
        btnPrevChap.addActionListener(e -> {
            viewedChapter = (viewedChapter - 2 + CHAPTER_COUNT) % CHAPTER_COUNT + 1;
            refreshStageSideUI();
        });

        JButton btnNextChap = createStyledButton(">", ACCENT_CYAN, false);
        btnNextChap.setMargin(new Insets(2, 6, 2, 6));
        btnNextChap.addActionListener(e -> {
            viewedChapter = (viewedChapter % CHAPTER_COUNT) + 1;
            refreshStageSideUI();
        });

        chapterHeaderLabel = new JLabel("Chương 1", SwingConstants.CENTER);
        chapterHeaderLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        chapterHeaderLabel.setForeground(ACCENT_GOLD);

        chapterNav.add(btnPrevChap, BorderLayout.WEST);
        chapterNav.add(chapterHeaderLabel, BorderLayout.CENTER);
        chapterNav.add(btnNextChap, BorderLayout.EAST);

        stageMapCanvas = new StageMapCanvas();
        stageMapCanvas.reloadChapterStages(viewedChapter);

        JPanel footerBox = new JPanel(new BorderLayout(0, 6));
        footerBox.setOpaque(false);

        selectedStageSummaryLabel = new JLabel("", SwingConstants.CENTER);
        selectedStageSummaryLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        selectedStageSummaryLabel.setForeground(TEXT_MUTED);

        JButton btnOpenStageModal = createStyledButton("Mở Danh Sách Màn", ACCENT_CYAN, false);
        btnOpenStageModal.addActionListener(e -> openStageListDialog());

        footerBox.add(selectedStageSummaryLabel, BorderLayout.NORTH);
        footerBox.add(btnOpenStageModal, BorderLayout.SOUTH);

        body.add(chapterNav, BorderLayout.NORTH);
        body.add(stageMapCanvas, BorderLayout.CENTER);
        body.add(footerBox, BorderLayout.SOUTH);
        wrapper.add(body, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createRightHangarSidePanel() {
        JPanel wrapper = createSideContainer("KHO ĐỒ AURORA", ACCENT_GOLD, 250);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10, 12, 12, 12));

        JPanel previewCard = new JPanel(new BorderLayout(0, 6));
        previewCard.setBackground(BG_CARD);
        previewCard.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(56, 189, 248, 90), 1, true),
                new EmptyBorder(10, 10, 10, 10)
        ));

        shipPreviewCanvas = new ShipPreviewCanvas();
        shipPreviewCanvas.setPreferredSize(new Dimension(200, 145));

        hangarCompactLabel = new JLabel("", SwingConstants.CENTER);
        hangarCompactLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        hangarCompactLabel.setForeground(TEXT_MAIN);

        previewCard.add(shipPreviewCanvas, BorderLayout.CENTER);
        previewCard.add(hangarCompactLabel, BorderLayout.SOUTH);

        JPanel actionStack = new JPanel(new GridLayout(3, 1, 0, 8));
        actionStack.setOpaque(false);

        JButton btnOpenUpgrade = createStyledButton("Tân trang Trang bị", ACCENT_CYAN, true);
        btnOpenUpgrade.addActionListener(e -> openUpgradeDialog());

        JButton btnOpenDecal = createStyledButton("Trang trí Phi thuyền", ACCENT_GOLD, false);
        btnOpenDecal.addActionListener(e -> openDecalDialog());

        JButton btnCycleWeapon = createStyledButton("Đổi Vũ khí (1 / 2 / 3)", TEXT_MAIN, false);
        btnCycleWeapon.addActionListener(e -> {
            centerArenaPanel.selectWeapon((currentWeaponIndex + 1) % 3);
            refreshHangarCompactUI();
            centerArenaPanel.requestFocusInWindow();
        });

        actionStack.add(btnOpenUpgrade);
        actionStack.add(btnOpenDecal);
        actionStack.add(btnCycleWeapon);

        body.add(previewCard, BorderLayout.CENTER);
        body.add(actionStack, BorderLayout.SOUTH);
        wrapper.add(body, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createBottomQuestBarPanel() {
        JPanel bar = new JPanel(new BorderLayout(14, 0));
        bar.setBackground(BG_PANEL);
        bar.setPreferredSize(new Dimension(0, 58));
        bar.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(192, 132, 252, 110), 1, true),
                new EmptyBorder(8, 16, 8, 16)
        ));

        JPanel leftTag = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        leftTag.setOpaque(false);

        JLabel badge = new JLabel("NHIỆM VỤ");
        badge.setFont(new Font("SansSerif", Font.BOLD, 13));
        badge.setForeground(ACCENT_PURPLE);

        questBarTitleLabel = new JLabel();
        questBarTitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        questBarTitleLabel.setForeground(TEXT_MAIN);

        leftTag.add(badge);
        JLabel sep = new JLabel("|");
        sep.setForeground(new Color(71, 85, 105));
        leftTag.add(sep);
        leftTag.add(questBarTitleLabel);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 2));
        rightControls.setOpaque(false);

        questBarProgress = new JProgressBar(0, 1);
        questBarProgress.setPreferredSize(new Dimension(130, 22));
        questBarProgress.setStringPainted(true);
        questBarProgress.setForeground(ACCENT_GREEN);
        questBarProgress.setBackground(BG_DARK);

        btnQuickClaimQuest = createStyledButton("Nhận thưởng", ACCENT_GREEN, true);
        btnQuickClaimQuest.addActionListener(e -> {
            for (QuestItem q : questList) {
                if (q.current >= q.target && !q.claimed) {
                    q.claimed = true;
                    addGold(q.reward);
                    refreshQuestCompactBar();
                    break;
                }
            }
        });

        btnOpenQuestModal = createStyledButton("Mở Bảng Nhiệm Vụ", ACCENT_PURPLE, false);
        btnOpenQuestModal.addActionListener(e -> openQuestDialog());

        rightControls.add(questBarProgress);
        rightControls.add(btnQuickClaimQuest);
        rightControls.add(btnOpenQuestModal);

        bar.add(leftTag, BorderLayout.WEST);
        bar.add(rightControls, BorderLayout.EAST);
        return bar;
    }

    private JPanel createSideContainer(String title, Color accent, int width) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_PANEL);
        panel.setPreferredSize(new Dimension(width, 0));
        panel.setBorder(new LineBorder(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 100), 1, true));

        JLabel header = new JLabel(title, SwingConstants.CENTER);
        header.setFont(new Font("SansSerif", Font.BOLD, 14));
        header.setForeground(accent);
        header.setOpaque(true);
        header.setBackground(new Color(11, 17, 36));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(51, 65, 85)),
                new EmptyBorder(9, 10, 9, 10)
        ));

        panel.add(header, BorderLayout.NORTH);
        return panel;
    }

    // =========================================================================
    // 4. BẢN ĐỒ CHỌN MÀN CHƠI BÊN TRÁI (4 MÀN MỖI CHƯƠNG)
    // =========================================================================
    private class StageMapCanvas extends JPanel {
        private final List<StageInfo> chapterStages = new ArrayList<>();
        private final List<Point> nodeCenters = new ArrayList<>();
        private final Timer waveTimer;
        private double flagWave = 0;

        StageMapCanvas() {
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            waveTimer = new Timer(45, e -> {
                if (isShowing()) {
                    flagWave += 0.16;
                    repaint();
                }
            });
            waveTimer.start();

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int limit = Math.min(nodeCenters.size(), chapterStages.size());
                    for (int i = 0; i < limit; i++) {
                        Point p = nodeCenters.get(i);
                        if (p.distance(e.getPoint()) <= 24) {
                            StageInfo clickedStage = chapterStages.get(i);
                            if (clickedStage.globalIndex <= unlockedStageIndex) {
                                selectStage(clickedStage.globalIndex);
                                if (e.getClickCount() == 2) {
                                    centerArenaPanel.startMatch();
                                    centerArenaPanel.requestFocusInWindow();
                                }
                            } else {
                                JOptionPane.showMessageDialog(
                                        SpaceShooterAlpha.this,
                                        "Màn " + clickedStage.getCode() + " chưa mở khóa! Hãy hoàn thành màn trước đó.",
                                        "Màn chơi bị khóa",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                            }
                            break;
                        }
                    }
                }
            });
        }

        void stopTimer() {
            if (waveTimer != null) waveTimer.stop();
        }

        void reloadChapterStages(int chapter) {
            chapterStages.clear();
            for (StageInfo s : stages) {
                if (s.chapter == chapter) {
                    chapterStages.add(s);
                }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2.setColor(new Color(10, 16, 34, 210));
            g2.fillRoundRect(2, 2, w - 4, h - 4, 12, 12);
            g2.setColor(new Color(51, 65, 85));
            g2.drawRoundRect(2, 2, w - 4, h - 4, 12, 12);

            int compassX = w / 2;
            int compassY = h / 2;
            g2.setColor(new Color(56, 189, 248, 22));
            g2.drawOval(compassX - 65, compassY - 65, 130, 130);
            g2.drawOval(compassX - 38, compassY - 38, 76, 76);
            g2.drawLine(compassX - 75, compassY, compassX + 75, compassY);
            g2.drawLine(compassX, compassY - 75, compassX, compassY + 75);

            nodeCenters.clear();
            if (chapterStages.isEmpty()) {
                g2.dispose();
                return;
            }

            int bottomY = h - 38;
            int topY = 40;
            int stepY = (bottomY - topY) / Math.max(1, chapterStages.size() - 1);
            int[] offsetX = {-26, 28, -22, 6};

            for (int i = 0; i < chapterStages.size(); i++) {
                nodeCenters.add(new Point(w / 2 + offsetX[i % offsetX.length], bottomY - i * stepY));
            }

            Stroke dashed = new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{5, 6}, 0);
            g2.setStroke(dashed);
            for (int i = 0; i < nodeCenters.size() - 1; i++) {
                Point p1 = nodeCenters.get(i);
                Point p2 = nodeCenters.get(i + 1);
                boolean pathUnlocked = chapterStages.get(i + 1).globalIndex <= unlockedStageIndex;
                g2.setColor(pathUnlocked ? ACCENT_CYAN : new Color(71, 85, 105));
                g2.drawLine(p1.x, p1.y, p2.x, p2.y);
            }

            g2.setStroke(new BasicStroke(2f));
            for (int i = 0; i < chapterStages.size(); i++) {
                StageInfo st = chapterStages.get(i);
                Point p = nodeCenters.get(i);
                boolean unlocked = st.globalIndex <= unlockedStageIndex;
                boolean selected = st.globalIndex == selectedStageIndex;

                if (selected) {
                    int pulseR = 23 + (int) (Math.sin(flagWave) * 3);
                    g2.setColor(new Color(74, 222, 128, 70));
                    g2.fillOval(p.x - pulseR, p.y - pulseR, pulseR * 2, pulseR * 2);
                    g2.setColor(ACCENT_GREEN);
                    g2.drawOval(p.x - pulseR, p.y - pulseR, pulseR * 2, pulseR * 2);
                }

                int r = st.isBoss ? 19 : 16;
                if (st.isBoss) {
                    g2.setColor(unlocked ? new Color(126, 34, 206) : new Color(46, 26, 71));
                } else {
                    g2.setColor(unlocked ? new Color(30, 58, 110) : new Color(24, 30, 48));
                }
                g2.fillOval(p.x - r, p.y - r, r * 2, r * 2);

                g2.setColor(selected ? ACCENT_GREEN : (unlocked ? (st.isBoss ? ACCENT_GOLD : ACCENT_CYAN) : new Color(100, 116, 139)));
                g2.drawOval(p.x - r, p.y - r, r * 2, r * 2);

                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                String tag = st.isBoss ? "BOSS" : st.getCode();
                int textX = (offsetX[i % offsetX.length] < 0) ? (p.x + r + 8) : (p.x - r - 36);
                g2.setColor(unlocked ? TEXT_MAIN : TEXT_MUTED);
                g2.drawString(tag, textX, p.y + 4);

                if (!unlocked) {
                    g2.setColor(new Color(148, 163, 184));
                    g2.fillRect(p.x - 4, p.y - 1, 8, 7);
                    g2.drawArc(p.x - 3, p.y - 5, 6, 6, 0, 180);
                } else {
                    g2.setColor(Color.WHITE);
                    g2.fillOval(p.x - 4, p.y - 4, 8, 8);
                }

                if (selected) {
                    int fx = p.x;
                    int fy = p.y - 4;
                    g2.setColor(Color.WHITE);
                    g2.fillRect(fx - 1, fy - 22, 2, 22);
                    int waveOffset = (int) (Math.sin(flagWave * 1.5) * 2);
                    g2.setColor(ACCENT_RED);
                    g2.fillPolygon(
                            new int[]{fx + 1, fx + 17, fx + 1},
                            new int[]{fy - 22, fy - 16 + waveOffset, fy - 10},
                            3
                    );
                }
            }

            g2.dispose();
        }
    }

    // =========================================================================
    // 5. KHUNG XEM TRƯỚC PHI THUYỀN & HIỆU ỨNG ĐẠN TRONG KHO ĐỒ BÊN PHẢI
    // =========================================================================
    private class ShipPreviewCanvas extends JPanel {
        private final Timer previewTimer;
        private double hoverTick = 0;
        private int fireCooldown = 0;
        private int muzzleFlash = 0;
        private int lastWeaponIndex = -1;
        private final List<PreviewShot> previewShots = new ArrayList<>();

        ShipPreviewCanvas() {
            setOpaque(false);
            previewTimer = new Timer(30, e -> {
                if (isShowing()) {
                    hoverTick += 0.10;
                    updatePreviewWeapon();
                    repaint();
                }
            });
            previewTimer.start();
        }

        void stopTimer() {
            if (previewTimer != null) previewTimer.stop();
        }

        private void updatePreviewWeapon() {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            if (lastWeaponIndex != currentWeaponIndex) {
                lastWeaponIndex = currentWeaponIndex;
                previewShots.clear();
                fireCooldown = 0;
            }

            int cx = w / 2;
            int cy = (int) (h * 0.68) + (int) (Math.sin(hoverTick) * 3);

            if (fireCooldown > 0) {
                fireCooldown--;
            } else {
                spawnPreviewShots(cx, cy);
            }

            if (muzzleFlash > 0) {
                muzzleFlash--;
            }

            Iterator<PreviewShot> it = previewShots.iterator();
            while (it.hasNext()) {
                PreviewShot s = it.next();
                s.x += s.vx;
                s.y += s.vy;
                if (s.y < 6 || s.x < 6 || s.x > w - 6) {
                    it.remove();
                }
            }
        }

        private void spawnPreviewShots(int cx, int cy) {
            Color wColor = weaponColors[currentWeaponIndex];
            int bonusSize = Math.min(3, (weaponLevel - 1) / 2);
            muzzleFlash = 4;

            if (currentWeaponIndex == 0) {
                previewShots.add(new PreviewShot(cx, cy - 26, 0, -7.5, wColor, 4 + bonusSize, 18 + bonusSize * 2));
                fireCooldown = 14;
            } else if (currentWeaponIndex == 1) {
                previewShots.add(new PreviewShot(cx - 10, cy - 20, -0.5, -7.0, wColor, 4 + bonusSize, 14 + bonusSize));
                previewShots.add(new PreviewShot(cx + 10, cy - 20, 0.5, -7.0, wColor, 4 + bonusSize, 14 + bonusSize));
                fireCooldown = 16;
            } else {
                double[] angles = {-24, -12, 0, 12, 24};
                for (double deg : angles) {
                    double rad = Math.toRadians(deg);
                    previewShots.add(new PreviewShot(
                            cx + Math.sin(rad) * 10,
                            cy - 22,
                            Math.sin(rad) * 7.2,
                            -Math.cos(rad) * 7.2,
                            wColor,
                            4 + bonusSize,
                            12 + bonusSize
                    ));
                }
                fireCooldown = 18;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cx = getWidth() / 2;
            int cy = (int) (getHeight() * 0.68) + (int) (Math.sin(hoverTick) * 3);

            Color decalColor = getDecalColor();
            Color wColor = weaponColors[currentWeaponIndex];

            for (PreviewShot s : previewShots) {
                int sx = (int) s.x;
                int sy = (int) s.y;

                if (glowEffectsEnabled) {
                    g2.setColor(new Color(s.color.getRed(), s.color.getGreen(), s.color.getBlue(), 75));
                    g2.fillRoundRect(sx - s.w, sy - s.h / 2 - 2, s.w * 2, s.h + 4, 8, 8);
                }

                g2.setColor(s.color);
                g2.fillRoundRect(sx - s.w / 2, sy - s.h / 2, s.w, s.h, 4, 4);

                g2.setColor(new Color(255, 255, 255, 210));
                g2.fillRoundRect(
                        sx - Math.max(1, s.w / 4),
                        sy - s.h / 2 + 2,
                        Math.max(2, s.w / 2),
                        Math.max(4, s.h - 4),
                        2, 2
                );
            }

            if (muzzleFlash > 0) {
                g2.setColor(new Color(wColor.getRed(), wColor.getGreen(), wColor.getBlue(), 140));
                g2.fillOval(cx - 8, cy - 31, 16, 16);
            }

            int shieldR = 32 + shieldLevel * 2;
            g2.setColor(new Color(decalColor.getRed(), decalColor.getGreen(), decalColor.getBlue(), 45));
            g2.fillOval(cx - shieldR, cy - shieldR, shieldR * 2, shieldR * 2);
            g2.setColor(new Color(decalColor.getRed(), decalColor.getGreen(), decalColor.getBlue(), 140));
            g2.drawOval(cx - shieldR, cy - shieldR, shieldR * 2, shieldR * 2);

            int flameH = 14 + (int) (Math.sin(hoverTick * 2.5) * 4);
            g2.setColor(decalColor);
            g2.fillPolygon(new int[]{cx - 8, cx, cx + 8}, new int[]{cy + 18, cy + 18 + flameH, cy + 18}, 3);

            g2.setColor(new Color(30, 58, 138));
            g2.fillPolygon(new int[]{cx - 26, cx, cx + 26}, new int[]{cy + 18, cy - 8, cy + 18}, 3);

            g2.setColor(Color.WHITE);
            g2.fillPolygon(new int[]{cx, cx - 18, cx, cx + 18}, new int[]{cy - 26, cy + 18, cy + 10, cy + 18}, 4);

            g2.setColor(wColor);
            g2.fillOval(cx - 5, cy - 7, 10, 12);

            g2.dispose();
        }

        private static class PreviewShot {
            double x, y;
            final double vx, vy;
            final Color color;
            final int w, h;

            PreviewShot(double x, double y, double vx, double vy, Color color, int w, int h) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.color = color;
                this.w = w;
                this.h = h;
            }
        }
    }

    private Color getDecalColor() {
        if ("Ngọn lửa Vàng Kim".equals(selectedDecal)) return ACCENT_GOLD;
        if ("Vỏ thép Tím Thiên Hà".equals(selectedDecal)) return ACCENT_PURPLE;
        return ACCENT_CYAN;
    }

    private int getMaxPlayerHp() {
        return 100 + (shieldLevel - 1) * 25;
    }

    private String getCurrentDamageText() {
        if (currentWeaponIndex == 0) {
            int dmg = 28 + (weaponLevel - 1) * 3;
            return dmg + " (Thẳng)";
        } else if (currentWeaponIndex == 1) {
            int dmg = (int) Math.round((22 + (weaponLevel - 1) * 3) * 0.60);
            return dmg + "x2 (Tự dẫn)";
        } else {
            int dmg = (int) Math.round((22 + (weaponLevel - 1) * 3) * 0.30);
            return dmg + "x5 (Gần mạnh)";
        }
    }

    // =========================================================================
    // 6. MÀN HÌNH GAME CHÍNH GIỮA (4 HÀNH TINH RIÊNG BIỆT + PHÓNG TO 50->70->85->TRÀN)
    // =========================================================================
    private class CenterGameArenaPanel extends JPanel {
        private final Timer gameTimer;
        private final Random rng = new Random();
        private final JLabel[] weaponSlots = new JLabel[3];
        private final JButton btnStartCombat;
        private final JButton btnStopCombat;

        private boolean inCombat = false;
        private boolean finished = false;
        private boolean won = false;
        private long lastNanoTime = System.nanoTime();

        private double shipX = 350;
        private double shipY = 420;
        private double demoDirX = 1.0;
        private double demoFireCooldown = 0.25;

        private int shipHp = 100;
        private int destroyedCount = 0;
        private double fireCooldown = 0;
        private double spawnTimer = 0;
        private double idleTick = 0;
        private double planetCloudShift = 0;

        // Hệ số phóng to hành tinh theo từng màn trong chương:
        // Màn 1 = 0.50 (50%), Màn 2 = 0.70 (70%), Màn 3 = 0.85 (85%), Màn 4 = tràn màn hình
        private double currentPlanetZoom = 0.85;

        // Đồng hồ chiến dịch Last Night & Hộp thoại radio
        private double lastNightSecondsLeft = 180.0;
        private double radioBannerTimer = 0.0;
        private String radioSpeaker = "";
        private String radioText = "";

        // Trạng thái Boss
        private boolean bossPhaseActive = false;
        private int venusBurstRemaining;
        private int hydraBarrierWavesRemaining;
        private int hydraBarrierSkipBursts;
        private int bossHp = 1200;
        private int bossMaxHp = 1200;
        private double bossX = 350;
        private int bossDir = 1;
        private double bossFanAngle = 0;
        private int bossFanDir = 1;
        private double bossPrimaryAttackTimer = 0;
        private int mercuryBurstRemaining = 0;
        private double bossAimedAttackTimer = 0;
        private int bossHitFlash = 0;

        // Cơ chế Tâm bão (Storm Eye) của Sao Mộc: mỗi 15s hút trong 3s
        private double stormEyeCycleTimer = 0.0;
        private double stormEyePullRemaining = 0.0;
        private boolean stormEyeWarning = false;


        // [TV2 - Sao Kim] Thông số tên lửa tự dẫn (giá trị ban đầu, sẽ chỉnh lại sau khi chơi thử)
        private static final double VENUS_MISSILE_LIFETIME = 4.0;        // giây, hết thời gian thì tự hủy
        private static final double VENUS_ENEMY_MISSILE_SPEED = 200.0;   // pixel/giây (đã giảm từ 230 sau khi chơi thử)
        private static final double VENUS_ENEMY_MISSILE_TURN_DEG = 70.0; // độ/giây, tốc độ quay tối đa (đã giảm từ 90)
        private static final double VENUS_PLAYER_MISSILE_SPEED = 430.0;  // pixel/giây
        private static final double VENUS_PLAYER_MISSILE_TURN_DEG = 240.0; // độ/giây
        private static final int VENUS_ENEMY_MISSILE_DAMAGE = 8;           // đã giảm từ 14 sau khi test độ khó
        // [TV2 - Sao Kim] Thông số drone
        private static final double VENUS_DRONE_ZIGZAG_INTERVAL = 0.7;     // giây giữa 2 lần đổi chiều ngang
        private static final double VENUS_DRONE_FIRE_INTERVAL = 3.5;       // giây chờ tối thiểu giữa 2 lần bắn (đã tăng từ 2.0)
        private static final double VENUS_TWO_DRONE_CHANCE = 0.20;         // xác suất 1 đợt có 2 drone (còn lại 1 drone)
        // [TV2 - Sao Kim] Boss Acid Hydra (chỉ màn 2-4)
        private static final double HYDRA_SIDE_FIRE_INTERVAL = 1.5;       // đầu bên: nghỉ giữa chuỗi
        private static final int HYDRA_SIDE_MISSILES_PER_SHOT = 3;         //          bắn 2 tên lửa
        private static final double HYDRA_MIDDLE_FIRE_INTERVAL = 1.25;    // đầu giữa: nghỉ giữa chuỗi
        private static final int HYDRA_MIDDLE_MISSILES_PER_SHOT = 4;       //           bắn 1 tên lửa
        private static final double HYDRA_SIDE_HP_RATIO = 0.30;           // mỗi đầu bên 30% máu boss, đầu giữa nhận phần còn lại (~40%)
        private static final int HYDRA_MISSILE_DAMAGE = 7;                // đã chỉnh sau khi test độ khó bằng bot
        private static final int HYDRA_HEAD_W = 44, HYDRA_HEAD_H = 38;    // vùng va chạm của mỗi đầu
        private static final String[] HYDRA_HEAD_NAMES = {"ĐẦU TRÁI", "ĐẦU GIỮA", "ĐẦU PHẢI"};

        // [TV2 - Sao Kim] Mây axit: {vị trí dọc trong dải (0..1), chiều rộng (tỉ lệ khung), chiều cao px, tốc độ trôi, lệch pha}
        private static final double[][] VENUS_CLOUDS = {
                {0.10, 0.46, 96, 1.6, 0.00},
                {0.45, 0.52, 104, 1.1, 0.55},
                {0.80, 0.44, 92, 1.9, 0.30},
                {0.62, 0.40, 84, 1.3, 0.85}
        };
        private static final double VENUS_CLOUD_SCALE = 1.5; // hệ số kích thước: đo thực tế che trung bình ~25% khung chơi

        // [TV2] 3 đầu của Acid Hydra: 0 = trái, 1 = giữa, 2 = phải
        private final List<HydraHead> hydraHeads = new ArrayList<>();

        // =====================================================================
        // [TV4 - Sao Diêm Vương] CƠ CHẾ CHƯƠNG 4
        //  - Bóng tối phủ lên màn chơi (hành tinh phía sau giữ nguyên), chỉ rõ trong vòng sáng quanh tàu;
        //    kẻ địch ngoài vòng sáng thoắt ẩn thoắt hiện.
        //  - Boss có KHIÊN năng lượng: đạn thường không gây sát thương. Bắn vào 2 MẢNG NĂNG LƯỢNG (A, B)
        //    hai bên để mảng phóng tia xuyên giáp vào boss. Mỗi lần kích hoạt, địch cử thêm drone chặn mảng.
        //  - Súng ION LASER: xuyên drone, không xuyên boss/mảng/thiên thạch.
        //  - Drone bay thẳng, mỗi 3s bắn 1 tia laser có đường ngắm 0.5s (đường ngắm phát sáng trong bóng tối).
        //  - Boss ARES Core (màn 4-4): pha 1 laser nhắm; pha 2 3 tia song song / quạt hẹp;
        //    teleport mỗi 10s, lộ diện 3s (khiên tắt, nhận x2 sát thương).
        //  Mọi nhánh đều được chặn bởi isPlutoMechanics(st) nên các chương khác không bị ảnh hưởng.
        // =====================================================================
        private static final double PLUTO_ION_SPEED = 1050.0;        // pixel/giây
        private static final double PLUTO_ION_COOLDOWN = 0.14;      // giây giữa 2 phát bắn
        private static final int PLUTO_DRONE_HP = 40;
        private static final double PLUTO_DRONE_SPEED = 120.0;      // drone bay thẳng xuống
        private static final double PLUTO_GUARD_SPEED = 190.0;      // drone chặn mảng bay thẳng tới vị trí
        private static final double PLUTO_DRONE_FIRE_INTERVAL = 1.35; // mỗi 3 giây bắn 1 tia
        private static final double PLUTO_DRONE_SPAWN_INTERVAL = 0.75;
        private static final int PLUTO_MAX_DRONES = 18;
        private static final int PLUTO_MAX_GUARDS = 3;              // tối đa drone chặn cho mỗi mảng
        private static final double PLUTO_LASER_WINDUP = 0.5;       // đường ngắm 0.5 giây
        private static final double PLUTO_LASER_LOCK = 0.15;        // 0.15s cuối thì khóa hướng
        private static final double PLUTO_LASER_ACTIVE = 0.32;
        private static final int PLUTO_DRONE_LASER_DMG = 10;
        private static final int PLUTO_BOSS_LASER_DMG = 16;
        private static final int PLUTO_DRONE_RAM_DMG = 12;
        private static final double PLUTO_PANEL_COOLDOWN = 4.0;     // giây hồi của mỗi mảng sau khi phóng tia
        private static final double PLUTO_TELEPORT_INTERVAL = 10.0; // ARES teleport mỗi 10 giây
        private static final double PLUTO_EXPOSE_TIME = 3.0;        // lộ diện 3 giây
        private static final double PLUTO_EXPOSE_MULT = 2.0;        // nhận gấp đôi sát thương khi lộ diện
        private static final double PLUTO_SURGE_PERIOD = 12.0;      // cứ 12s có 1 đợt "tối sập"
        private static final double PLUTO_SURGE_LEN = 3.2;
        // Theo từng màn trong chương (chỉ số 0..3 = màn 4-1..4-4)
        private static final double[] PLUTO_LIGHT_R = {150, 132, 112, 125};          // bán kính vòng sáng quanh tàu
        private static final double[] PLUTO_VEIL = {0.50, 0.56, 0.64, 0.58};         // độ phủ tối (0..1)
        private static final double[] PLUTO_LANE_BIAS = {0.25, 0.40, 0.55, 0.35};   // xác suất drone bay vào làn dưới mảng
        private static final double[] PLUTO_PANEL_DMG_RATIO = {0.25 / 3, 0.25 / 3, 0.25 / 3, 0.15 / 3}; // % máu boss mỗi tia xuyên giáp

        private double plutoClock = 0;
        private double plutoHitInvuln = 0;
        private double plutoSpawnTimer = 1.4;
        private double plutoBossY = 150;
        private double plutoBossExpose = 0;
        private double plutoBossTeleportTimer = PLUTO_TELEPORT_INTERVAL;
        private double plutoBossAttackTimer = 2.5;
        private double plutoBossRevealT = 0;
        private double plutoBossShieldFlash = 0;
        private double plutoShieldTextCd = 0;

        // [TV4 - ARES Core] Sóng xung kích duy nhất khi boss xuống dưới 50% HP.
        private boolean aresWaveTriggered = false;
        private boolean aresWaveActive = false;
        private double aresWaveWarning = 0.0;
        private double aresWaveY = 0.0;
        private double aresBlindRemaining = 0.0;
        private static final double ARES_BLIND_DURATION = 4.0;
        private static final double ARES_WAVE_SPEED = 390.0;
        private static final double ARES_WAVE_HALF_WIDTH = 115.0;
        private int plutoBossAttackCount = 0;
        private boolean plutoSurgeWarned = false;
        private boolean plutoPendingBoss = false;
        private boolean plutoStageWon = false;
        private final double[] plutoPanelCd = new double[2];
        private final double[] plutoPanelFlash = new double[2];
        private final List<PlutoDrone> plutoDrones = new ArrayList<>();
        private final List<PlutoLaser> plutoLasers = new ArrayList<>();
        private final List<PlutoBolt> plutoBolts = new ArrayList<>();
        private final List<PlutoBeam> plutoBeams = new ArrayList<>();
        private java.awt.image.BufferedImage plutoMask;

        private boolean aPressed, sPressed, wPressed, dPressed, shootPressed;

        private final List<Bullet> bullets = new ArrayList<>();
        private final List<Obstacle> obstacles = new ArrayList<>();
        private final List<SmallExplosion> smallExplosions = new ArrayList<>();
        private final List<FloatingText> floatingTexts = new ArrayList<>();

        CenterGameArenaPanel() {
            setOpaque(false);
            setFocusable(true);
            setLayout(null);

            for (int i = 0; i < 3; i++) {
                final int weaponIdx = i;
                JLabel slot = new JLabel(weaponShortNames[i], SwingConstants.CENTER);
                slot.setOpaque(true);
                slot.setCursor(new Cursor(Cursor.HAND_CURSOR));
                slot.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent e) {
                        selectWeapon(weaponIdx);
                        refreshHangarCompactUI();
                        requestFocusInWindow();
                    }
                });
                weaponSlots[i] = slot;
                add(slot);
            }

            btnStartCombat = createStyledButton("BẮT ĐẦU MÀN CHƠI", ACCENT_GREEN, true);
            btnStartCombat.setFont(new Font("SansSerif", Font.BOLD, 14));
            btnStartCombat.addActionListener(e -> {
                startMatch();
                requestFocusInWindow();
            });
            add(btnStartCombat);

            btnStopCombat = createStyledButton("Dừng", ACCENT_RED, false);
            btnStopCombat.setVisible(false);
            btnStopCombat.addActionListener(e -> stopCombatToStandby());
            add(btnStopCombat);

            gameTimer = new Timer(1000 / targetFps, e -> {
                long now = System.nanoTime();
                double dt = (now - lastNanoTime) / 1_000_000_000.0;
                lastNanoTime = now;
                dt = Math.max(0.001, Math.min(0.05, dt));
                updateMatch(dt);
            });
            gameTimer.start();

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    int code = e.getKeyCode();
                    if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) aPressed = true;
                    if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN) sPressed = true;
                    if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP) wPressed = true;
                    if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) dPressed = true;
                    if (code == KeyEvent.VK_SPACE) {
                        if (!inCombat) {
                            startMatch();
                        }
                        shootPressed = true;
                    }

                    if (code == KeyEvent.VK_1 || code == KeyEvent.VK_NUMPAD1) {
                        selectWeapon(0);
                        refreshHangarCompactUI();
                    }
                    if (code == KeyEvent.VK_2 || code == KeyEvent.VK_NUMPAD2) {
                        selectWeapon(1);
                        refreshHangarCompactUI();
                    }
                    if (code == KeyEvent.VK_3 || code == KeyEvent.VK_NUMPAD3) {
                        selectWeapon(2);
                        refreshHangarCompactUI();
                    }
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    int code = e.getKeyCode();
                    if (code == KeyEvent.VK_A || code == KeyEvent.VK_LEFT) aPressed = false;
                    if (code == KeyEvent.VK_S || code == KeyEvent.VK_DOWN) sPressed = false;
                    if (code == KeyEvent.VK_W || code == KeyEvent.VK_UP) wPressed = false;
                    if (code == KeyEvent.VK_D || code == KeyEvent.VK_RIGHT) dPressed = false;
                    if (code == KeyEvent.VK_SPACE) shootPressed = false;
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    if (radioBannerTimer > 0) {
                        radioBannerTimer = 0;
                    }
                    if (inCombat && !finished) {
                        fireBullet();
                    } else if (finished) {
                        if (won) {
                            int nextStage = Math.min(stages.size(), selectedStageIndex + 1);
                            selectStage(nextStage);
                        } else {
                            startMatch();
                        }
                    }
                }
            });
        }

        void stopTimer() {
            if (gameTimer != null) gameTimer.stop();
        }

        void applyFpsSetting(int fps) {
            gameTimer.setDelay(Math.max(10, 1000 / fps));
        }

        void selectWeapon(int idx) {
            if (idx < 0 || idx >= weaponSlots.length) return;
            currentWeaponIndex = idx;
            updateOverlayControls();
            repaint();
        }

        private Rectangle getArenaBounds() {
            int w = Math.max(440, getWidth());
            int h = Math.max(380, getHeight());
            return new Rectangle(4, 2, w - 8, h - 4);
        }

        /**
         * Tính tỷ lệ phóng to hành tinh đúng theo yêu cầu từng màn trong chương:
         * - Màn 1: 50% (0.50)
         * - Màn 2: 70% (0.70)
         * - Màn 3: 85% (0.85)
         * - Màn 4: Tràn màn hình (tỷ lệ phủ kín 100% khung đấu như đang đứng trên hành tinh)
         */
        private double getStagePlanetZoomTarget(StageInfo st, Rectangle arena) {
            switch (st.stageInChapter) {
                case 1:
                    return 0.50;
                case 2:
                    return 0.70;
                case 3:
                    return 0.85;
                default:
                    // Màn 4: bán kính lớn hơn đường chéo khung đấu để tràn kín màn hình
                    double refR = Math.min(arena.width, arena.height) * 0.42;
                    double fullCoverR = Math.hypot(arena.width, arena.height) * 0.65;
                    return Math.max(2.35, fullCoverR / Math.max(1.0, refR));
            }
        }

        private String getStageZoomLabel(StageInfo st) {
            switch (st.stageInChapter) {
                case 1:
                    return "50%";
                case 2:
                    return "70%";
                case 3:
                    return "85%";
                default:
                    return "TRÀN MÀN HÌNH";
            }
        }

        private boolean isJupiterMechanics(StageInfo st) {
            // Co che Sao Moc chi ap dung cho Chuong 3.
            return st.chapter == 3;
        }

        private boolean isVenusMechanics(StageInfo st) {
            // [TV2] Cơ chế Sao Kim áp dụng cho toàn bộ chương 2: 2-1, 2-2, 2-3 và 2-4.
            if (st.chapter != 2) return false;
            return st.stageInChapter == 1 || st.stageInChapter == 2 || st.stageInChapter == 3 || st.stageInChapter == 4;
        }

        private boolean isAcidHydraStage(StageInfo st) {
            // [TV2] Boss Acid Hydra chỉ xuất hiện ở màn 2-4 ("Trạm Acid Hydra").
            // Màn 2-1, 2-2 vẫn dùng boss chung như cũ.
            return st.chapter == 2 && st.stageInChapter == 4;
        }

        private boolean isPlutoMechanics(StageInfo st) {
            // [TV4] Cơ chế Sao Diêm Vương áp dụng cho toàn bộ chương 4: 4-1, 4-2, 4-3 và 4-4.
            return st.chapter == 4;
        }

        private void updateOverlayControls() {
            Rectangle arena = getArenaBounds();

            int leftIdx = (currentWeaponIndex + 2) % 3;
            int centerIdx = currentWeaponIndex;
            int rightIdx = (currentWeaponIndex + 1) % 3;
            int[] displayOrder = {leftIdx, centerIdx, rightIdx};

            int slotW = 74;
            int slotH = 26;
            int gap = 6;
            int totalW = slotW * 3 + gap * 2;
            int startX = arena.x + arena.width - totalW - 14;
            int topY = arena.y + 14;

            for (int pos = 0; pos < 3; pos++) {
                int wIdx = displayOrder[pos];
                boolean isCenterActive = (pos == 1);
                JLabel slot = weaponSlots[wIdx];
                Color baseColor = weaponColors[wIdx];

                int x = startX + pos * (slotW + gap);
                int y = isCenterActive ? topY - 2 : topY + 2;
                int h = isCenterActive ? slotH + 4 : slotH - 2;

                slot.setBounds(x, y, slotW, h);
                slot.setFont(new Font("SansSerif", isCenterActive ? Font.BOLD : Font.PLAIN, isCenterActive ? 12 : 11));

                if (isCenterActive) {
                    slot.setBackground(new Color(
                            Math.min(255, baseColor.getRed() / 3 + 35),
                            Math.min(255, baseColor.getGreen() / 3 + 35),
                            Math.min(255, baseColor.getBlue() / 3 + 35),
                            245
                    ));
                    slot.setForeground(Color.WHITE);
                    slot.setBorder(BorderFactory.createCompoundBorder(
                            new LineBorder(baseColor, 2, true),
                            new EmptyBorder(1, 3, 1, 3)
                    ));
                } else {
                    slot.setBackground(new Color(15, 23, 42, 215));
                    slot.setForeground(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 195));
                    slot.setBorder(BorderFactory.createCompoundBorder(
                            new LineBorder(new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 110), 1, true),
                            new EmptyBorder(1, 3, 1, 3)
                    ));
                }
            }

            StageInfo st = getSelectedStageInfo();
            btnStartCombat.setText("BẮT ĐẦU MÀN " + st.getCode() + " • " + st.name.toUpperCase());
            btnStartCombat.setBounds(arena.x + (arena.width - 300) / 2, arena.y + arena.height - 54, 300, 38);
            btnStartCombat.setVisible(!inCombat);

            btnStopCombat.setBounds(arena.x + arena.width - 84, arena.y + 82, 70, 26);
            btnStopCombat.setVisible(inCombat && !finished);
        }

        void stopCombatToStandby() {
            inCombat = false;
            finished = false;
            won = false;
            bossPhaseActive = false;
            stormEyePullRemaining = 0;
            stormEyeWarning = false;
            radioBannerTimer = 0;
            shipHp = getMaxPlayerHp();
            bullets.clear();
            obstacles.clear();
            smallExplosions.clear();
            floatingTexts.clear();
            resetPlutoState(); // [TV4]
            demoFireCooldown = 0.25;

            Rectangle arena = getArenaBounds();
            shipX = arena.x + arena.width / 2.0;
            shipY = arena.y + arena.height - 108;
            spawnPreMatchDestructibles(arena, true);
            updateOverlayControls();
            repaint();
        }

        void startMatch() {
            if (selectedStageIndex > unlockedStageIndex) return;
            Rectangle arena = getArenaBounds();
            StageInfo st = getSelectedStageInfo();

            inCombat = true;
            finished = false;
            won = false;
            bossPhaseActive = false;
            stormEyeCycleTimer = 0;
            stormEyePullRemaining = 0;
            stormEyeWarning = false;
            lastNightSecondsLeft = 180.0;

            shipX = arena.x + arena.width / 2.0;
            shipY = arena.y + arena.height - 64;
            shipHp = getMaxPlayerHp();
            destroyedCount = 0;
            fireCooldown = 0;
            spawnTimer = 0;
            bullets.clear();
            obstacles.clear();
            smallExplosions.clear();
            floatingTexts.clear();
            resetPlutoState(); // [TV4]

            if (isJupiterMechanics(st)) {
                selectWeapon(2); // Trang bị Scatter Blaster (5 tia tỏa quạt)
                refreshHangarCompactUI();
                radioSpeaker = "CHỈ HUY LENA VO & DR. MINH TRAN";
                radioText = "Cảnh báo trọng lực kéo về tâm màn hình! Dùng Scatter Blaster (mạnh ở gần) hạ đội hình Drone và Storm Leviathan!";
                radioBannerTimer = 5.0;
            } else if (isPlutoMechanics(st)) {
                // [TV4] Sao Diêm Vương: giữ vũ khí người chơi đang chọn (1/2/3), đạn đổi theo từng súng như các chương khác
                radioSpeaker = "CHỈ HUY LENA VO";
                radioText = "Bóng tối bao phủ! Đổi súng 1/2/3 tùy ý — bám theo đường ngắm đỏ của laser địch.";
                radioBannerTimer = 5.0;
            } else {
                radioSpeaker = "CHỈ HUY LENA VO";
                radioText = "Tiến vào " + chapterPlanetNames[st.chapter - 1] + " (" + getStageZoomLabel(st) + ") — Tiêu diệt drone phòng thủ của ARES!";
                radioBannerTimer = 4.0;
            }

            spawnWave(arena, true);

            updateOverlayControls();
            repaint();
        }

        private void enterBossPhase(Rectangle arena, StageInfo st) {
            bossPhaseActive = true;
            obstacles.clear();
            bossMaxHp = (1100 + (st.chapter - 1) * 350 + (weaponLevel - 1) * 20) * 3;
            if (st.chapter == 2) bossMaxHp = new int[]{3000, 3600, 4000, 4400}[st.stageInChapter - 1];
            if (st.chapter == 3) bossMaxHp = new int[]{4600, 4900, 5200, 5500}[st.stageInChapter - 1] + (weaponLevel - 1) * 60;
            venusBurstRemaining = 0;
            hydraBarrierWavesRemaining = 0;
            hydraBarrierSkipBursts = st.chapter == 1 && st.stageInChapter == 4 ? 2 : 0;
            if (st.globalIndex == 1) bossMaxHp = (int) Math.round(bossMaxHp * 0.8);
            // Chương 4: máu cơ bản theo màn, giữ nguyên hệ số nâng cấp vũ khí.
            if (st.chapter == 4) {
                bossMaxHp = new int[]{5700, 6000, 6200, 8000}[st.stageInChapter - 1] + (weaponLevel - 1) * 60;
            }
            bossHp = bossMaxHp;
            bossX = arena.x + arena.width / 2.0;
            bossDir = 1;
            bossFanAngle = 0;
            bossFanDir = 1;
            bossPrimaryAttackTimer = 0.8;
            mercuryBurstRemaining = 0;
            bossAimedAttackTimer = 1.6;
            stormEyeCycleTimer = 4.0;
            stormEyePullRemaining = 0;
            stormEyeWarning = false;

            floatingTexts.add(new FloatingText(
                    arena.x + arena.width / 2.0,
                    arena.y + 150,
                    isJupiterMechanics(st) ? "CẢNH BÁO: STORM LEVIATHAN XUẤT HIỆN!" : "CẢNH BÁO: BOSS TRẠM XUẤT HIỆN!",
                    ACCENT_GOLD,
                    2.2
            ));

            // [TV2] Màn 2-4: tạo 3 đầu Acid Hydra; các màn khác không có đầu nào
            hydraHeads.clear();
            if (isAcidHydraStage(st)) {
                setupAcidHydra();
            }

            // [TV4] Chương 4: boss có khiên + 2 mảng năng lượng
            if (isPlutoMechanics(st)) {
                setupPlutoBoss(arena, st);
            }
        }

        /**
         * [TV2] Tạo 3 đầu Acid Hydra và chia máu boss cho từng đầu.
         * Mỗi đầu bên nhận round(30% * bossMaxHp), đầu giữa nhận PHẦN CÒN LẠI
         * để tổng máu 3 đầu luôn đúng bằng bossMaxHp (không lệch do làm tròn).
         */
        private void setupAcidHydra() {
            int sideHp = 1050;
            int middleHp = bossMaxHp - 2 * sideHp;
            // offsetX/offsetY: vị trí đầu so với tâm thân boss (bossX, arena.y + 148)
            // fireTimer ban đầu lệch nhau để 3 đầu không bắn cùng lúc
            hydraHeads.add(new HydraHead(0, -66, 44, sideHp, HYDRA_SIDE_FIRE_INTERVAL, HYDRA_SIDE_MISSILES_PER_SHOT, 1.2));
            hydraHeads.add(new HydraHead(1, 0, 60, middleHp, HYDRA_MIDDLE_FIRE_INTERVAL, HYDRA_MIDDLE_MISSILES_PER_SHOT, 1.8));
            hydraHeads.add(new HydraHead(2, 66, 44, sideHp, HYDRA_SIDE_FIRE_INTERVAL, HYDRA_SIDE_MISSILES_PER_SHOT, 2.6));
            syncHydraBossHp();
        }

        /** [TV2] bossHp = tổng máu còn lại của 3 đầu (đầu đã bị phá đóng góp 0). bossMaxHp giữ nguyên. */
        private void syncHydraBossHp() {
            int total = 0;
            for (HydraHead h : hydraHeads) total += Math.max(0, h.hp);
            bossHp = total;
        }

        /** [TV2] Đầu giữa có lá chắn khi còn ít nhất 1 đầu bên chưa bị phá. */
        private boolean isHydraMiddleShielded() {
            return hydraHeads.size() == 3
                    && (!hydraHeads.get(0).isDestroyed() || !hydraHeads.get(2).isDestroyed());
        }

        /** [TV2] Tọa độ tâm của một đầu (đầu lắc lư nhẹ theo thời gian). */
        private double getHydraHeadX(HydraHead h, Rectangle arena) {
            double lane = arena.width / 3.0;
            return arena.x + lane * (h.index + 0.5) + Math.sin(idleTick * 0.55 + h.index * 2.1) * Math.max(0, lane / 2 - 38);
        }

        private double getHydraHeadY(HydraHead h, Rectangle arena) {
            return arena.y + 148 + h.offsetY + Math.sin(idleTick * 1.2 + h.index * 1.7) * 5;
        }

        /** [TV2] Trả về đầu (còn sống) chứa điểm (x, y), hoặc null nếu không trúng đầu nào. */
        private HydraHead findHydraHeadAt(double x, double y, Rectangle arena) {
            for (HydraHead h : hydraHeads) {
                if (h.isDestroyed()) continue;
                double hx = getHydraHeadX(h, arena);
                double hy = getHydraHeadY(h, arena);
                if (Math.abs(x - hx) <= HYDRA_HEAD_W / 2.0 && Math.abs(y - hy) <= HYDRA_HEAD_H / 2.0) {
                    return h;
                }
            }
            return null;
        }

        /** [TV2] Đầu gần nhất mà người chơi gây sát thương được (bỏ qua đầu giữa khi còn lá chắn). */
        private HydraHead findNearestDamageableHydraHead(double x, double y, Rectangle arena) {
            HydraHead best = null;
            double bestDist = Double.MAX_VALUE;
            boolean shielded = isHydraMiddleShielded();
            for (HydraHead h : hydraHeads) {
                if (h.isDestroyed() || (h.index == 1 && shielded)) continue;
                double d = Math.hypot(getHydraHeadX(h, arena) - x, getHydraHeadY(h, arena) - y);
                if (d < bestDist) {
                    bestDist = d;
                    best = h;
                }
            }
            return best;
        }

        /** [TV2] Mỗi đầu còn sống tự đếm giờ và phóng tên lửa tự dẫn về phía tàu người chơi. */
        private void updateAcidHydraAttacks(Rectangle arena, double dt) {
            for (HydraHead h : hydraHeads) {
                if (h.hitFlash > 0) h.hitFlash -= dt;
                if (h.isDestroyed()) continue;
                // Đầu giữa chỉ tấn công sau khi cả hai đầu bên bị phá hủy.
                if (h.index == 1 && isHydraMiddleShielded()) continue;

                h.fireTimer -= dt;
                if (h.fireTimer > 0) continue;
                if (h.burstRemaining == 0) h.burstRemaining = h.index == 1 ? 4 : 3;
                h.fireTimer = --h.burstRemaining > 0 ? 0.3 : (h.index == 1 ? 0.5 : 0.75);

                double hx = getHydraHeadX(h, arena);
                double hy = getHydraHeadY(h, arena) + 14;
                double aim = Math.atan2(shipY - hy, shipX - hx);
                for (int i = 0; i < h.missilesPerShot; i++) {
                    // 1 quả: bắn thẳng; 2 quả: lệch nhau ±14 độ
                    double spread = Math.toRadians((i - (h.missilesPerShot - 1) / 2.0) * 14);
                    double a = aim + spread;
                    bullets.add(new Bullet(
                            hx, hy,
                            Math.cos(a) * VENUS_ENEMY_MISSILE_SPEED,
                            Math.sin(a) * VENUS_ENEMY_MISSILE_SPEED,
                            HYDRA_MISSILE_DAMAGE,
                            new Color(190, 242, 100), // xanh axit, phân biệt với tên lửa drone
                            9, 9,
                            true,
                            VENUS_MISSILE_LIFETIME,
                            Math.toRadians(VENUS_ENEMY_MISSILE_TURN_DEG)
                    ));
                }
            }
        }

        /**
         * [TV2] Xử lý đạn người chơi trúng 1 đầu Hydra.
         * - Đầu giữa còn lá chắn: đạn bị chặn, không trừ máu.
         * - Ngược lại: trừ máu đầu (không âm), rồi đồng bộ bossHp = tổng máu 3 đầu.
         */
        private void applyHydraHeadHit(HydraHead h, double hitX, double hitY, int damage) {
            if (h.index == 1 && isHydraMiddleShielded()) {
                spawnSmallExplosion(hitX, hitY, true, false);
                if (h.shieldTextCooldown <= 0) {
                    floatingTexts.add(new FloatingText(hitX, hitY - 12, "LÁ CHẮN! Hạ 2 đầu bên trước", ACCENT_CYAN, 0.8));
                    h.shieldTextCooldown = 1.0;
                }
                return;
            }

            int dealt = Math.min(damage, h.hp);
            h.hp -= dealt;
            h.hitFlash = 0.12;
            bossHitFlash = 3;
            boolean destroyedNow = h.isDestroyed();
            spawnSmallExplosion(hitX, hitY, false, destroyedNow);

            if (destroyedNow) {
                floatingTexts.add(new FloatingText(hitX, hitY - 14, HYDRA_HEAD_NAMES[h.index] + " BỊ PHÁ HỦY!", ACCENT_GOLD, 1.4));
                if (h.index != 1 && !isHydraMiddleShielded() && !hydraHeads.get(1).isDestroyed()) {
                    HydraHead mid = hydraHeads.get(1);
                    floatingTexts.add(new FloatingText(bossX, hitY - 34, "LÁ CHẮN ĐẦU GIỮA ĐÃ VỠ!", ACCENT_GREEN, 1.8));
                    mid.hitFlash = 0.3;
                }
            }
            syncHydraBossHp();
        }

        private void spawnPreMatchDestructibles(Rectangle arena, boolean initialBatch) {
            int minX = arena.x + 55;
            int maxX = Math.max(minX + 60, arena.x + arena.width - 55);
            int count = initialBatch ? 4 : 1;

            for (int i = 0; i < count; i++) {
                int ox = minX + rng.nextInt(maxX - minX);
                int oy = initialBatch
                        ? (arena.y + 115 + i * 52)
                        : (arena.y + 108 + rng.nextInt(30));
                int size = 38 + rng.nextInt(10);
                double rotSpeed = (rng.nextDouble() - 0.5) * 3.2;
                obstacles.add(new Obstacle(ox, oy, size, size, false, false, 20, 0, 95 + rng.nextDouble() * 35, rotSpeed, rng.nextLong()));
            }
        }

        private void updatePreMatchDemo(Rectangle arena, double dt) {
            if (obstacles.isEmpty()) {
                spawnPreMatchDestructibles(arena, true);
            }

            double minShipX = arena.x + 48;
            double maxShipX = Math.max(minShipX + 40, arena.x + arena.width - 48);
            shipY = arena.y + arena.height - 108 + Math.sin(idleTick * 2.2) * 3;
            shipX += demoDirX * 165 * dt;

            if (shipX >= maxShipX) {
                shipX = maxShipX;
                demoDirX = -1.0;
            } else if (shipX <= minShipX) {
                shipX = minShipX;
                demoDirX = 1.0;
            } else if (rng.nextInt(95) == 0) {
                demoDirX = -demoDirX;
            }

            if (demoFireCooldown > 0) {
                demoFireCooldown -= dt;
            } else {
                fireCooldown = 0;
                fireBullet();
                demoFireCooldown = 0.35 + rng.nextDouble() * 0.25;
            }

            Iterator<Bullet> bIt = bullets.iterator();
            while (bIt.hasNext()) {
                Bullet b = bIt.next();
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                b.traveledDist += Math.hypot(b.vx * dt, b.vy * dt);
                if (b.y < arena.y + 14 || b.x < arena.x + 10 || b.x > arena.x + arena.width - 10) {
                    bIt.remove();
                    continue;
                }

                boolean hit = false;
                Iterator<Obstacle> oIt = obstacles.iterator();
                while (oIt.hasNext()) {
                    Obstacle obs = oIt.next();
                    if (obs.getBounds().contains(b.x, b.y)) {
                        obs.hp -= b.getEffectiveDamage();
                        obs.hitFlash = 0.12;
                        boolean exploded = obs.hp <= 0;
                        spawnSmallExplosion(b.x, b.y, false, exploded);
                        if (exploded) {
                            oIt.remove();
                        }
                        hit = true;
                        break;
                    }
                }
                if (hit) {
                    bIt.remove();
                }
            }

            Iterator<Obstacle> oIt = obstacles.iterator();
            while (oIt.hasNext()) {
                Obstacle obs = oIt.next();
                obs.y += obs.vy * dt;
                obs.angle += obs.rotSpeed * dt;
                if (obs.hitFlash > 0) obs.hitFlash -= dt;

                if (obs.y > arena.y + arena.height - 155) {
                    oIt.remove();
                }
            }

            int destructibleAlive = 0;
            for (Obstacle obs : obstacles) {
                if (!obs.indestructible) destructibleAlive++;
            }
            if (destructibleAlive < 3 && rng.nextInt(22) == 0) {
                spawnPreMatchDestructibles(arena, false);
            }
        }

        private void fireBullet() {
            if (fireCooldown > 0) return;
            Color wColor = weaponColors[currentWeaponIndex];

            if (currentWeaponIndex == 0) {
                // 1. Plasma Cannon: đạn thẳng
                int dmg = 28 + (weaponLevel - 1) * 3;
                bullets.add(new Bullet(shipX, shipY - 22, 0, -680, dmg, wColor, 5, 16, false, false, false));
                fireCooldown = 0.13;
            } else if (currentWeaponIndex == 1) {
                // 2. Homing Missile: tên lửa tự dẫn
                int dmg = (int) Math.round((22 + (weaponLevel - 1) * 3) * 0.60);
                // Vũ khí vàng của người chơi thống nhất ở mọi chương.
                bullets.add(new Bullet(shipX - 10, shipY - 20, -60, -560, dmg, wColor, 5, 14, false, true, false));
                bullets.add(new Bullet(shipX + 10, shipY - 20, 60, -560, dmg, wColor, 5, 14, false, true, false));
                fireCooldown = 0.18;
            } else {
                // 3. Scatter Blaster (Màn 3): 5 viên tỏa quạt, mạnh ở gần, yếu ở xa
                int dmg = (int) Math.round((22 + (weaponLevel - 1) * 3) * 0.30);
                double[] spreadDeg = {-22, -11, 0, 11, 22};
                double speed = 640.0;
                for (double deg : spreadDeg) {
                    double rad = Math.toRadians(deg);
                    double vx = Math.sin(rad) * speed;
                    double vy = -Math.cos(rad) * speed;
                    bullets.add(new Bullet(shipX + Math.sin(rad) * 8, shipY - 20, vx, vy, dmg, wColor, 5, 13, false, false, true));
                }
                fireCooldown = 0.22;
            }
        }

        private void spawnSmallExplosion(double x, double y, boolean indestructibleHit, boolean destroyed) {
            double maxLife = destroyed ? 0.42 : 0.26;
            double maxR = destroyed ? 22.0 : (indestructibleHit ? 11.0 : 14.0);
            List<Spark> burst = new ArrayList<>();
            int count = destroyed ? 10 : 5;
            for (int i = 0; i < count; i++) {
                double ang = (Math.PI * 2 * i) / count + rng.nextDouble() * 0.4;
                double spd = 65 + rng.nextDouble() * (destroyed ? 140 : 90);
                burst.add(new Spark(Math.cos(ang) * spd, Math.sin(ang) * spd, 2.8f));
            }
            smallExplosions.add(new SmallExplosion(x, y, maxLife, maxR, indestructibleHit, burst));
        }

        private void updateSmallExplosions(double dt) {
            Iterator<SmallExplosion> it = smallExplosions.iterator();
            while (it.hasNext()) {
                SmallExplosion ex = it.next();
                ex.life -= dt;
                for (Spark sp : ex.sparks) {
                    sp.dx += sp.vx * dt;
                    sp.dy += sp.vy * dt;
                    sp.vx *= Math.pow(0.12, dt);
                    sp.vy *= Math.pow(0.12, dt);
                }
                if (ex.life <= 0) {
                    it.remove();
                }
            }

            Iterator<FloatingText> ftIt = floatingTexts.iterator();
            while (ftIt.hasNext()) {
                FloatingText ft = ftIt.next();
                ft.y -= 24 * dt;
                ft.life -= dt;
                if (ft.life <= 0) ftIt.remove();
            }
        }

        private void spawnJupiterFormation(Rectangle arena, boolean initial, int formSize) {
            StageInfo st = getSelectedStageInfo();
            double speedBoost = ((st.chapter == 4 ? 8 + st.stageInChapter : st.globalIndex) - 1) * 8.0;
            int topY = initial ? arena.y + 112 : arena.y + 30;
            int minX = arena.x + 56;
            int maxX = arena.x + arena.width - 56;
            int centerX = minX + 70 + rng.nextInt(Math.max(80, maxX - minX - 140));
            double formVx = (rng.nextBoolean() ? 1 : -1) * (58 + rng.nextDouble() * 25);
            int droneHp = 60;

            for (int i = 0; i < formSize; i++) {
                int offsetIndex = i - formSize / 2;
                double dx = centerX + offsetIndex * 46;
                double dy = topY + Math.abs(offsetIndex) * 22;
                Obstacle drone = new Obstacle(dx, dy, 36, 32, false, true, droneHp, formVx, 78 + speedBoost, 0, rng.nextLong());
                drone.fireTimer = 0.7 + i * 0.25;
                obstacles.add(drone);
            }
        }

        private void spawnWave(Rectangle arena, boolean initial) {
            StageInfo st = getSelectedStageInfo();
            double speedBoost = (st.globalIndex - 1) * 8.0;

            int topY = initial ? arena.y + 112 : arena.y + 30;
            int minX = arena.x + 56;
            int maxX = arena.x + arena.width - 56;

            if (isJupiterMechanics(st)) {
                // Drone bay theo đội hình chữ V (3-4 chiếc), mỗi con bắn 3 viên tỏa quạt
                spawnJupiterFormation(arena, initial, st.stageInChapter + 1 + rng.nextInt(2));
                return;
            }

            if (isPlutoMechanics(st)) {
                // [TV4] Sao Diêm Vương: drone do updatePlutoSpawner tạo; ở đây chỉ rải thiên thạch băng phá được
                for (int i = 0; i < 4 + rng.nextInt(3); i++) {
                    int ox = minX + rng.nextInt(Math.max(40, maxX - minX));
                    int size = 38 + rng.nextInt(12);
                    double rotSpeed = (rng.nextDouble() - 0.5) * 4.5;
                    obstacles.add(new Obstacle(ox, topY - i * 22, size, size, false, false, 30 + (st.globalIndex - 1) * 5, 0, 110 + speedBoost * 0.5, rotSpeed, rng.nextLong()));
                }
                return;
            }

            if (isVenusMechanics(st)) {
                // [TV2] Sao Kim: 1-2, 2-3, 3-4, 3-4 drone theo màn + 3 thiên thạch.
                int droneCount = Math.min(st.stageInChapter, 3) + rng.nextInt(2);
                int droneHp = 40;
                for (int i = 0; i < droneCount; i++) {
                    int dx = minX + rng.nextInt(Math.max(40, maxX - minX));
                    int dy = topY - i * 34;
                    double dvx = (rng.nextBoolean() ? 1 : -1) * (95 + rng.nextDouble() * 30);
                    Obstacle drone = new Obstacle(dx, dy, 36, 32, false, true, droneHp, dvx, 72 + speedBoost, 0, rng.nextLong());
                    drone.fireTimer = 0.8 + rng.nextDouble() * 0.8;                        // lệch giờ bắn
                    drone.zigzagTimer = rng.nextDouble() * VENUS_DRONE_ZIGZAG_INTERVAL;    // lệch nhịp zigzag
                    obstacles.add(drone);
                }

                // Thiên thạch: 3 khối mỗi đợt.
                for (int i = 0; i < 3; i++) {
                    int ox = minX + rng.nextInt(Math.max(40, maxX - minX));
                    int size = 38 + rng.nextInt(12);
                    double rotSpeed = (rng.nextDouble() - 0.5) * 4.5;
                    obstacles.add(new Obstacle(ox, topY - i * 24, size, size, false, false, 30 + (st.globalIndex - 1) * 5, 0, 130 + speedBoost, rotSpeed, rng.nextLong()));
                }
                return;
            }

            int safeGapX = minX + rng.nextInt(Math.max(90, maxX - minX - 90));
            int indCount = st.globalIndex == 1 ? 2 : 3 + rng.nextInt(2);
            for (int i = 0; i < indCount; i++) {
                int ox = minX + rng.nextInt(Math.max(40, maxX - minX));
                if (Math.abs(ox - safeGapX) < 64) {
                    ox = Math.min(maxX, safeGapX + 82);
                }
                obstacles.add(new Obstacle(ox, topY + i * 28, 42, 26, true, false, 1, 0, 125 + speedBoost, 0, rng.nextLong()));
            }

            int targetCount = st.globalIndex == 1 ? 5 + rng.nextInt(2) : 5 + rng.nextInt(3);
            for (int i = 0; i < targetCount; i++) {
                int ox = minX + rng.nextInt(Math.max(40, maxX - minX));
                int size = 38 + rng.nextInt(12);
                double rotSpeed = (rng.nextDouble() - 0.5) * 4.5;
                obstacles.add(new Obstacle(ox, topY - i * 24, size, size, false, false, 30 + (st.globalIndex - 1) * 5, 0, 130 + speedBoost, rotSpeed, rng.nextLong()));
            }
        }

        /**
         * [TV2] Xoay hướng bay của tên lửa về phía (tx, ty), nhưng mỗi khung hình
         * chỉ được quay tối đa b.turnRate * dt (radian). Tốc độ bay được giữ nguyên.
         */
        private void steerMissile(Bullet b, double tx, double ty, double dt) {
            double speed = Math.hypot(b.vx, b.vy);
            if (speed < 1e-6) return;

            double current = Math.atan2(b.vy, b.vx);
            double desired = Math.atan2(ty - b.y, tx - b.x);

            // Độ lệch góc, đưa về khoảng [-PI, PI] để luôn quay theo chiều ngắn nhất
            double diff = desired - current;
            while (diff > Math.PI) diff -= 2 * Math.PI;
            while (diff < -Math.PI) diff += 2 * Math.PI;

            double maxStep = b.turnRate * dt;
            if (diff > maxStep) diff = maxStep;
            if (diff < -maxStep) diff = -maxStep;

            double heading = current + diff;
            b.vx = Math.cos(heading) * speed;
            b.vy = Math.sin(heading) * speed;
        }

        /**
         * [TV2] Drone Sao Kim bắn tên lửa tự dẫn vào tàu người chơi.
         * Mỗi drone chỉ được có tối đa 1 tên lửa đang tồn tại: nếu tên lửa trước
         * vẫn còn trong danh sách bullets thì chưa được bắn quả mới.
         * Dùng bullets.contains(...) nên mọi cách tên lửa bị xóa (hết 4 giây, trúng tàu,
         * ra khỏi khung, bullets.clear()...) đều được xử lý đúng mà không phải sửa từng chỗ.
         */
        private void updateVenusDroneFire(Obstacle obs, double dt) {
            if (obs.fireTimer > 0) obs.fireTimer -= dt;
            if (obs.fireTimer > 0 || obs.y >= shipY - 60) return;

            if (obs.activeMissile != null && bullets.contains(obs.activeMissile)) {
                return; // tên lửa trước vẫn đang bay -> chờ
            }

            double startX = obs.x;
            double startY = obs.y + 14;
            double angle = Math.atan2(shipY - startY, shipX - startX);
            Bullet missile = new Bullet(
                    startX, startY,
                    Math.cos(angle) * VENUS_ENEMY_MISSILE_SPEED,
                    Math.sin(angle) * VENUS_ENEMY_MISSILE_SPEED,
                    VENUS_ENEMY_MISSILE_DAMAGE,
                    ACCENT_GOLD,
                    9, 9,
                    true,
                    VENUS_MISSILE_LIFETIME,
                    Math.toRadians(VENUS_ENEMY_MISSILE_TURN_DEG)
            );
            bullets.add(missile);
            obs.activeMissile = missile;
            obs.fireTimer = VENUS_DRONE_FIRE_INTERVAL;
        }

        // =====================================================================
        // [TV4 - Sao Diêm Vương] LOGIC CHƯƠNG 4
        // =====================================================================
        private double plutoClamp(double v, double lo, double hi) {
            return Math.max(lo, Math.min(hi, v));
        }

        private int plutoStageIdx(StageInfo st) {
            return Math.max(0, Math.min(3, st.stageInChapter - 1));
        }

        private double plutoPanelX(int idx, Rectangle arena) {
            return idx == 0 ? arena.x + 105 : arena.x + arena.width - 105;
        }

        private double plutoPanelY(Rectangle arena) {
            return arena.y + 240;
        }

        private boolean plutoBossExposed() {
            return plutoBossExpose > 0;
        }

        private int plutoIonDamage() {
            return 16 + (weaponLevel - 1) * 2;
        }

        private void resetPlutoState() {
            plutoClock = 0;
            plutoHitInvuln = 0;
            plutoSpawnTimer = 1.4;
            plutoBossExpose = 0;
            plutoBossTeleportTimer = PLUTO_TELEPORT_INTERVAL;
            plutoBossAttackTimer = 2.5;
            plutoBossAttackCount = 0;
            plutoBossRevealT = 0;
            aresWaveTriggered = false;
            aresWaveActive = false;
            aresWaveWarning = 0.0;
            aresWaveY = 0.0;
            aresBlindRemaining = 0.0;
            plutoBossShieldFlash = 0;
            plutoShieldTextCd = 0;
            aresWaveTriggered = false;
            aresWaveActive = false;
            aresWaveWarning = 0.0;
            aresWaveY = 0.0;
            aresBlindRemaining = 0.0;
            plutoSurgeWarned = false;
            plutoPendingBoss = false;
            plutoStageWon = false;
            for (int i = 0; i < 2; i++) {
                plutoPanelCd[i] = 0;
                plutoPanelFlash[i] = 0;
            }
            plutoDrones.clear();
            plutoLasers.clear();
            plutoBolts.clear();
            plutoBeams.clear();
        }

        /** [TV4] Gọi cuối enterBossPhase: dọn drone giai đoạn đàn, đặt lại đồng hồ boss. */
        private void setupPlutoBoss(Rectangle arena, StageInfo st) {
            plutoDrones.clear();
            plutoLasers.clear();
            plutoBolts.clear();
            plutoBeams.clear();
            plutoBossExpose = 0;
            plutoBossTeleportTimer = PLUTO_TELEPORT_INTERVAL;
            plutoBossAttackTimer = 2.5;
            plutoBossAttackCount = 0;
            plutoSpawnTimer = 3.0;
            for (int i = 0; i < 2; i++) {
                plutoPanelCd[i] = 0;
                plutoPanelFlash[i] = 0;
            }
            radioSpeaker = "CHỈ HUY LENA VO";
            radioText = (st.stageInChapter == 4)
                    ? "ARES Core teleport mỗi 10s — lộ diện 3s: khiên tắt, nhận x2 sát thương!"
                    : "Boss có khiên! Bắn vào MẢNG A/B hai bên để phóng tia xuyên giáp.";
            radioBannerTimer = 5.0;
        }

        /**
         * [TV4] Đạn thường của người chơi ở chương 4. Trả về true nếu đạn trúng thứ gì đó (đạn bị hủy).
         * Thứ tự: mảng năng lượng -> boss (khiên chặn / lộ diện x2) -> drone -> thiên thạch.
         */
        private boolean handlePlutoPlayerBullet(Bullet b, int dmg, Rectangle arena, StageInfo st) {
            Rectangle bossBox = new Rectangle((int) bossX - 68, arena.y + 112, 136, 75);

            if (bossPhaseActive) {
                for (int pi = 0; pi < 2; pi++) {
                    if (Math.abs(b.x - plutoPanelX(pi, arena)) < 38 && Math.abs(b.y - plutoPanelY(arena)) < 40) {
                        hitPlutoPanel(pi, arena, st);
                        return true;
                    }
                }
                if (bossBox.contains(b.x, b.y)) {
                    if (plutoBossExposed()) {
                        int d2 = (int) Math.round(dmg * PLUTO_EXPOSE_MULT);
                        bossHitFlash = 3;
                        spawnSmallExplosion(b.x, b.y, false, false);
                        applyPlutoBossDamage(d2, arena);
                    } else {
                        plutoBossShieldFlash = 0.12;
                        spawnSmallExplosion(b.x, b.y, true, false);
                        if (plutoShieldTextCd <= 0) {
                            floatingTexts.add(new FloatingText(b.x, b.y - 12, "KHIÊN CHẶN ĐẠN!", ACCENT_CYAN, 0.7));
                            plutoShieldTextCd = 0.8;
                        }
                    }
                    return true;
                }
            }

            for (PlutoDrone d : plutoDrones) {
                if (d.dead) continue;
                if (Math.abs(b.x - d.x) < 20 && Math.abs(b.y - d.y) < 24) {
                    d.hp -= dmg;
                    d.hitFlash = 0.12;
                    spawnSmallExplosion(b.x, b.y, false, d.hp <= 0);
                    if (d.hp <= 0) killPlutoDrone(d);
                    return true;
                }
            }

            Iterator<Obstacle> oIt = obstacles.iterator();
            while (oIt.hasNext()) {
                Obstacle obs = oIt.next();
                if (!obs.getBounds().contains(b.x, b.y)) continue;
                if (obs.indestructible) {
                    obs.hitFlash = 0.12;
                    spawnSmallExplosion(b.x, b.y, true, false);
                } else {
                    obs.hp -= dmg;
                    obs.hitFlash = 0.12;
                    boolean isDestroyed = obs.hp <= 0;
                    spawnSmallExplosion(b.x, b.y, false, isDestroyed);
                    if (isDestroyed) {
                        oIt.remove();
                        if (!bossPhaseActive) destroyedCount++;
                        if (!bossPhaseActive && destroyedCount >= st.targetGoal) plutoPendingBoss = true;
                    }
                }
                return true;
            }
            return false;
        }

        /** [TV4] Súng Ion Laser: tia nhanh, xuyên drone (không xuyên boss). (Hiện không còn được gọi.) */
        private void fireIonLaser() {
            if (fireCooldown > 0) return;
            PlutoBolt b = new PlutoBolt();
            b.x = shipX;
            b.y = shipY - 22;
            plutoBolts.add(b);
            fireCooldown = PLUTO_ION_COOLDOWN;
        }

        /** [TV4] Mức "tối sập" 0..1 (ramp 0.5s vào/ra, giữ PLUTO_SURGE_LEN giây mỗi chu kỳ). */
        private double plutoSurgeLevel() {
            if (plutoClock < 5.0) return 0.0;
            double c = plutoClock % PLUTO_SURGE_PERIOD;
            double start = PLUTO_SURGE_PERIOD - PLUTO_SURGE_LEN;
            if (c < start) return 0.0;
            double t = c - start;
            return Math.max(0.0, Math.min(1.0, Math.min(t / 0.5, (PLUTO_SURGE_LEN - t) / 0.5)));
        }

        private double plutoLightRadius() {
            int si = plutoStageIdx(getSelectedStageInfo());
            double r = PLUTO_LIGHT_R[si] * (1.0 - 0.5 * plutoSurgeLevel());
            r *= 1.0 + 0.02 * Math.sin(plutoClock * 9.0);
            return r;
        }

        /**
         * [TV4] Độ rõ (0..1) của một vật tại (x, y). Trong vòng sáng quanh tàu: rõ hoàn toàn.
         * Ngoài vòng sáng: thoắt ẩn thoắt hiện — có lúc hiện rõ, có lúc biến mất hẳn, thêm nhịp chập chờn.
         */
        private double plutoVisibility(double x, double y, double seed) {
            double r = plutoLightRadius();
            double d = Math.hypot(x - shipX, y - shipY);
            if (d <= r * 0.85) return 1.0;
            double wave = Math.sin(plutoClock * 2.1 + seed * 6.1);
            double stutter = Math.sin(plutoClock * 13.0 + seed * 3.7);
            double v = 0.03 + 0.67 * Math.pow(Math.max(0.0, wave), 2.0);
            if (stutter > 0.55) v *= 0.2;
            double edge = Math.min(1.0, (d - r * 0.85) / (r * 0.3));
            return Math.max(0.0, Math.min(1.0, (1.0 - edge) + v * edge));
        }

        /**
         * [TV4] Cập nhật toàn bộ cơ chế Chương 4 mỗi khung hình.
         * @return true nếu màn đã kết thúc (thắng hoặc thua) và updateMatch cần dừng ngay.
         */
        private boolean updatePlutoCombat(Rectangle arena, StageInfo st, double dt) {
            plutoClock += dt;
            plutoBossY = arena.y + 148;
            plutoHitInvuln = Math.max(0.0, plutoHitInvuln - dt);
            plutoShieldTextCd = Math.max(0.0, plutoShieldTextCd - dt);
            plutoBossShieldFlash = Math.max(0.0, plutoBossShieldFlash - dt);
            plutoBossRevealT = Math.max(0.0, plutoBossRevealT - dt);
            aresBlindRemaining = Math.max(0.0, aresBlindRemaining - dt);
            updateAresShockwave(arena, st, dt);
            for (int i = 0; i < 2; i++) {
                plutoPanelCd[i] = Math.max(0.0, plutoPanelCd[i] - dt);
                plutoPanelFlash[i] = Math.max(0.0, plutoPanelFlash[i] - dt);
            }

            // Cảnh báo trước đợt tối sập
            double cyc = plutoClock % PLUTO_SURGE_PERIOD;
            if (plutoClock > 5.0 && cyc >= PLUTO_SURGE_PERIOD - PLUTO_SURGE_LEN - 1.0 && !plutoSurgeWarned) {
                plutoSurgeWarned = true;
                floatingTexts.add(new FloatingText(arena.x + arena.width / 2.0, arena.y + 215,
                        "BÓNG TỐI ĐANG DÂNG LÊN...", ACCENT_PURPLE, 1.6));
            }
            if (cyc < 1.0) plutoSurgeWarned = false;

            if (bossPhaseActive) updatePlutoBoss(arena, st, dt);
            updatePlutoSpawner(arena, st, dt);
            updatePlutoDrones(arena, dt);
            updatePlutoBolts(arena, st, dt);
            updatePlutoLasers(dt);
            for (int i = plutoBeams.size() - 1; i >= 0; i--) {
                plutoBeams.get(i).t -= dt;
                if (plutoBeams.get(i).t <= 0) plutoBeams.remove(i);
            }

            // Đủ mục tiêu tiêu diệt -> vào giai đoạn Boss (giống luồng cũ của các chương khác)
            if (plutoPendingBoss && !bossPhaseActive) {
                plutoPendingBoss = false;
                enterBossPhase(arena, st);
            }

            if (finished && !won) return true; // tàu bị phá hủy

            if (plutoStageWon) {
                plutoStageWon = false;
                destroyedCount = st.targetGoal;
                won = true;
                finished = true;
                bullets.clear();
                obstacles.clear();
                plutoDrones.clear();
                plutoLasers.clear();
                plutoBolts.clear();
                completeStage(st.globalIndex);
                return true;
            }
            return false;
        }

        private void updatePlutoBoss(Rectangle arena, StageInfo st, double dt) {
            boolean ares = st.stageInChapter == 4;
            if (!ares) {
                // Shield Carrier trôi ngang
                double minBX = arena.x + 105;
                double maxBX = arena.x + arena.width - 105;
                double amp = Math.max(60.0, (maxBX - minBX) / 2.0 - 40.0);
                bossX = (minBX + maxBX) / 2.0 + Math.sin(plutoClock * 0.55) * amp;
            } else {
                plutoBossExpose = Math.max(0.0, plutoBossExpose - dt);
                plutoBossTeleportTimer -= dt;
                if (plutoBossTeleportTimer <= 0) plutoBossTeleport(arena);
            }

            plutoBossAttackTimer -= dt;
            if (plutoBossAttackTimer <= 0) plutoBossAttack(arena, st, ares);
        }

        private void plutoBossTeleport(Rectangle arena) {
            for (int i = plutoLasers.size() - 1; i >= 0; i--) {
                PlutoLaser l = plutoLasers.get(i);
                if (l.drone == null && l.wind > 0) plutoLasers.remove(i); // hủy tia boss đang ngắm
            }
            spawnSmallExplosion(bossX, plutoBossY, false, true);
            bossX = arena.x + 160 + rng.nextDouble() * Math.max(40.0, arena.width - 320.0);
            spawnSmallExplosion(bossX, plutoBossY, false, true);
            plutoBossTeleportTimer = PLUTO_TELEPORT_INTERVAL;
            plutoBossExpose = PLUTO_EXPOSE_TIME;
            floatingTexts.add(new FloatingText(bossX, plutoBossY - 85,
                    "ARES LỘ DIỆN — KHIÊN TẮT, SÁT THƯƠNG x2!", ACCENT_GOLD, 2.0));
        }

        private void plutoBossAttack(Rectangle arena, StageInfo st, boolean ares) {
            plutoBossAttackCount++;
            if (!ares) {
                // Shield Carrier: 1 tia nhắm người chơi, dồn dập hơn ở các màn sau
                plutoBossAttackTimer = 1.8 - 0.2 * (st.stageInChapter - 1);
                for (int i = -1; i <= 1; i++) plutoLasers.add(newPlutoLaser(null, 0, Math.toRadians(15) * i, true, 16, PLUTO_BOSS_LASER_DMG - 2));
                if (plutoBossAttackCount % 3 == 0) {
                    if (st.stageInChapter == 2) spawnMercuryBossBarriers(arena, 6);
                    else if (st.stageInChapter == 3) spawnJupiterFormation(arena, false, 5);
                }
                return;
            }
            boolean phase2 = bossHp <= bossMaxHp * 0.5;
            if (phase2 && !aresWaveTriggered) {
                aresWaveTriggered = true;
                aresWaveWarning = 1.0; // báo trước 1 giây để người chơi chuẩn bị né
                floatingTexts.add(new FloatingText(bossX, plutoBossY - 88,
                        "ARES ĐANG TÍCH TỤ SÓNG XUNG KÍCH!", ACCENT_PURPLE, 1.8));
            }
            plutoBossAttackTimer = phase2 ? 1.4 : 1.7;
            if (!phase2) {
                // Pha 1: laser nhắm vào người chơi
                for (int i = -1; i <= 1; i++) plutoLasers.add(newPlutoLaser(null, 0, Math.toRadians(15) * i, true, 24, PLUTO_BOSS_LASER_DMG));
            } else if (plutoBossAttackCount % 2 == 0) {
                // Pha 2a: 3 tia song song (thẳng đứng, cố định theo vị trí boss)
                for (int i = -2; i <= 2; i++) {
                    PlutoLaser l = newPlutoLaser(null, i * 115.0, 0, false, 22, PLUTO_BOSS_LASER_DMG);
                    l.angle = Math.PI / 2.0;
                    plutoLasers.add(l);
                }
            } else {
                // Pha 2b: 3 tia tỏa quạt hẹp quanh hướng người chơi
                for (int i = -2; i <= 2; i++) {
                    plutoLasers.add(newPlutoLaser(null, 0, Math.toRadians(13) * i, true, 20, PLUTO_BOSS_LASER_DMG));
                }
            }
        }

        /**
         * [TV4] ARES Core phóng đúng một sóng xung kích khi HP lần đầu xuống dưới 50%.
         * Sóng chạy từ phía boss xuống dưới; người chơi có thể né sang hai bên.
         * Nếu trúng, toàn bộ màn hình tối đen trong vài giây nhưng điều khiển vẫn hoạt động.
         */
        private void updateAresShockwave(Rectangle arena, StageInfo st, double dt) {
            if (st.chapter != 4 || st.stageInChapter != 4 || !bossPhaseActive || finished) return;

            if (aresWaveWarning > 0.0) {
                aresWaveWarning = Math.max(0.0, aresWaveWarning - dt);
                if (aresWaveWarning <= 0.0 && !aresWaveActive) {
                    aresWaveActive = true;
                    aresWaveY = plutoBossY + 58;
                }
            }

            if (!aresWaveActive) return;

            aresWaveY += ARES_WAVE_SPEED * dt;
            if (Math.abs(shipY - aresWaveY) <= 24.0
                    && Math.abs(shipX - bossX) <= ARES_WAVE_HALF_WIDTH) {
                aresWaveActive = false;
                aresBlindRemaining = ARES_BLIND_DURATION;
                floatingTexts.add(new FloatingText(shipX, shipY - 38,
                        "BỊ SÓNG ARES ĐÁNH TRÚNG — MẤT TẦM NHÌN!", ACCENT_PURPLE, 1.8));
            } else if (aresWaveY > arena.y + arena.height + 40) {
                aresWaveActive = false;
            }
        }

        private void drawAresShockwave(Graphics2D g2, Rectangle arena) {
            if (!aresWaveActive) return;
            Shape oldClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Float(arena.x + 1, arena.y + 1,
                    arena.width - 2, arena.height - 2, 14, 14));
            int left = (int) Math.max(arena.x, bossX - ARES_WAVE_HALF_WIDTH);
            int right = (int) Math.min(arena.x + arena.width, bossX + ARES_WAVE_HALF_WIDTH);
            int y = (int) aresWaveY;
            g2.setColor(new Color(168, 85, 247, 65));
            g2.fillRoundRect(left, y - 22, Math.max(0, right - left), 44, 24, 24);
            g2.setColor(new Color(216, 180, 254, 220));
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawLine(left, y - 15, right, y - 15);
            g2.drawLine(left, y + 15, right, y + 15);
            g2.setClip(oldClip);
        }

        private void drawAresBlindness(Graphics2D g2, Rectangle arena) {
            if (aresBlindRemaining <= 0.0 || finished) return;
            // Phủ đen hoàn toàn lên vùng chiến đấu, bao gồm tàu, boss, HUD và đạn.
            g2.setColor(Color.BLACK);
            g2.fillRoundRect(arena.x + 1, arena.y + 1,
                    arena.width - 2, arena.height - 2, 14, 14);
            g2.setFont(new Font("SansSerif", Font.BOLD, 17));
            g2.setColor(new Color(216, 180, 254));
            String msg = "MẤT TẦM NHÌN";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, arena.x + (arena.width - fm.stringWidth(msg)) / 2,
                    arena.y + arena.height / 2 - 8);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            String timer = String.format("Khôi phục sau %.1f giây", aresBlindRemaining);
            FontMetrics fm2 = g2.getFontMetrics();
            g2.drawString(timer, arena.x + (arena.width - fm2.stringWidth(timer)) / 2,
                    arena.y + arena.height / 2 + 20);
        }

        private PlutoLaser newPlutoLaser(PlutoDrone src, double offX, double angleOff, boolean track, double width, int dmg) {
            PlutoLaser l = new PlutoLaser();
            l.drone = src;
            l.offX = offX;
            l.angleOff = angleOff;
            l.track = track;
            l.width = width;
            l.dmg = dmg;
            l.wind = PLUTO_LASER_WINDUP;
            setPlutoLaserOrigin(l);
            l.angle = Math.atan2(shipY - l.oy, shipX - l.ox) + angleOff;
            return l;
        }

        private void setPlutoLaserOrigin(PlutoLaser l) {
            if (l.drone != null) {
                l.ox = l.drone.x;
                l.oy = l.drone.y + 14;
            } else {
                l.ox = bossX + l.offX;
                l.oy = plutoBossY + 26;
            }
        }

        private void updatePlutoSpawner(Rectangle arena, StageInfo st, double dt) {
            plutoSpawnTimer -= dt;
            if (plutoSpawnTimer > 0) return;
            int si = plutoStageIdx(st);
            double interval = PLUTO_DRONE_SPAWN_INTERVAL * (1.0 - 0.07 * si) * (bossPhaseActive ? 1.5 : 1.0);
            plutoSpawnTimer = interval * (0.8 + rng.nextDouble() * 0.4);
            if (plutoDrones.size() >= PLUTO_MAX_DRONES) return;

            double minX = arena.x + 40;
            double maxX = arena.x + arena.width - 40;
            PlutoDrone d = new PlutoDrone();
            if (bossPhaseActive && rng.nextDouble() < PLUTO_LANE_BIAS[si]) {
                // Bay vào "làn" dưới một mảng năng lượng để gây áp lực khi người chơi muốn bắn mảng
                double lx = plutoPanelX(rng.nextInt(2), arena);
                d.x = plutoClamp(lx + (rng.nextDouble() - 0.5) * 80.0, minX, maxX);
            } else {
                d.x = minX + rng.nextDouble() * (maxX - minX);
            }
            d.y = arena.y + 30;
            d.hp = PLUTO_DRONE_HP;
            d.fireTimer = 1.2 + rng.nextDouble() * 1.3;
            d.seed = rng.nextDouble() * 6.0;
            plutoDrones.add(d);
        }

        /** [TV4] Địch cử drone tới chặn mảng pi (mỗi mảng tối đa PLUTO_MAX_GUARDS drone). */
        private void sendPlutoGuard(int pi, Rectangle arena) {
            boolean[] used = new boolean[PLUTO_MAX_GUARDS];
            for (PlutoDrone d : plutoDrones) {
                if (d.guard && !d.dead && d.panelIdx == pi && d.slot >= 0 && d.slot < used.length) used[d.slot] = true;
            }
            int slot = -1;
            for (int i = 0; i < used.length; i++) {
                if (!used[i]) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) return;

            double[][] off = {{0, 95}, {-55, 150}, {55, 150}};
            PlutoDrone d = new PlutoDrone();
            d.guard = true;
            d.panelIdx = pi;
            d.slot = slot;
            d.tx = plutoClamp(plutoPanelX(pi, arena) + off[slot][0], arena.x + 30, arena.x + arena.width - 30);
            d.ty = Math.min(plutoPanelY(arena) + off[slot][1], arena.y + arena.height - 170);
            d.x = plutoClamp(d.tx + (rng.nextDouble() - 0.5) * 200.0, arena.x + 30, arena.x + arena.width - 30);
            d.y = arena.y + 30;
            d.hp = PLUTO_DRONE_HP;
            d.fireTimer = 1.5 + rng.nextDouble();
            d.seed = rng.nextDouble() * 6.0;
            plutoDrones.add(d);
        }

        private void updatePlutoDrones(Rectangle arena, double dt) {
            for (PlutoDrone d : plutoDrones) {
                if (d.dead) continue;
                if (d.hitFlash > 0) d.hitFlash -= dt;

                if (!d.guard) {
                    d.y += PLUTO_DRONE_SPEED * dt; // bay thẳng
                } else if (!d.holding) {
                    double dx = d.tx - d.x;
                    double dy = d.ty - d.y;
                    double dist = Math.hypot(dx, dy);
                    double step = PLUTO_GUARD_SPEED * dt;
                    if (dist <= step) {
                        d.x = d.tx;
                        d.y = d.ty;
                        d.holding = true;
                    } else {
                        d.x += dx / dist * step;
                        d.y += dy / dist * step;
                    }
                } else {
                    d.x = d.tx + Math.sin(plutoClock * 2.0 + d.seed) * 6.0;
                }

                d.fireTimer -= dt;
                if (d.fireTimer <= 0 && d.y > arena.y + 20 && d.y < shipY - 40) {
                    d.fireTimer = PLUTO_DRONE_FIRE_INTERVAL;
                    plutoLasers.add(newPlutoLaser(d, 0, 0, true, 12, PLUTO_DRONE_LASER_DMG));
                }

                if (Math.abs(d.x - shipX) < 26 && Math.abs(d.y - shipY) < 26) {
                    damagePlutoPlayer(PLUTO_DRONE_RAM_DMG);
                    killPlutoDrone(d);
                    continue;
                }
                if (d.y > arena.y + arena.height + 35) d.dead = true;
            }
            plutoDrones.removeIf(pd -> pd.dead);
        }

        private void killPlutoDrone(PlutoDrone d) {
            if (d.dead) return;
            d.dead = true;
            spawnSmallExplosion(d.x, d.y, false, true);
            if (!bossPhaseActive) {
                destroyedCount++;
                if (destroyedCount >= getSelectedStageInfo().targetGoal) plutoPendingBoss = true;
            }
        }

        private void updatePlutoBolts(Rectangle arena, StageInfo st, double dt) {
            Rectangle bossBox = new Rectangle((int) bossX - 68, arena.y + 112, 136, 75);
            for (int i = plutoBolts.size() - 1; i >= 0; i--) {
                PlutoBolt b = plutoBolts.get(i);
                b.y -= PLUTO_ION_SPEED * dt;
                if (b.y < arena.y + 10) {
                    plutoBolts.remove(i);
                    continue;
                }
                boolean consumed = false;

                // 1) Mảng năng lượng (không xuyên) — chỉ có khi đang đánh boss
                if (bossPhaseActive) {
                    for (int pi = 0; pi < 2 && !consumed; pi++) {
                        if (Math.abs(b.x - plutoPanelX(pi, arena)) < 38 && Math.abs(b.y - plutoPanelY(arena)) < 40) {
                            hitPlutoPanel(pi, arena, st);
                            consumed = true;
                        }
                    }
                }

                // 2) Boss (không xuyên): khiên bật -> 0 sát thương; lộ diện -> x2
                if (!consumed && bossPhaseActive && bossBox.contains(b.x, b.y)) {
                    consumed = true;
                    if (plutoBossExposed()) {
                        int dmg = (int) Math.round(plutoIonDamage() * PLUTO_EXPOSE_MULT);
                        bossHitFlash = 3;
                        spawnSmallExplosion(b.x, b.y, false, false);
                        applyPlutoBossDamage(dmg, arena);
                    } else {
                        plutoBossShieldFlash = 0.12;
                        spawnSmallExplosion(b.x, b.y, true, false);
                        if (plutoShieldTextCd <= 0) {
                            floatingTexts.add(new FloatingText(b.x, b.y - 12, "KHIÊN CHẶN ĐẠN!", ACCENT_CYAN, 0.7));
                            plutoShieldTextCd = 0.8;
                        }
                    }
                }

                // 3) Drone (XUYÊN): mỗi tia chỉ gây sát thương 1 lần cho mỗi drone
                if (!consumed) {
                    for (PlutoDrone d : plutoDrones) {
                        if (d.dead || b.hitDrones.contains(d)) continue;
                        if (Math.abs(b.x - d.x) < 20 && Math.abs(b.y - d.y) < 24) {
                            b.hitDrones.add(d);
                            d.hp -= plutoIonDamage();
                            d.hitFlash = 0.12;
                            spawnSmallExplosion(b.x, b.y, false, d.hp <= 0);
                            if (d.hp <= 0) killPlutoDrone(d);
                        }
                    }
                }

                // 4) Thiên thạch / vật cản (không xuyên)
                if (!consumed) {
                    Iterator<Obstacle> oIt = obstacles.iterator();
                    while (oIt.hasNext()) {
                        Obstacle obs = oIt.next();
                        if (!obs.getBounds().contains(b.x, b.y)) continue;
                        consumed = true;
                        if (obs.indestructible) {
                            obs.hitFlash = 0.12;
                            spawnSmallExplosion(b.x, b.y, true, false);
                        } else {
                            obs.hp -= plutoIonDamage();
                            obs.hitFlash = 0.12;
                            boolean isDestroyed = obs.hp <= 0;
                            spawnSmallExplosion(b.x, b.y, false, isDestroyed);
                            if (isDestroyed) {
                                oIt.remove();
                                if (!bossPhaseActive) destroyedCount++;
                                if (!bossPhaseActive && destroyedCount >= st.targetGoal) plutoPendingBoss = true;
                            }
                        }
                        break;
                    }
                }

                if (consumed) plutoBolts.remove(i);
            }
        }

        /** [TV4] Bắn trúng mảng năng lượng: phóng tia xuyên giáp vào boss rồi mảng hồi chiêu. */
        private void hitPlutoPanel(int pi, Rectangle arena, StageInfo st) {
            double px = plutoPanelX(pi, arena);
            double py = plutoPanelY(arena);
            plutoPanelFlash[pi] = 0.2;
            if (plutoPanelCd[pi] > 0) {
                spawnSmallExplosion(px, py, true, false);
                return;
            }
            plutoPanelCd[pi] = PLUTO_PANEL_COOLDOWN;

            PlutoBeam bm = new PlutoBeam();
            bm.x1 = px;
            bm.y1 = py;
            bm.x2 = bossX;
            bm.y2 = plutoBossY;
            plutoBeams.add(bm);

            int dmg = (int) Math.round(bossMaxHp * PLUTO_PANEL_DMG_RATIO[plutoStageIdx(st)]);
            if (plutoBossExposed()) dmg = (int) Math.round(dmg * PLUTO_EXPOSE_MULT);
            plutoBossRevealT = 1.0;
            bossHitFlash = 4;
            spawnSmallExplosion(bossX, plutoBossY, false, false);
            floatingTexts.add(new FloatingText(bossX, plutoBossY - 70, "XUYÊN GIÁP! -" + dmg, ACCENT_CYAN, 1.0));
            applyPlutoBossDamage(dmg, arena);

            // Địch tập trung dần để chặn mảng vừa bị kích hoạt
            int guards = st.stageInChapter >= 3 ? 2 : 1;
            for (int i = 0; i < guards; i++) sendPlutoGuard(pi, arena);
        }

        private void applyPlutoBossDamage(int dmg, Rectangle arena) {
            bossHp = Math.max(0, bossHp - dmg);
            if (bossHp == 0) plutoStageWon = true;
        }

        private void damagePlutoPlayer(int dmg) {
            if (plutoHitInvuln > 0 || finished) return;
            plutoHitInvuln = 0.35;
            shipHp = Math.max(0, shipHp - dmg);
            spawnSmallExplosion(shipX, shipY, false, false);
            if (shipHp == 0) {
                won = false;
                finished = true;
            }
        }

        private void updatePlutoLasers(double dt) {
            for (int i = plutoLasers.size() - 1; i >= 0; i--) {
                PlutoLaser l = plutoLasers.get(i);
                if (l.drone != null && l.drone.dead) { // hạ drone khi đang ngắm -> hủy tia
                    plutoLasers.remove(i);
                    continue;
                }
                setPlutoLaserOrigin(l);
                if (l.wind > 0) {
                    l.wind -= dt;
                    if (l.track && l.wind > PLUTO_LASER_LOCK) {
                        l.angle = Math.atan2(shipY - l.oy, shipX - l.ox) + l.angleOff;
                    }
                    if (l.wind <= 0) l.active = PLUTO_LASER_ACTIVE;
                } else {
                    l.active -= dt;
                    if (!l.hit) {
                        double dx = Math.cos(l.angle);
                        double dy = Math.sin(l.angle);
                        double rx = shipX - l.ox;
                        double ry = shipY - l.oy;
                        double along = rx * dx + ry * dy;
                        double perp = Math.abs(rx * dy - ry * dx);
                        if (along > 0 && perp < l.width / 2.0 + 11.0 && plutoHitInvuln <= 0) {
                            l.hit = true;
                            damagePlutoPlayer(l.dmg);
                        }
                    }
                    if (l.active <= 0) plutoLasers.remove(i);
                }
            }
        }

        // =====================================================================
        // [TV4 - Sao Diêm Vương] VẼ
        // =====================================================================
        private Path2D plutoHex(double cx, double cy, double r) {
            Path2D p = new Path2D.Double();
            for (int i = 0; i < 6; i++) {
                double a = Math.PI / 3.0 * i + Math.PI / 6.0;
                double x = cx + Math.cos(a) * r;
                double y = cy + Math.sin(a) * r;
                if (i == 0) p.moveTo(x, y);
                else p.lineTo(x, y);
            }
            p.closePath();
            return p;
        }

        private void plutoCutHole(Graphics2D m, double x, double y, double r, double strength) {
            int a = (int) (255 * Math.min(1.0, strength));
            RadialGradientPaint rg = new RadialGradientPaint((float) x, (float) y, (float) r,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(0, 0, 0, a), new Color(0, 0, 0, (int) (a * 0.75)), new Color(0, 0, 0, 0)});
            m.setPaint(rg);
            m.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        }

        /**
         * [TV4] Lớp bóng tối: phủ mờ lên hành tinh (hành tinh vẫn nhìn thấy phía sau),
         * khoét vòng sáng quanh tàu. Kẻ địch được vẽ SAU lớp này với độ rõ riêng (plutoVisibility).
         */
        private void drawPlutoVeil(Graphics2D g2, Rectangle arena, StageInfo st) {
            if (arena.width <= 0 || arena.height <= 0) return;
            if (plutoMask == null || plutoMask.getWidth() != arena.width || plutoMask.getHeight() != arena.height) {
                plutoMask = new java.awt.image.BufferedImage(arena.width, arena.height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            }
            double veil = Math.min(0.9, PLUTO_VEIL[plutoStageIdx(st)] + 0.22 * plutoSurgeLevel());
            double r = plutoLightRadius();

            Graphics2D m = plutoMask.createGraphics();
            m.setComposite(AlphaComposite.Src);
            m.setColor(new Color(2, 4, 14, (int) (255 * veil)));
            m.fillRect(0, 0, arena.width, arena.height);
            m.setComposite(AlphaComposite.DstOut);
            plutoCutHole(m, shipX - arena.x, shipY - arena.y, r, 1.0);
            m.dispose();

            Shape prevClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Float(arena.x + 1, arena.y + 1, arena.width - 2, arena.height - 2, 14, 14));
            g2.drawImage(plutoMask, arena.x, arena.y, null);
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(new Color(90, 200, 255, 55));
            double rr = r * 0.82;
            g2.draw(new Ellipse2D.Double(shipX - rr, shipY - rr, rr * 2, rr * 2));
            g2.setClip(prevClip);
        }

        /** [TV4] Vẽ mảng, drone, tia xuyên giáp, laser địch và đạn Ion (các vật tự phát sáng nằm trên lớp bóng tối). */
        private void drawPlutoLayer(Graphics2D g2, Rectangle arena, StageInfo st) {
            Shape prevClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Float(arena.x + 1, arena.y + 1, arena.width - 2, arena.height - 2, 14, 14));
            Composite oldComp = g2.getComposite();

            if (bossPhaseActive) {
                for (int i = 0; i < 2; i++) drawPlutoPanel(g2, arena, i);
            }

            for (PlutoDrone d : plutoDrones) {
                double vis = plutoVisibility(d.x, d.y, d.seed);
                if (d.hitFlash > 0) vis = Math.max(vis, 0.85);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.0, Math.min(1.0, vis))));
                drawPlutoDrone(g2, d);
                g2.setComposite(oldComp);

                // Mắt đỏ: luôn le lói, nháy nhanh khi sắp bắn
                double warn = d.fireTimer < 0.6 ? 1.0 : 0.0;
                int a = (int) (70 + 60 * Math.sin(plutoClock * (5.0 + warn * 18.0) + d.seed) + warn * 100);
                g2.setColor(new Color(255, 60, 60, Math.max(30, Math.min(230, a))));
                g2.fillOval((int) d.x - 3, (int) d.y - 2, 6, 6);
            }

            for (PlutoBeam bm : plutoBeams) drawPlutoBeam(g2, bm);
            for (PlutoLaser l : plutoLasers) drawPlutoLaser(g2, l);
            for (PlutoBolt b : plutoBolts) {
                java.awt.geom.Line2D.Double ln1 = new java.awt.geom.Line2D.Double(b.x, b.y, b.x, b.y + 34);
                g2.setStroke(new BasicStroke(8f));
                g2.setColor(new Color(56, 189, 248, 70));
                g2.draw(ln1);
                g2.setStroke(new BasicStroke(4f));
                g2.setColor(new Color(125, 230, 255));
                g2.draw(new java.awt.geom.Line2D.Double(b.x, b.y, b.x, b.y + 30));
                g2.setStroke(new BasicStroke(1.6f));
                g2.setColor(Color.WHITE);
                g2.draw(new java.awt.geom.Line2D.Double(b.x, b.y, b.x, b.y + 24));
            }

            g2.setComposite(oldComp);
            g2.setClip(prevClip);
        }

        private void drawPlutoDrone(Graphics2D g2, PlutoDrone d) {
            int cx = (int) d.x;
            int cy = (int) d.y;
            int hw = 18;
            int hh = 16;
            int[] xs = {cx - hw, cx, cx + hw, cx};
            int[] ys = {cy - hh / 2, cy + hh, cy - hh / 2, cy - hh};
            g2.setColor(d.hitFlash > 0 ? Color.WHITE : new Color(127, 29, 29));
            g2.fillPolygon(xs, ys, 4);
            g2.setColor(ACCENT_RED);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawPolygon(xs, ys, 4);
            g2.setColor(ACCENT_GOLD);
            g2.fillOval(cx - 4, cy - 4, 8, 8);
            if (d.guard) { // drone chặn mảng có vòng hổ phách
                g2.setColor(new Color(251, 191, 36, 150));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawOval(cx - 24, cy - 24, 48, 48);
            }
        }

        private void drawPlutoPanel(Graphics2D g2, Rectangle arena, int idx) {
            double x = plutoPanelX(idx, arena);
            double y = plutoPanelY(arena);
            boolean ready = plutoPanelCd[idx] <= 0;
            Color c = ready ? new Color(90, 235, 255) : new Color(255, 150, 60);
            double pulse = 0.6 + 0.4 * Math.sin(plutoClock * 4.0 + idx * 1.7);
            int glowA = (int) ((ready ? 90 : 40) * pulse + (plutoPanelFlash[idx] > 0 ? 100 : 0));
            glowA = Math.max(0, Math.min(255, glowA));

            Paint oldPaint = g2.getPaint();
            g2.setPaint(new RadialGradientPaint((float) x, (float) y, 70f, new float[]{0f, 1f},
                    new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), glowA),
                            new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
            g2.fill(new Ellipse2D.Double(x - 70, y - 70, 140, 140));
            g2.setPaint(oldPaint);

            g2.setColor(new Color(40, 46, 80));
            g2.fillRect((int) x - 6, (int) y + 30, 12, 40);

            Path2D hx = plutoHex(x, y, 34);
            g2.setColor(new Color(16, 22, 44));
            g2.fill(hx);
            g2.setStroke(new BasicStroke(3f));
            g2.setColor(c);
            g2.draw(hx);
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), ready ? 190 : 90));
            g2.fill(plutoHex(x, y, 20));

            if (!ready) { // vòng hồi chiêu
                double frac = 1.0 - plutoPanelCd[idx] / PLUTO_PANEL_COOLDOWN;
                g2.setStroke(new BasicStroke(4f));
                g2.setColor(new Color(255, 200, 100, 220));
                g2.draw(new java.awt.geom.Arc2D.Double(x - 42, y - 42, 84, 84, 90, -360 * frac, java.awt.geom.Arc2D.OPEN));
            }

            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.setColor(Color.WHITE);
            String label = idx == 0 ? "A" : "B";
            g2.drawString(label, (int) (x - g2.getFontMetrics().stringWidth(label) / 2.0), (int) y + 5);
        }

        private void drawPlutoBeam(Graphics2D g2, PlutoBeam b) {
            float a = (float) Math.max(0.0, b.t / 0.45);
            java.awt.geom.Line2D.Double ln = new java.awt.geom.Line2D.Double(b.x1, b.y1, b.x2, b.y2);
            g2.setStroke(new BasicStroke(26f * a + 4f));
            g2.setColor(new Color(80, 220, 255, (int) (70 * a)));
            g2.draw(ln);
            g2.setStroke(new BasicStroke(12f * a + 2f));
            g2.setColor(new Color(150, 245, 255, (int) (190 * a)));
            g2.draw(ln);
            g2.setStroke(new BasicStroke(4f * a + 1f));
            g2.setColor(new Color(255, 255, 255, (int) (255 * a)));
            g2.draw(ln);
        }

        private void drawPlutoLaser(Graphics2D g2, PlutoLaser l) {
            double ex = l.ox + Math.cos(l.angle) * 2200;
            double ey = l.oy + Math.sin(l.angle) * 2200;
            java.awt.geom.Line2D.Double ln = new java.awt.geom.Line2D.Double(l.ox, l.oy, ex, ey);
            if (l.wind > 0) {
                // ĐƯỜNG NGẮM phát sáng: nhấp nháy nhanh dần khi sắp bắn (dễ thấy ngay cả trong bóng tối)
                double prog = 1.0 - l.wind / PLUTO_LASER_WINDUP;
                double blink = 0.65 + 0.35 * Math.sin(prog * 50.0);
                g2.setStroke(new BasicStroke(9f));
                g2.setColor(new Color(255, 40, 40, (int) (28 * blink)));
                g2.draw(ln);
                g2.setStroke(new BasicStroke(5f));
                g2.setColor(new Color(255, 60, 60, (int) (55 * blink)));
                g2.draw(ln);
                g2.setStroke(new BasicStroke(1.8f));
                g2.setColor(new Color(255, 120, 110, (int) (140 + 100 * prog)));
                g2.draw(ln);
            } else {
                float w = (float) l.width;
                g2.setStroke(new BasicStroke(w * 1.9f));
                g2.setColor(new Color(255, 50, 40, 80));
                g2.draw(ln);
                g2.setStroke(new BasicStroke(w));
                g2.setColor(new Color(255, 140, 70, 230));
                g2.draw(ln);
                g2.setStroke(new BasicStroke(w * 0.4f));
                g2.setColor(Color.WHITE);
                g2.draw(ln);
            }
        }

        /** [TV4] Vẽ boss Chương 4: Shield Carrier (màn 4-1..4-3) hoặc ARES Core (màn 4-4) cùng thanh máu. */
        private void drawPlutoBoss(Graphics2D g2, Rectangle arena, StageInfo st) {
            boolean ares = st.stageInChapter == 4;
            boolean exposed = plutoBossExposed();
            int cx = (int) bossX;
            int cy = arena.y + 148;

            // Thanh máu (luôn rõ, không bị ẩn trong bóng tối)
            int barW = Math.min(360, arena.width - 140);
            int barX = arena.x + (arena.width - barW) / 2;
            int barY = arena.y + 102;
            g2.setColor(new Color(15, 23, 42, 230));
            g2.fillRoundRect(barX - 3, barY - 3, barW + 6, 20, 8, 8);
            int fillW = (int) ((bossHp / (double) bossMaxHp) * barW);
            g2.setColor(exposed ? ACCENT_GOLD : ACCENT_RED);
            g2.fillRoundRect(barX, barY, fillW, 14, 6, 6);
            g2.setColor(ACCENT_GOLD);
            g2.drawRoundRect(barX, barY, barW, 14, 6, 6);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(Color.WHITE);
            String title = (ares ? "ARES CORE" : "SHIELD CARRIER") + (exposed ? " [KHIÊN TẮT]" : " [KHIÊN BẬT]")
                    + ": " + bossHp + "/" + bossMaxHp;
            g2.drawString(title, barX + 10, barY + 11);
            if (ares) {
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.setColor(exposed ? ACCENT_GOLD : new Color(216, 180, 254));
                String tp = exposed
                        ? String.format("LỘ DIỆN x2 — còn %.1fs", plutoBossExpose)
                        : String.format("Teleport sau %.1fs", plutoBossTeleportTimer);
                g2.drawString(tp, barX + barW + 12, barY + 12);
            }

            // Thân boss: độ rõ theo bóng tối (lộ diện / vừa bị tia xuyên giáp thì hiện rõ)
            double vis = Math.max(0.12, plutoVisibility(bossX, cy, 0.7));
            if (exposed) vis = 1.0;
            vis = Math.max(vis, Math.min(1.0, plutoBossRevealT / 0.5));
            Composite oldComp = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0.0, Math.min(1.0, vis))));

            boolean flash = bossHitFlash > 0;
            if (!ares) {
                g2.setColor(flash ? Color.WHITE : new Color(58, 64, 98));
                g2.fillRoundRect(cx - 70, cy - 22, 140, 44, 20, 20);
                g2.setColor(flash ? Color.WHITE : new Color(90, 100, 150));
                g2.fillOval(cx - 28, cy - 32, 56, 36);
                g2.setColor(new Color(120, 130, 180));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(cx - 70, cy - 22, 140, 44, 20, 20);
            } else {
                double rot = plutoClock * 0.8;
                g2.setColor(flash ? Color.WHITE : new Color(45, 40, 80));
                for (int i = 0; i < 3; i++) {
                    double a = rot + i * Math.PI * 2.0 / 3.0;
                    Path2D prong = new Path2D.Double();
                    prong.moveTo(cx + Math.cos(a) * 20, cy + Math.sin(a) * 20);
                    prong.lineTo(cx + Math.cos(a - 0.3) * 62, cy + Math.sin(a - 0.3) * 62);
                    prong.lineTo(cx + Math.cos(a + 0.3) * 62, cy + Math.sin(a + 0.3) * 62);
                    prong.closePath();
                    g2.fill(prong);
                }
                g2.setColor(flash ? Color.WHITE : new Color(70, 60, 120));
                g2.fillOval(cx - 36, cy - 36, 72, 72);
                g2.setColor(exposed ? new Color(255, 170, 70) : new Color(190, 120, 255));
                g2.setStroke(new BasicStroke(3f));
                g2.drawOval(cx - 44, cy - 44, 88, 88);
                g2.setColor(exposed ? new Color(255, 220, 140) : new Color(150, 90, 230));
                g2.fillOval(cx - 13, cy - 13, 26, 26);
            }

            // Khiên năng lượng (tắt khi ARES lộ diện)
            if (!exposed) {
                double sa = 0.18 + (plutoBossShieldFlash > 0 ? 0.5 : 0.1 * Math.sin(plutoClock * 3.0));
                int sw = ares ? 150 : 186;
                int sh = ares ? 128 : 100;
                g2.setColor(new Color(90, 190, 255, (int) (255 * Math.max(0.0, Math.min(1.0, sa)))));
                g2.fillOval(cx - sw / 2, cy - sh / 2, sw, sh);
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(new Color(130, 220, 255, (int) (255 * Math.max(0.0, Math.min(1.0, sa * 2.5)))));
                g2.drawOval(cx - sw / 2, cy - sh / 2, sw, sh);
            }
            g2.setComposite(oldComp);

            // Lõi le lói: báo vị trí boss trong bóng tối
            double pulse = 0.5 + 0.5 * Math.sin(plutoClock * 3.0);
            g2.setColor(exposed ? new Color(255, 170, 70, (int) (90 + 50 * pulse)) : new Color(150, 110, 255, (int) (60 + 50 * pulse)));
            g2.fillOval(cx - 7, cy - 7, 14, 14);

            // Cảnh báo teleport sắp tới
            if (ares && !exposed && plutoBossTeleportTimer < 1.0 && ((int) (plutoClock * 14.0) % 2 == 0)) {
                g2.setColor(new Color(220, 160, 255, 170));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(cx - 52, cy - 52, 104, 104);
            }
        }

        private void spawnMercuryBossBarriers(Rectangle arena) {
            spawnMercuryBossBarriers(arena, 5 + rng.nextInt(3));
        }

        private void spawnMercuryBossBarriers(Rectangle arena, int count) {
            double left = arena.x + 25, right = arena.x + arena.width - 25;
            double gap = left + rng.nextDouble() * Math.max(1, right - left);
            for (int i = 0; i < count; i++) {
                double x = left + rng.nextDouble() * Math.max(1, right - left);
                if (Math.abs(x - gap) < 55) x = (gap - left > right - gap) ? Math.max(left, gap - 70) : Math.min(right, gap + 70);
                obstacles.add(new Obstacle(x, arena.y + 195 - i * 18, 42, 26,
                        true, false, 1, 0, 149, 0, rng.nextLong()));
            }
        }

        private void updateMatch(double dt) {
            Rectangle arena = getArenaBounds();
            StageInfo st = getSelectedStageInfo();
            updateOverlayControls();
            idleTick += 3.6 * dt;
            planetCloudShift += 16.0 * dt;
            updateSmallExplosions(dt);

            // Nội suy mượt kích thước hành tinh đúng tỷ lệ màn (50% -> 70% -> 85% -> Tràn màn hình)
            double targetZoom = getStagePlanetZoomTarget(st, arena);
            currentPlanetZoom += (targetZoom - currentPlanetZoom) * Math.min(1.0, 5.5 * dt);

            if (!inCombat) {
                updatePreMatchDemo(arena, dt);
                repaint();
                return;
            }

            if (finished) {
                repaint();
                return;
            }

            lastNightSecondsLeft = Math.max(0.0, lastNightSecondsLeft - dt);
            if (radioBannerTimer > 0) {
                radioBannerTimer = Math.max(0.0, radioBannerTimer - dt);
            }

            // Di chuyển của chiến cơ Aurora
            double speedX = 390.0;
            double speedY = 460.0;
            if (aPressed) shipX -= speedX * dt;
            if (dPressed) shipX += speedX * dt;
            if (wPressed) shipY -= speedY * dt;
            if (sPressed) shipY += speedY * dt;

            // Hazard Màn 3 / Sao Mộc: Lực hút nhẹ về giữa màn hình
            double arenaCenterX = arena.x + arena.width / 2.0;
            double arenaCenterY = arena.y + arena.height / 2.0 + 18;
            if (isJupiterMechanics(st)) {
                double dx = arenaCenterX - shipX;
                double dy = arenaCenterY - shipY;
                double dist = Math.hypot(dx, dy);
                if (dist > 8.0) {
                    double baseGravityPull = 54.0;
                    shipX += (dx / dist) * baseGravityPull * dt;
                    shipY += (dy / dist) * baseGravityPull * dt;
                }
            }

            // Cơ chế Tâm Bão của Storm Leviathan: mỗi 15s hút mạnh trong 3s
            if (bossPhaseActive && isJupiterMechanics(st)) {
                if (stormEyePullRemaining > 0) {
                    stormEyePullRemaining -= dt;
                    stormEyeWarning = false;
                    double dx = arenaCenterX - shipX;
                    double dy = arenaCenterY - shipY;
                    double dist = Math.hypot(dx, dy);
                    if (dist > 6.0) {
                        double vortexPull = 235.0;
                        shipX += (dx / dist) * vortexPull * dt;
                        shipY += (dy / dist) * vortexPull * dt;
                    }
                } else {
                    stormEyeCycleTimer += dt;
                    stormEyeWarning = (stormEyeCycleTimer >= 13.5 && stormEyeCycleTimer < 15.0);
                    if (stormEyeCycleTimer >= 15.0) {
                        stormEyeCycleTimer = 0.0;
                        stormEyePullRemaining = 3.0;
                        stormEyeWarning = false;
                        floatingTexts.add(new FloatingText(arenaCenterX, arenaCenterY - 24, "TÂM BÃO KÍCH HOẠT! BAY NGƯỢC RA!", ACCENT_PURPLE, 1.8));
                    }
                }
            }

            shipX = Math.max(arena.x + 26, Math.min(arena.x + arena.width - 26, shipX));
            shipY = Math.max(arena.y + 106, Math.min(arena.y + arena.height - 30, shipY));

            if (fireCooldown > 0) fireCooldown -= dt;
            if (shootPressed) fireBullet();

            // [TV4] Sao Diêm Vương: toàn bộ cơ chế Chương 4 (bóng tối, khiên + mảng năng lượng, drone, laser, boss)
            if (isPlutoMechanics(st) && updatePlutoCombat(arena, st, dt)) {
                repaint();
                return;
            }

            // Cập nhật Boss hoặc Sóng quái Drone
            if (bossPhaseActive) {
                if (bossHitFlash > 0) bossHitFlash--;
                // [TV4] Chương 4: vị trí boss do updatePlutoBoss điều khiển (lướt ngang / teleport)
                if (!isPlutoMechanics(st) && !isAcidHydraStage(st)) {
                    double bossSpeed = 145.0 + (st.chapter - 1) * 28.0;
                    bossX += bossDir * bossSpeed * dt;
                    if (bossX > arena.x + arena.width - 105) bossDir = -1;
                    if (bossX < arena.x + 105) bossDir = 1;
                }

                boolean isPhase2 = (bossHp <= bossMaxHp * 0.5);
                bossPrimaryAttackTimer -= dt;
                bossAimedAttackTimer -= dt;

                if (isAcidHydraStage(st)) {
                    // [TV2] Màn 2-4: Acid Hydra tấn công bằng tên lửa tự dẫn từ 3 đầu
                    updateAcidHydraAttacks(arena, dt);
                } else if (isPlutoMechanics(st)) {
                    // [TV4] Chương 4: boss tấn công bằng laser, đã xử lý trong updatePlutoCombat
                } else if (st.chapter == 2) {
                    if (bossPrimaryAttackTimer <= 0) {
                        if (venusBurstRemaining == 0) venusBurstRemaining = st.stageInChapter == 4 ? 4 : st.stageInChapter == 3 ? 3 + rng.nextInt(3) : (st.stageInChapter == 2 ? 3 : 2);
                        int count = st.stageInChapter == 4 ? 4 : st.stageInChapter == 1 ? 2 : 3;
                        double y = arena.y + 175;
                        double aim = Math.atan2(shipY - y, shipX - bossX);
                        for (int i = 0; i < count; i++) {
                            double a = aim + Math.toRadians((i - (count - 1) / 2.0) * 14);
                            bullets.add(new Bullet(bossX, y, Math.cos(a) * VENUS_ENEMY_MISSILE_SPEED,
                                    Math.sin(a) * VENUS_ENEMY_MISSILE_SPEED, HYDRA_MISSILE_DAMAGE,
                                    new Color(190,242,100), 9,9,true, VENUS_MISSILE_LIFETIME,
                                    Math.toRadians(VENUS_ENEMY_MISSILE_TURN_DEG)));
                        }
                        bossPrimaryAttackTimer = --venusBurstRemaining > 0 ? 0.3 : (st.stageInChapter == 1 ? 2.0 : st.stageInChapter == 2 ? 1.2 : st.stageInChapter == 3 ? 0.8 : 0.5);
                    }
                } else if ((st.chapter == 1 && st.stageInChapter >= 2) || st.chapter == 3) {
                    if (bossPrimaryAttackTimer <= 0) {
                        if ((st.stageInChapter >= 2) && mercuryBurstRemaining == 0) {
                            mercuryBurstRemaining = st.stageInChapter == 2 ? 2 : 2 + rng.nextInt(4);
                            if (st.stageInChapter == 4) {
                                if (hydraBarrierSkipBursts > 0) {
                                    hydraBarrierSkipBursts--;
                                    hydraBarrierWavesRemaining = 0;
                                } else {
                                    hydraBarrierWavesRemaining = st.chapter == 1 ? 2 : 1 + rng.nextInt(2);
                                    hydraBarrierSkipBursts = st.chapter == 1 ? 2 : 3;
                                }
                            }
                        }
                        int halfFan = st.chapter == 3 ? 2 : 1;
                        for (int i = -halfFan; i <= halfFan; i++) {
                            double angle = Math.toRadians(i * 16.0);
                            bullets.add(new Bullet(bossX + i * 21, arena.y + 175,
                                    Math.sin(angle) * 320, Math.cos(angle) * 320,
                                    i == 0 ? 18 : 15, st.chapter == 3 ? ACCENT_CYAN : (i == 0 ? ACCENT_PURPLE : ACCENT_RED),
                                    8, 16, true, false, false));
                        }
                        if (st.stageInChapter == 4 && hydraBarrierWavesRemaining > 0) {
                            if (st.chapter == 3) spawnJupiterFormation(arena, false, 5);
                            else spawnMercuryBossBarriers(arena, 6);
                            hydraBarrierWavesRemaining--;
                        }
                        if ((st.stageInChapter >= 2) && --mercuryBurstRemaining > 0) {
                            bossPrimaryAttackTimer = isPhase2 ? 0.18 : 0.25;
                        } else {
                            mercuryBurstRemaining = 0;
                            bossPrimaryAttackTimer = isPhase2 ? 0.72 : 0.95;
                        }
                    }
                } else {
                    if (bossPrimaryAttackTimer <= 0) {
                        bossPrimaryAttackTimer = isPhase2 ? 0.72 : 0.95;
                        bullets.add(new Bullet(bossX, arena.y + 175, 0, 320, 18, ACCENT_PURPLE, 8, 16, true, false, false));
                        bullets.add(new Bullet(bossX - 42, arena.y + 165, -85, 295, 15, ACCENT_RED, 7, 14, true, false, false));
                        bullets.add(new Bullet(bossX + 42, arena.y + 165, 85, 295, 15, ACCENT_RED, 7, 14, true, false, false));
                    }
                }
            } else {
                spawnTimer += dt;
                double waveInterval = isJupiterMechanics(st)
                        ? (st.stageInChapter == 1 ? 1.5 : st.stageInChapter == 2 ? 1.5 : st.stageInChapter == 3 ? 1.2 : 1.0)
                        : isVenusMechanics(st)
                        ? (st.stageInChapter == 1 ? 2.0 : st.stageInChapter == 2 ? 1.7 : st.stageInChapter == 3 ? 1.5 : 1.3)
                        : isPlutoMechanics(st)
                        ? (st.stageInChapter == 1 ? 2.0 : st.stageInChapter == 2 ? 1.5 : st.stageInChapter == 3 ? 1.2 : 1.0)
                        : (st.globalIndex == 1 ? 1.65 : 0.95);
                if (spawnTimer >= waveInterval) {
                    spawnTimer = 0;
                    spawnWave(arena, false);
                }
            }

            Rectangle shipHitbox = new Rectangle((int) shipX - 13, (int) shipY - 13, 26, 26);
            Rectangle bossHitbox = new Rectangle((int) bossX - 68, arena.y + 112, 136, 75);
            Rectangle bossCoreWeakpoint = new Rectangle((int) bossX - 18, arena.y + 132, 36, 36);
            // [TV2] true khi đang đánh Acid Hydra ở màn 2-4
            boolean hydraBoss = bossPhaseActive && isAcidHydraStage(st) && !hydraHeads.isEmpty();
            if (hydraBoss) {
                for (HydraHead h : hydraHeads) {
                    if (h.shieldTextCooldown > 0) h.shieldTextCooldown -= dt;
                }
            }

            boolean stageJustWon = false;

            Iterator<Bullet> bIt = bullets.iterator();
            while (bIt.hasNext()) {
                Bullet b = bIt.next();

                // [TV2] Tên lửa có thời gian sống: hết thời gian thì tự hủy.
                // Đạn cũ có life = -1 nên không đi vào nhánh này.
                if (b.life >= 0) {
                    b.life -= dt;
                    if (b.life <= 0) {
                        bIt.remove();
                        continue;
                    }
                }

                // [TV2] Tên lửa của ĐỊCH: bám theo tàu người chơi với tốc độ quay giới hạn.
                // Chỉ đạn tạo bằng constructor mới (turnRate > 0) mới đi vào nhánh này.
                if (b.fromEnemy && b.homing && b.turnRate > 0) {
                    steerMissile(b, shipX, shipY, dt);
                }

                if (!b.fromEnemy && b.homing) {
                    double targetX = bossPhaseActive ? bossX : -1;
                    double targetY = bossPhaseActive ? (arena.y + 148) : -1;
                    if (hydraBoss) {
                        // [TV2] Acid Hydra: nhắm vào đầu gần nhất gây sát thương được
                        HydraHead th = findNearestDamageableHydraHead(b.x, b.y, arena);
                        if (th != null) {
                            targetX = getHydraHeadX(th, arena);
                            targetY = getHydraHeadY(th, arena);
                        }
                    }
                    if (!bossPhaseActive) {
                        double bestDist = Double.MAX_VALUE;
                        for (Obstacle obs : obstacles) {
                            if (!obs.indestructible) {
                                double d = Math.hypot(obs.x - b.x, obs.y - b.y);
                                if (d < bestDist) {
                                    bestDist = d;
                                    targetX = obs.x;
                                    targetY = obs.y;
                                }
                            }
                        }
                    }
                    if (isPlutoMechanics(st)) {
                        // [TV4] Chương 4: tên lửa tự dẫn ưu tiên drone gần nhất
                        double bestPd = Double.MAX_VALUE;
                        for (PlutoDrone pd : plutoDrones) {
                            if (pd.dead) continue;
                            double dd = Math.hypot(pd.x - b.x, pd.y - b.y);
                            if (dd < bestPd) {
                                bestPd = dd;
                                targetX = pd.x;
                                targetY = pd.y;
                            }
                        }
                    }
                    if (targetX > 0) {
                        if (b.turnRate > 0) {
                            // [TV2] Tên lửa người chơi ở Sao Kim: quay có giới hạn
                            steerMissile(b, targetX, targetY, dt);
                        } else {
                            // Code cũ: bẻ hướng gần như tức thì (giữ nguyên cho các màn khác)
                            double desired = Math.atan2(targetY - b.y, targetX - b.x);
                            double spd = Math.hypot(b.vx, b.vy);
                            b.vx += (Math.cos(desired) * spd - b.vx) * Math.min(1.0, 6.0 * dt);
                            b.vy += (Math.sin(desired) * spd - b.vy) * Math.min(1.0, 6.0 * dt);
                        }
                    }
                }

                b.x += b.vx * dt;
                b.y += b.vy * dt;
                b.traveledDist += Math.hypot(b.vx * dt, b.vy * dt);

                if (b.y < arena.y + 10 || b.y > arena.y + arena.height - 8 || b.x < arena.x + 6 || b.x > arena.x + arena.width - 6) {
                    bIt.remove();
                    continue;
                }

                if (b.fromEnemy) {
                    if (shipHitbox.contains(b.x, b.y)) {
                        bIt.remove();
                        shipHp = Math.max(0, shipHp - b.damage);
                        if (shipHp == 0) {
                            won = false;
                            finished = true;
                            break;
                        }
                    }
                    continue;
                }

                int effectiveDamage = b.getEffectiveDamage();

                if (isPlutoMechanics(st)) {
                    // [TV4] Chương 4: đạn thường (Plasma / Homing / Scatter) va chạm theo luật Sao Diêm Vương
                    if (handlePlutoPlayerBullet(b, effectiveDamage, arena, st)) {
                        bIt.remove();
                    }
                    continue;
                }

                if (hydraBoss) {
                    // [TV2] Acid Hydra: chỉ 3 đầu có vùng va chạm, đạn trúng thân thì bay xuyên qua
                    HydraHead hitHead = findHydraHeadAt(b.x, b.y, arena);
                    if (hitHead != null) {
                        bIt.remove();
                        applyHydraHeadHit(hitHead, b.x, b.y, effectiveDamage);

                        if (bossHp == 0) {
                            destroyedCount = st.targetGoal;
                            won = true;
                            finished = true;
                            stageJustWon = true;
                            break;
                        }
                        continue;
                    }
                }

                if (!hydraBoss && bossPhaseActive && bossHitbox.contains(b.x, b.y)) {
                    bIt.remove();
                    boolean hitWeakpoint = bossCoreWeakpoint.contains(b.x, b.y);
                    int finalDmg = hitWeakpoint ? effectiveDamage * 2 : effectiveDamage;
                    bossHp = Math.max(0, bossHp - finalDmg);
                    bossHitFlash = 3;
                    spawnSmallExplosion(b.x, b.y, false, bossHp == 0);

                    if (hitWeakpoint) {
                        floatingTexts.add(new FloatingText(b.x, b.y - 10, "LÕI x2! -" + finalDmg, ACCENT_GOLD, 0.7));
                    }
                    if (bossHp == 0) {
                        destroyedCount = st.targetGoal;
                        won = true;
                        finished = true;
                        stageJustWon = true;
                        break;
                    }
                    continue;
                }

                boolean consumed = false;
                Iterator<Obstacle> oIt = obstacles.iterator();
                while (oIt.hasNext()) {
                    Obstacle obs = oIt.next();
                    if (obs.getBounds().contains(b.x, b.y)) {
                        consumed = true;
                        if (obs.indestructible) {
                            obs.hitFlash = 0.12;
                            spawnSmallExplosion(b.x, b.y, true, false);
                        } else {
                            obs.hp -= effectiveDamage;
                            obs.hitFlash = 0.12;
                            boolean isDestroyed = obs.hp <= 0;
                            spawnSmallExplosion(b.x, b.y, false, isDestroyed);
                            if (isDestroyed) {
                                oIt.remove();
                                if (!bossPhaseActive) destroyedCount++;
                                if (!bossPhaseActive && destroyedCount >= st.targetGoal) {
                                    enterBossPhase(arena, st);
                                }
                            }
                        }
                        break;
                    }
                }
                if (consumed) {
                    bIt.remove();
                }
                if (bossPhaseActive && !obstacles.isEmpty() && !((st.chapter == 1 || st.chapter == 3) && st.stageInChapter == 4)) {
                    break;
                }
            }

            if (stageJustWon) {
                bullets.clear();
                obstacles.clear();
                completeStage(st.globalIndex);
                repaint();
                return;
            }

            if (!finished && (!bossPhaseActive || ((st.chapter == 1 || st.chapter == 3) && st.stageInChapter == 4) || (st.chapter == 4 && (st.stageInChapter == 2 || st.stageInChapter == 3)))) {
                Iterator<Obstacle> oIt = obstacles.iterator();
                while (oIt.hasNext()) {
                    Obstacle obs = oIt.next();
                    obs.x += obs.vx * dt;
                    obs.y += obs.vy * dt;
                    obs.angle += obs.rotSpeed * dt;
                    if (obs.hitFlash > 0) obs.hitFlash -= dt;

                    if (obs.isDrone) {
                        boolean venusDrone = isVenusMechanics(st);

                        // [TV2] Sao Kim: drone bay zigzag (đổi chiều ngang theo chu kỳ)
                        if (venusDrone) {
                            obs.zigzagTimer += dt;
                            if (obs.zigzagTimer >= VENUS_DRONE_ZIGZAG_INTERVAL) {
                                obs.zigzagTimer = 0;
                                obs.vx = -obs.vx;
                            }
                        }

                        if (obs.x < arena.x + 36) {
                            obs.x = arena.x + 36;
                            obs.vx = Math.abs(obs.vx);
                        } else if (obs.x > arena.x + arena.width - 36) {
                            obs.x = arena.x + arena.width - 36;
                            obs.vx = -Math.abs(obs.vx);
                        }

                        if (venusDrone) {
                            // [TV2] Sao Kim: bắn tên lửa tự dẫn, mỗi drone tối đa 1 quả cùng lúc
                            updateVenusDroneFire(obs, dt);
                        } else {
                            // Các màn khác: giữ nguyên code bắn 3 viên tỏa quạt
                            obs.fireTimer -= dt;
                            if (obs.fireTimer <= 0 && obs.y < shipY - 60) {
                                obs.fireTimer = 2.1;
                                double[] fanDeg = {-18, 0, 18};
                                for (double deg : fanDeg) {
                                    double rad = Math.toRadians(deg);
                                    bullets.add(new Bullet(
                                            obs.x,
                                            obs.y + 14,
                                            Math.sin(rad) * 235.0,
                                            Math.cos(rad) * 235.0,
                                            14,
                                            ACCENT_RED,
                                            7, 13, true, false, false
                                    ));
                                }
                            }
                        }
                    }

                    if (obs.getBounds().intersects(shipHitbox)) {
                        oIt.remove();
                        spawnSmallExplosion(obs.x, obs.y, obs.indestructible, true);
                        shipHp = Math.max(0, shipHp - (obs.indestructible ? 25 : 20));
                        if (shipHp == 0) {
                            won = false;
                            finished = true;
                            break;
                        }
                    } else if (obs.y > arena.y + arena.height + 35) {
                        oIt.remove();
                    }
                }
            }

            repaint();
        }

        /**
         * Vẽ hành tinh riêng biệt cho từng chương:
         * - Chương 1: Sao Thủy (Mercury - đá xám bạc + khe dung nham nóng)
         * - Chương 2: Sao Kim (Venus - khí quyển mây axit vàng cam cuộn xoáy)
         * - Chương 3: Sao Mộc (Jupiter - các dải mây khí khổng lồ + Mắt Bão Đỏ Lớn)
         * - Chương 4: Sao Diêm Vương (Pluto - băng giá xanh tím + đồng bằng trái tim Sputnik)
         * Phóng to theo màn trong chương: Màn 1 (50%), Màn 2 (70%), Màn 3 (85%), Màn 4 (Tràn màn hình)
         */
        private void drawCenterArenaPlanet(Graphics2D g2, Rectangle arena, StageInfo st) {
            Shape prevClip = g2.getClip();
            // Giới hạn vùng vẽ hành tinh gọn bên trong khung chiến đấu
            g2.setClip(new RoundRectangle2D.Float(arena.x + 1, arena.y + 1, arena.width - 2, arena.height - 2, 14, 14));

            int cx = arena.x + arena.width / 2;
            int cy = arena.y + arena.height / 2 + 16;
            double refR = Math.min(arena.width, arena.height) * 0.42;
            int r = Math.max(36, (int) Math.round(refR * currentPlanetZoom));

            // Khi tiến sát tràn màn hình ở Màn 4, hạ nhẹ tâm cầu để hiện rõ chân trời bề mặt hành tinh
            if (currentPlanetZoom > 1.25) {
                double t = Math.min(1.0, (currentPlanetZoom - 1.25) / 1.1);
                cy += (int) (arena.height * 0.16 * t);
            }

            int chapter = st.chapter;

            // Hiệu ứng sóng trọng trường Sao Mộc / Tâm Bão
            if (isJupiterMechanics(st) && inCombat) {
                int waveCount = stormEyePullRemaining > 0 ? 4 : 2;
                int maxWaveR = (int) Math.min(Math.max(arena.width, arena.height) * 0.55, Math.max(120, r * 1.45));
                for (int i = 0; i < waveCount; i++) {
                    double phaseRing = ((idleTick * 0.25) + i / (double) waveCount) % 1.0;
                    int ringR = (int) (maxWaveR * (1.0 - phaseRing * 0.68));
                    int alpha = stormEyePullRemaining > 0 ? (int) (95 * phaseRing) : (int) (36 * phaseRing);
                    g2.setColor(stormEyePullRemaining > 0
                            ? new Color(192, 132, 252, alpha)
                            : new Color(251, 146, 60, alpha));
                    g2.setStroke(new BasicStroke(stormEyePullRemaining > 0 ? 2.2f : 1.3f));
                    g2.drawOval(cx - ringR, cy - ringR, ringR * 2, ringR * 2);
                }
            }

            // Hào quang khí quyển riêng theo từng hành tinh
            if (glowEffectsEnabled && currentPlanetZoom < 2.1) {
                int haloR = (int) (r * 1.22 + Math.sin(idleTick * 1.5) * 2);
                Color haloCol;
                if (chapter == 1) haloCol = new Color(251, 146, 60, 26);       // Sao Thủy: hào quang nhiệt mặt trời
                else if (chapter == 2) haloCol = new Color(250, 204, 21, 30);  // Sao Kim: khí quyển vàng axit
                else if (chapter == 3) haloCol = new Color(234, 154, 84, 28);  // Sao Mộc: khí quyển cam ấm
                else haloCol = new Color(56, 189, 248, 24);                    // Sao Diêm Vương: sương băng lạnh
                g2.setColor(haloCol);
                g2.fillOval(cx - haloR, cy - haloR, haloR * 2, haloR * 2);
            }

            AffineTransform oldTx = g2.getTransform();

            // Vành bụi phía sau (chỉ vẽ cho Sao Mộc - Chương 3 khi chưa tràn màn hình)
            if (chapter == 3 && currentPlanetZoom < 1.8) {
                g2.translate(cx, cy);
                g2.rotate(Math.toRadians(-16));
                g2.setColor(new Color(253, 186, 116, 75));
                g2.setStroke(new BasicStroke((float) Math.max(2.5, 4.5 * currentPlanetZoom)));
                g2.drawArc((int) (-r * 1.62), (int) (-r * 0.34), (int) (r * 3.24), (int) (r * 0.68), 0, 180);
                g2.setTransform(oldTx);
            }

            // Màu nền khối cầu riêng biệt cho từng hành tinh
            GradientPaint bodyGrad;
            if (chapter == 1) {
                // Chương 1: Sao Thủy (Đá bazan xám bạc + ánh nung mặt trời)
                bodyGrad = new GradientPaint(cx - r, cy - r, new Color(203, 213, 225, 220),
                        cx + r, cy + r, new Color(51, 41, 46, 235));
            } else if (chapter == 2) {
                // Chương 2: Sao Kim (Mây axit vàng rực + cam hổ phách)
                bodyGrad = new GradientPaint(cx - r, cy - r, new Color(253, 224, 71, 220),
                        cx + r, cy + r, new Color(146, 64, 14, 235));
            } else if (chapter == 3) {
                // Chương 3: Sao Mộc (Khí khổng lồ kem - cam - nâu đỏ)
                bodyGrad = new GradientPaint(cx - r, cy - r, new Color(245, 178, 108, 225),
                        cx + r, cy + r, new Color(112, 48, 24, 235));
            } else {
                // Chương 4: Sao Diêm Vương (Băng nitơ xanh nhạt + đêm tím thẫm)
                bodyGrad = new GradientPaint(cx - r, cy - r, new Color(186, 230, 253, 215),
                        cx + r, cy + r, new Color(30, 27, 75, 238));
            }

            g2.setPaint(bodyGrad);
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);

            // Cắt chi tiết bề mặt nằm gọn trong đĩa hành tinh (và trong khung arena)
            Shape planetDisk = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
            java.awt.geom.Area surfaceClip = new java.awt.geom.Area(new RoundRectangle2D.Float(arena.x + 1, arena.y + 1, arena.width - 2, arena.height - 2, 14, 14));
            surfaceClip.intersect(new java.awt.geom.Area(planetDisk));
            g2.setClip(surfaceClip);

            int shift = (int) (planetCloudShift % (Math.max(1, r * 2)));

            if (chapter == 1) {
                // CHI TIẾT SAO THỦY: Miệng hố va chạm (craters) & khe nứt dung nham đỏ cam
                g2.setColor(new Color(71, 85, 105, 130));
                g2.fillOval(cx - (int) (r * 0.55), cy - (int) (r * 0.35), (int) (r * 0.42), (int) (r * 0.36));
                g2.fillOval(cx + (int) (r * 0.15), cy - (int) (r * 0.12), (int) (r * 0.48), (int) (r * 0.42));
                g2.fillOval(cx - (int) (r * 0.25), cy + (int) (r * 0.24), (int) (r * 0.36), (int) (r * 0.30));

                g2.setColor(new Color(226, 232, 240, 95));
                g2.setStroke(new BasicStroke(Math.max(1.5f, r / 75f)));
                g2.drawOval(cx - (int) (r * 0.55), cy - (int) (r * 0.35), (int) (r * 0.42), (int) (r * 0.36));
                g2.drawOval(cx + (int) (r * 0.15), cy - (int) (r * 0.12), (int) (r * 0.48), (int) (r * 0.42));

                // Khe nứt nhiệt dung nham phát sáng
                g2.setColor(new Color(249, 115, 22, 145));
                g2.setStroke(new BasicStroke(Math.max(2f, r / 65f)));
                g2.drawPolyline(
                        new int[]{cx - r / 2, cx - r / 6, cx + r / 8, cx + r / 2},
                        new int[]{cy + r / 6, cy + r / 12, cy + r / 4, cy + r / 7},
                        4
                );
            } else if (chapter == 2) {
                // CHI TIẾT SAO KIM: Các lớp mây axit cuộn xoáy vàng lục & tia chớp
                g2.setColor(new Color(254, 249, 195, 95));
                g2.fillRoundRect(cx - r + shift - r, cy - (int) (r * 0.48), r * 2, Math.max(10, r / 4), 28, 28);
                g2.fillRoundRect(cx - r + shift + r, cy - (int) (r * 0.48), r * 2, Math.max(10, r / 4), 28, 28);

                g2.setColor(new Color(163, 230, 53, 65));
                g2.fillRoundRect(cx - r - shift / 2, cy - (int) (r * 0.05), r * 2, Math.max(12, r / 4), 28, 28);

                g2.setColor(new Color(217, 119, 6, 115));
                g2.fillRoundRect(cx - r + shift / 2 - r, cy + (int) (r * 0.32), r * 2, Math.max(10, r / 5), 24, 24);
                g2.fillRoundRect(cx - r + shift / 2 + r, cy + (int) (r * 0.32), r * 2, Math.max(10, r / 5), 24, 24);

                if (Math.sin(idleTick * 4.5) > 0.85) {
                    g2.setColor(new Color(254, 252, 232, 165));
                    g2.fillOval(cx - r / 4, cy - r / 5, r / 3, r / 4);
                }
            } else if (chapter == 3) {
                // CHI TIẾT SAO MỘC: Các dải mây sọc ngang + Mắt Bão Đỏ Lớn
                g2.setColor(new Color(254, 243, 199, 95));
                g2.fillRect(cx - r, cy - (int) (r * 0.56), r * 2, Math.max(8, r / 6));
                g2.setColor(new Color(180, 83, 9, 125));
                g2.fillRect(cx - r, cy - (int) (r * 0.20), r * 2, Math.max(10, r / 5));
                g2.setColor(new Color(253, 186, 116, 85));
                g2.fillRect(cx - r, cy + (int) (r * 0.24), r * 2, Math.max(8, r / 6));
                g2.setColor(new Color(124, 45, 18, 110));
                g2.fillRect(cx - r, cy + (int) (r * 0.52), r * 2, Math.max(8, r / 7));

                // Mắt Bão Đỏ Lớn (Great Red Spot)
                int spotX = cx - r + shift;
                int spotY = cy + (int) (r * 0.20);
                int spotW = Math.max(20, (int) (r * 0.44));
                int spotH = Math.max(12, (int) (r * 0.26));
                g2.setColor(new Color(220, 38, 38, 185));
                g2.fillOval(spotX - spotW / 2, spotY - spotH / 2, spotW, spotH);
                g2.setColor(new Color(254, 202, 202, 140));
                g2.setStroke(new BasicStroke(Math.max(1.5f, r / 85f)));
                g2.drawOval(spotX - spotW / 2, spotY - spotH / 2, spotW, spotH);
            } else {
                // CHI TIẾT SAO DIÊM VƯƠNG: Vùng băng sáng Tombaugh Regio & địa hình băng tối Cthulhu
                g2.setColor(new Color(224, 242, 254, 115));
                g2.fillOval(cx - (int) (r * 0.18), cy - (int) (r * 0.18), (int) (r * 0.42), (int) (r * 0.45));
                g2.fillOval(cx + (int) (r * 0.08), cy - (int) (r * 0.15), (int) (r * 0.40), (int) (r * 0.44));

                g2.setColor(new Color(15, 23, 42, 130));
                g2.fillRoundRect(cx - (int) (r * 0.72), cy + (int) (r * 0.14), (int) (r * 0.75), (int) (r * 0.28), 32, 32);

                g2.setColor(new Color(125, 211, 252, 95));
                g2.setStroke(new BasicStroke(Math.max(1.5f, r / 70f)));
                g2.drawLine(cx - r / 2, cy - r / 3, cx + r / 3, cy + r / 4);
                g2.drawLine(cx - r / 4, cy + r / 2, cx + r / 2, cy - r / 6);
            }

            // Đổ bóng bán cầu đêm (giảm nhẹ khi Màn 4 tràn màn hình để thấy rõ bề mặt hành tinh)
            int shadowAlpha = currentPlanetZoom > 1.8 ? 65 : 115;
            g2.setColor(new Color(5, 8, 20, shadowAlpha));
            g2.fillArc(cx - r, cy - r, r * 2, r * 2, -85, 175);

            // Khôi phục clip về toàn bộ khung arena để vẽ viền ngoài và vành đai phía trước
            g2.setClip(new RoundRectangle2D.Float(arena.x + 1, arena.y + 1, arena.width - 2, arena.height - 2, 14, 14));

            Color rimColor = (chapter == 1) ? new Color(251, 146, 60, 145)
                    : (chapter == 2) ? new Color(253, 224, 71, 145)
                    : (chapter == 3) ? new Color(253, 186, 116, 140)
                    : new Color(125, 211, 252, 135);
            g2.setColor(rimColor);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(cx - r, cy - r, r * 2, r * 2);

            if (chapter == 3 && currentPlanetZoom < 1.8) {
                g2.translate(cx, cy);
                g2.rotate(Math.toRadians(-16));
                g2.setColor(new Color(254, 215, 170, 125));
                g2.setStroke(new BasicStroke((float) Math.max(2.0, 4.0 * currentPlanetZoom)));
                g2.drawArc((int) (-r * 1.62), (int) (-r * 0.34), (int) (r * 3.24), (int) (r * 0.68), 180, 180);
                g2.setTransform(oldTx);
            }

            // Lớp phủ tối nhẹ trên Màn 4 tràn màn hình để đạn và phi thuyền vẫn nổi bật rõ nét
            if (currentPlanetZoom > 1.8) {
                g2.setColor(new Color(6, 10, 24, 88));
                g2.fillRect(arena.x, arena.y, arena.width, arena.height);
            }

            g2.setClip(prevClip);
        }

        /**
         * [TV2] Vẽ mây axit trôi ngang ở Sao Kim, che mờ khoảng 25% khung chơi.
         * Chỉ là lớp vẽ: không ảnh hưởng va chạm hay logic. Chuyển động dựa trên
         * biến planetCloudShift có sẵn (tăng đều theo thời gian), không thêm trạng thái mới.
         */
        private void drawAcidClouds(Graphics2D g2, Rectangle arena) {
            Shape oldClip = g2.getClip();
            g2.clip(new RoundRectangle2D.Float(arena.x + 1, arena.y + 1, arena.width - 2, arena.height - 2, 14, 14));

            // Dải mây nằm giữa thanh máu boss (trên) và vùng tàu người chơi (dưới)
            double bandTop = arena.y + 125;
            double bandH = Math.max(60, arena.height - 125 - 150);

            for (int i = 0; i < VENUS_CLOUDS.length; i++) {
                double[] c = VENUS_CLOUDS[i]; // {vị trí dọc (0..1), rộng (tỉ lệ khung), cao (px), tốc độ trôi, lệch pha}
                double w = arena.width * c[1] * VENUS_CLOUD_SCALE;
                double h = c[2] * VENUS_CLOUD_SCALE;
                double span = arena.width + w;
                double x = arena.x - w + ((c[4] * span + planetCloudShift * c[3]) % span);
                double y = bandTop + c[0] * bandH - h / 2 + Math.sin(idleTick * 0.35 + i * 1.7) * 6;

                // Ghép nhiều hình elip thành 1 đám mây (dùng Area để chỗ chồng nhau không bị đậm hơn)
                java.awt.geom.Area cloud = new java.awt.geom.Area(new Ellipse2D.Double(x, y + h * 0.30, w, h * 0.70));
                cloud.add(new java.awt.geom.Area(new Ellipse2D.Double(x + w * 0.08, y + h * 0.08, w * 0.42, h * 0.80)));
                cloud.add(new java.awt.geom.Area(new Ellipse2D.Double(x + w * 0.36, y, w * 0.38, h * 0.85)));
                cloud.add(new java.awt.geom.Area(new Ellipse2D.Double(x + w * 0.60, y + h * 0.15, w * 0.34, h * 0.75)));

                g2.setColor(new Color(202, 186, 64, 165));   // vàng lưu huỳnh đục
                g2.fill(cloud);
                g2.setColor(new Color(236, 226, 140, 60));   // viền sáng phía trên
                g2.fill(new Ellipse2D.Double(x + w * 0.2, y + h * 0.12, w * 0.5, h * 0.3));
            }
            g2.setClip(oldClip);
        }

        /**
         * [TV2] Vẽ tên lửa tự dẫn Sao Kim, xoay theo hướng bay.
         * Chỉ đọc dữ liệu của viên đạn, không thay đổi trạng thái.
         * Thân trắng xám; đầu đạn mang màu của viên đạn; tên lửa địch có cánh đỏ, của người chơi cánh xanh.
         */
        private void drawVenusMissile(Graphics2D g2, Bullet b) {
            AffineTransform oldTx = g2.getTransform();
            g2.translate(b.x, b.y);
            g2.rotate(Math.atan2(b.vy, b.vx)); // hệ trục cục bộ: mũi tên lửa hướng theo trục +x

            // Lửa đuôi nhấp nháy
            int flameLen = 7 + (int) (Math.abs(Math.sin(idleTick * 9 + b.x * 0.05)) * 6);
            g2.setColor(new Color(255, 140, 30, 210));
            g2.fillPolygon(new int[]{-7, -7 - flameLen, -7}, new int[]{-3, 0, 3}, 3);
            g2.setColor(new Color(255, 240, 180, 230));
            g2.fillOval(-9, -2, 4, 4);

            // Cánh đuôi
            g2.setColor(b.fromEnemy ? new Color(185, 28, 28) : new Color(30, 64, 175));
            g2.fillPolygon(new int[]{-7, -10, -3}, new int[]{-3, -7, -3}, 3);
            g2.fillPolygon(new int[]{-7, -10, -3}, new int[]{3, 7, 3}, 3);

            // Thân
            g2.setColor(new Color(226, 232, 240));
            g2.fillRect(-7, -3, 12, 6);

            // Đầu đạn
            g2.setColor(b.color);
            g2.fillPolygon(new int[]{5, 11, 5}, new int[]{-3, 0, 3}, 3);

            g2.setTransform(oldTx);
        }

        private void drawSmallExplosions(Graphics2D g2) {
            for (SmallExplosion ex : smallExplosions) {
                float progress = Math.max(0f, Math.min(1f, 1f - (float) (ex.life / ex.maxLife)));
                float alphaRatio = Math.max(0f, 1f - progress);
                int alpha = (int) (alphaRatio * 230);

                int ringR = Math.max(4, (int) (4 + progress * ex.maxRadius));
                Color ringColor = ex.indestructibleHit ? ACCENT_CYAN : new Color(251, 146, 60);
                g2.setColor(new Color(ringColor.getRed(), ringColor.getGreen(), ringColor.getBlue(), alpha));
                g2.setStroke(new BasicStroke(Math.max(1f, 2.5f * alphaRatio)));
                g2.drawOval((int) ex.x - ringR, (int) ex.y - ringR, ringR * 2, ringR * 2);

                int coreR = Math.max(3, (int) ((ex.maxRadius * 0.45) * alphaRatio));
                Color coreColor = ex.indestructibleHit ? new Color(186, 230, 253) : new Color(250, 204, 21);
                g2.setColor(new Color(coreColor.getRed(), coreColor.getGreen(), coreColor.getBlue(), alpha));
                g2.fillOval((int) ex.x - coreR, (int) ex.y - coreR, coreR * 2, coreR * 2);

                for (Spark sp : ex.sparks) {
                    int px = (int) (ex.x + sp.dx);
                    int py = (int) (ex.y + sp.dy);
                    int sz = Math.max(2, Math.round(sp.size * alphaRatio));
                    Color sparkColor = ex.indestructibleHit ? ACCENT_CYAN : ACCENT_RED;
                    g2.setColor(new Color(sparkColor.getRed(), sparkColor.getGreen(), sparkColor.getBlue(), alpha));
                    g2.fillOval(px - sz / 2, py - sz / 2, sz, sz);
                }
            }
        }

        private void drawAresDrone(Graphics2D g2, Obstacle obs) {
            int cx = (int) obs.x;
            int cy = (int) obs.y;
            int hw = obs.w / 2;
            int hh = obs.h / 2;

            g2.setColor(obs.hitFlash > 0 ? Color.WHITE : new Color(127, 29, 29));
            g2.fillPolygon(
                    new int[]{cx - hw, cx, cx + hw, cx},
                    new int[]{cy - hh / 2, cy + hh, cy - hh / 2, cy - hh},
                    4
            );
            g2.setColor(ACCENT_RED);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawPolygon(
                    new int[]{cx - hw, cx, cx + hw, cx},
                    new int[]{cy - hh / 2, cy + hh, cy - hh / 2, cy - hh},
                    4
            );

            g2.setColor(ACCENT_GOLD);
            g2.fillOval(cx - 4, cy - 4, 8, 8);
        }

        private void drawPittedBrownMeteor(Graphics2D g2, Obstacle obs) {
            int cx = (int) obs.x;
            int cy = (int) obs.y;
            int r = obs.w / 2;

            AffineTransform oldTx = g2.getTransform();
            g2.translate(cx, cy);
            g2.rotate(obs.angle);

            int pts = 12;
            int[] px = new int[pts];
            int[] py = new int[pts];
            Random localRng = new Random(obs.seed);
            for (int i = 0; i < pts; i++) {
                double scale = 0.86 + localRng.nextDouble() * 0.22;
                double a = (Math.PI * 2 * i) / pts;
                px[i] = (int) (Math.cos(a) * r * scale);
                py[i] = (int) (Math.sin(a) * r * scale);
            }

            Color baseBrown = obs.hitFlash > 0 ? new Color(254, 243, 199) : new Color(176, 132, 92);
            Color shadeBrown = obs.hitFlash > 0 ? new Color(253, 230, 138) : new Color(118, 80, 48);
            Color rimDark = new Color(58, 36, 20);

            g2.setColor(baseBrown);
            g2.fillPolygon(px, py, pts);

            g2.setColor(new Color(shadeBrown.getRed(), shadeBrown.getGreen(), shadeBrown.getBlue(), 155));
            g2.fillArc(-r, -r, r * 2, r * 2, -95, 135);

            g2.setColor(rimDark);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolygon(px, py, pts);

            int[][] craters = {
                    {-r / 3, -r / 4, Math.max(5, r / 3)},
                    {r / 4, -r / 5, Math.max(4, r / 4)},
                    {-r / 6, r / 4, Math.max(4, r / 4)},
                    {r / 4, r / 4, Math.max(3, r / 6)}
            };

            for (int[] c : craters) {
                int hx = c[0];
                int hy = c[1];
                int hr = c[2];

                g2.setColor(new Color(224, 188, 150, 190));
                g2.fillOval(hx - hr - 1, hy - hr - 1, hr * 2 + 2, hr * 2 + 2);

                g2.setColor(obs.hitFlash > 0 ? new Color(180, 130, 80) : new Color(92, 60, 35));
                g2.fillOval(hx - hr, hy - hr, hr * 2, hr * 2);
            }

            g2.setTransform(oldTx);
        }

        /**
         * [TV2] Vẽ boss Acid Hydra (màn 2-4): thanh máu, thân, 3 cổ, 3 đầu, lá chắn đầu giữa.
         * Chỉ đọc dữ liệu (bossX, hydraHeads, idleTick...), không thay đổi trạng thái game.
         */
        private void drawAcidHydra(Graphics2D g2, Rectangle arena, StageInfo st) {
            Stroke oldStroke = g2.getStroke();
            int cx = (int) bossX;
            int cy = arena.y + 158; // tâm thân (thấp hơn tâm boss chung 10px để gai không đè thanh máu)
            boolean shielded = isHydraMiddleShielded();

            // ---- Thanh máu tổng (cùng vị trí/kích thước với boss chung) ----
            int barW = Math.min(360, arena.width - 140);
            int barX = arena.x + (arena.width - barW) / 2;
            int barY = arena.y + 102;
            g2.setColor(new Color(15, 23, 42, 230));
            g2.fillRoundRect(barX - 3, barY - 3, barW + 6, 20, 8, 8);
            int fillW = (int) ((bossHp / (double) bossMaxHp) * barW);
            g2.setColor(shielded ? new Color(132, 204, 22) : ACCENT_GOLD);
            g2.fillRoundRect(barX, barY, fillW, 14, 6, 6);
            g2.setColor(ACCENT_GOLD);
            g2.drawRoundRect(barX, barY, barW, 14, 6, 6);
            int aliveHeads = 0;
            for (HydraHead h : hydraHeads) if (!h.isDestroyed()) aliveHeads++;
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(Color.WHITE);
            g2.drawString("ACID HYDRA [" + aliveHeads + "/3 ĐẦU]: " + bossHp + "/" + bossMaxHp, barX + 10, barY + 11);

            // ---- Hào quang axit ----
            if (glowEffectsEnabled) {
                int auraR = 74 + (int) (Math.sin(idleTick * 2) * 5);
                g2.setColor(new Color(132, 204, 22, 40));
                g2.fillOval(cx - auraR, cy - auraR + 18, auraR * 2, auraR * 2);
            }

            // ---- Cổ (vẽ trước để nằm dưới thân và đầu) ----
            for (HydraHead h : hydraHeads) {
                double ax = cx + (h.index - 1) * Math.min(120, arena.width / 6);   // điểm gắn cổ trên thân
                double ay = cy + 4;
                double hx = getHydraHeadX(h, arena);
                double hy = getHydraHeadY(h, arena);
                if (h.isDestroyed()) {
                    // Gốc cổ bị chặt, rỉ axit
                    double sx = ax + (hx - ax) * 0.6;
                    double sy = ay + (hy - ay) * 0.6;
                    g2.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(new Color(54, 83, 20));
                    g2.draw(new java.awt.geom.Line2D.Double(ax, ay, sx, sy));
                    g2.setColor(new Color(190, 242, 100, 210));
                    g2.fill(new Ellipse2D.Double(sx - 6, sy - 4, 12, 8));
                    double drip = (idleTick * 12 + h.index * 7) % 18;
                    g2.fill(new Ellipse2D.Double(sx - 2, sy + 4 + drip, 4, 5));
                    continue;
                }
                double ctrlX = (ax + hx) / 2 + Math.sin(idleTick * 1.4 + h.index * 1.3) * 12;
                double ctrlY = (ay + hy) / 2 - 6;
                QuadCurve2D.Double neck = new QuadCurve2D.Double(ax, ay, ctrlX, ctrlY, hx, hy);
                g2.setStroke(new BasicStroke(15f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(26, 46, 5));
                g2.draw(neck);
                g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(h.hitFlash > 0 ? new Color(236, 252, 203) : new Color(77, 124, 15));
                g2.draw(neck);
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(190, 242, 100, 140));
                g2.draw(neck);
            }

            // Large stationary carrier, green armor and gold trim.
            int half = Math.min(220, arena.width / 2 - 20);
            int[] xs = {cx-half,cx-half+32,cx-70,cx,cx+70,cx+half-32,cx+half,cx+half-48,cx-half+48};
            int[] ys = {cy-8,cy-34,cy-26,cy-42,cy-26,cy-34,cy-8,cy+24,cy+24};
            g2.setColor(new Color(54,100,25)); g2.fillPolygon(xs,ys,xs.length);
            g2.setColor(ACCENT_GOLD); g2.setStroke(new BasicStroke(3f)); g2.drawPolygon(xs,ys,xs.length);
            for(int i=-2;i<=2;i++) { g2.setColor(new Color(163,230,53)); g2.fillRoundRect(cx+i*half/3-13,cy-10,26,17,6,6); }

            // ---- 3 đầu ----
            for (HydraHead h : hydraHeads) {
                if (h.isDestroyed()) continue;
                double hx = getHydraHeadX(h, arena);
                double hy = getHydraHeadY(h, arena);
                drawHydraHead(g2, h, hx, hy, h.index == 1 && shielded);
            }
            g2.setStroke(oldStroke);
        }

        /** [TV2] Vẽ 1 đầu Hydra quay mặt về phía tàu người chơi, kèm thanh máu và lá chắn (nếu có). */
        private void drawHydraHead(Graphics2D g2, HydraHead h, double hx, double hy, boolean shielded) {
            AffineTransform oldTx = g2.getTransform();
            g2.translate(hx, hy);
            g2.rotate(Math.atan2(shipY - hy, shipX - hx) - Math.PI / 2); // trục +y cục bộ hướng về tàu

            // Hộp sọ hình thoi
            Path2D.Double skull = new Path2D.Double();
            skull.moveTo(0, -16);
            skull.lineTo(17, -4);
            skull.lineTo(11, 14);
            skull.lineTo(0, 19);
            skull.lineTo(-11, 14);
            skull.lineTo(-17, -4);
            skull.closePath();
            Color skin = h.index == 1 ? new Color(63, 98, 18) : new Color(77, 124, 15);
            g2.setColor(h.hitFlash > 0 ? new Color(254, 249, 195) : skin);
            g2.fill(skull);
            g2.setStroke(new BasicStroke(1.6f));
            g2.setColor(new Color(26, 46, 5));
            g2.draw(skull);

            // Sừng (đầu giữa có sừng to hơn)
            int horn = h.index == 1 ? 24 : 19;
            g2.setColor(ACCENT_GOLD);
            g2.fillPolygon(new int[]{-10, -horn, -6}, new int[]{-9, -horn - 1, -13}, 3);
            g2.fillPolygon(new int[]{10, horn, 6}, new int[]{-9, -horn - 1, -13}, 3);

            // Mắt
            g2.setColor(new Color(250, 204, 21));
            g2.fill(new Ellipse2D.Double(-10, -2, 6, 5));
            g2.fill(new Ellipse2D.Double(4, -2, 6, 5));
            g2.setColor(Color.BLACK);
            g2.fill(new Ellipse2D.Double(-8, -1.5, 2, 4));
            g2.fill(new Ellipse2D.Double(6, -1.5, 2, 4));

            // Miệng + quả cầu axit lớn dần trong 0.5s trước khi bắn (báo hiệu cho người chơi né)
            double charge = h.fireTimer < 0.5 ? 1.0 - Math.max(0, h.fireTimer) / 0.5 : 0;
            g2.setColor(new Color(20, 30, 5));
            g2.fill(new Ellipse2D.Double(-5, 10, 10, 6 + charge * 3));
            if (charge > 0) {
                double r = 3 + charge * 7;
                g2.setColor(new Color(190, 242, 100, (int) (60 + 80 * charge)));
                g2.fill(new Ellipse2D.Double(-r * 1.6, 17 - r * 1.6, r * 3.2, r * 3.2));
                g2.setColor(new Color(217, 249, 157, (int) (120 + 130 * charge)));
                g2.fill(new Ellipse2D.Double(-r, 17 - r, r * 2, r * 2));
            }
            g2.setTransform(oldTx);

            // Lá chắn đầu giữa: vòng sáng nhấp nháy (không xoay theo đầu)
            if (shielded) {
                int pulse = (int) (Math.sin(idleTick * 4) * 3);
                int rw = 31 + pulse, rh = 28 + pulse;
                g2.setColor(new Color(56, 189, 248, 45));
                g2.fill(new Ellipse2D.Double(hx - rw, hy - rh, rw * 2, rh * 2));
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{7, 5}, (float) (idleTick * 10)));
                g2.setColor(ACCENT_CYAN);
                g2.draw(new Ellipse2D.Double(hx - rw, hy - rh, rw * 2, rh * 2));
            }

            // Thanh máu nhỏ dưới đầu (đặt dưới để không đè lên thân/cổ)
            int bw = 40;
            int bx = (int) (hx - bw / 2.0);
            int by = (int) (hy + 26);
            g2.setColor(new Color(0, 0, 0, 170));
            g2.fillRect(bx - 1, by - 1, bw + 2, 6);
            g2.setColor(shielded ? new Color(56, 189, 248) : new Color(163, 230, 53));
            g2.fillRect(bx, by, (int) (bw * h.hp / (double) h.maxHp), 4);
        }

        private void drawBossDreadnought(Graphics2D g2, Rectangle arena, StageInfo st) {
            int cx = (int) bossX;
            int cy = arena.y + 148;
            boolean venus = st.chapter == 2;
            boolean isJupiter = isJupiterMechanics(st);
            boolean isPhase2 = bossHp <= bossMaxHp * 0.5;

            int barW = Math.min(360, arena.width - 140);
            int barX = arena.x + (arena.width - barW) / 2;
            int barY = arena.y + 102;
            g2.setColor(new Color(15, 23, 42, 230));
            g2.fillRoundRect(barX - 3, barY - 3, barW + 6, 20, 8, 8);
            int fillW = (int) ((bossHp / (double) bossMaxHp) * barW);
            g2.setColor(isPhase2 ? ACCENT_GOLD : ACCENT_RED);
            g2.fillRoundRect(barX, barY, fillW, 14, 6, 6);
            g2.setColor(ACCENT_GOLD);
            g2.drawRoundRect(barX, barY, barW, 14, 6, 6);

            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(Color.WHITE);
            String bossTitle = isJupiter
                    ? ("STORM LEVIATHAN [PHA " + (isPhase2 ? "2 - CUỒNG BẠO" : "1") + "]: " + bossHp + "/" + bossMaxHp)
                    : (st.name.toUpperCase() + " HP: " + bossHp + "/" + bossMaxHp);
            g2.drawString(bossTitle, barX + 10, barY + 11);

            if (glowEffectsEnabled) {
                int auraR = 68 + (int) (Math.sin(idleTick * 2) * 5);
                g2.setColor(isJupiter ? new Color(249, 115, 22, 55) : (venus ? new Color(132,204,22,55) : new Color(168, 85, 247, 50)));
                g2.fillOval(cx - auraR, cy - auraR, auraR * 2, auraR * 2);
            }

            g2.setColor(bossHitFlash > 0 ? Color.WHITE : (isJupiter ? new Color(154, 52, 18) : (venus ? new Color(77,124,15) : new Color(88, 28, 135))));
            g2.fillPolygon(new int[]{cx - 20, cx - 86, cx - 64, cx - 18}, new int[]{cy - 6, cy - 26, cy + 22, cy + 14}, 4);
            g2.fillPolygon(new int[]{cx + 20, cx + 86, cx + 64, cx + 18}, new int[]{cy - 6, cy - 26, cy + 22, cy + 14}, 4);

            g2.setColor(isJupiter ? new Color(67, 20, 7) : (venus ? new Color(54,83,20) : new Color(49, 46, 129)));
            g2.fillPolygon(new int[]{cx, cx - 46, cx - 28, cx + 28, cx + 46}, new int[]{cy + 36, cy - 8, cy - 32, cy - 32, cy - 8}, 5);
            g2.setColor(ACCENT_GOLD);
            g2.setStroke(new BasicStroke(2f));
            g2.drawPolygon(new int[]{cx, cx - 46, cx - 28, cx + 28, cx + 46}, new int[]{cy + 36, cy - 8, cy - 32, cy - 32, cy - 8}, 5);

            g2.setColor(venus ? ACCENT_GOLD : (isPhase2 ? ACCENT_CYAN : ACCENT_RED));
            g2.fillOval(cx - 12, cy - 12, 24, 24);
            g2.setColor(Color.WHITE);
            g2.drawOval(cx - 14, cy - 14, 28, 28);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Rectangle arena = getArenaBounds();
            StageInfo st = getSelectedStageInfo();

            g2.setColor(new Color(6, 10, 24, 220));
            g2.fillRoundRect(arena.x, arena.y, arena.width, arena.height, 14, 14);

            // Vẽ hành tinh của Chương hiện tại với tỷ lệ phóng to của Màn (50% -> 70% -> 85% -> Tràn màn hình)
            drawCenterArenaPlanet(g2, arena, st);

            // [TV4] Sao Diêm Vương: bóng tối phủ lên (hành tinh phía sau giữ nguyên, chỉ bị che mờ)
            boolean plutoDark = inCombat && isPlutoMechanics(st) && !(finished && won);
            if (plutoDark) {
                drawPlutoVeil(g2, arena, st);
            }

            // Vùng cảnh báo / hút của Tâm Bão
            if (inCombat && bossPhaseActive && isJupiterMechanics(st) && (stormEyeWarning || stormEyePullRemaining > 0)) {
                int vx = arena.x + arena.width / 2;
                int vy = arena.y + arena.height / 2 + 18;
                int vr = stormEyePullRemaining > 0 ? 92 : 76;
                g2.setColor(stormEyePullRemaining > 0
                        ? new Color(192, 132, 252, 55)
                        : new Color(250, 204, 21, 35));
                g2.fillOval(vx - vr, vy - vr, vr * 2, vr * 2);
                g2.setColor(stormEyePullRemaining > 0 ? ACCENT_PURPLE : ACCENT_GOLD);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{8, 6}, 0));
                g2.drawOval(vx - vr, vy - vr, vr * 2, vr * 2);

                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                String vLabel = stormEyePullRemaining > 0
                        ? String.format("TÂM BÃO HÚT MẠNH! (%.1fs)", stormEyePullRemaining)
                        : "CẢNH BÁO: TÂM BÃO SẮP MỞ!";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(vLabel, vx - fm.stringWidth(vLabel) / 2, vy - vr - 8);
            }

            g2.setColor(new Color(56, 189, 248, 155));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(arena.x, arena.y, arena.width, arena.height, 14, 14);

            // HUD Thông tin hành tinh, tỷ lệ phóng to & đồng hồ Last Night
            int hudX = arena.x + 14;
            int hudY = arena.y + 14;
            int hudW = 415;
            int hudH = 78;

            g2.setColor(new Color(15, 23, 42, 235));
            g2.fillRoundRect(hudX, hudY, hudW, hudH, 10, 10);
            g2.setColor(new Color(56, 189, 248, 120));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(hudX, hudY, hudW, hudH, 10, 10);

            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            g2.setColor(ACCENT_CYAN);
            String planetTag = chapterPlanetNames[st.chapter - 1].toUpperCase() + " [" + getStageZoomLabel(st) + "]";
            g2.drawString("MÀN " + st.getCode() + " • " + planetTag, hudX + 10, hudY + 21);

            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            g2.setColor(TEXT_MAIN);
            int mins = (int) (lastNightSecondsLeft / 60);
            int secs = (int) (lastNightSecondsLeft % 60);
            String clockStr = String.format("Last Night %02d:%02d", mins, secs);
            if (inCombat) {
                String goalText = bossPhaseActive
                        ? (isPlutoMechanics(st) ? "Bắn MẢNG A/B xuyên khiên Boss!" : "Hạ Boss & bắn Lõi x2!")
                        : ("Mục tiêu: " + destroyedCount + "/" + st.targetGoal);
                g2.drawString(goalText + "  |  " + clockStr + "  |  ASWD + Space", hudX + 10, hudY + 41);
            } else {
                g2.drawString(st.name + "  |  Thưởng: +" + st.rewardGold + " Lõi  |  Súng: 1,2,3", hudX + 10, hudY + 41);
            }

            int maxHp = getMaxPlayerHp();
            int curHp = inCombat ? Math.max(0, Math.min(shipHp, maxHp)) : maxHp;
            double hpRatio = (double) curHp / maxHp;

            int barX = hudX + 38;
            int barY = hudY + 51;
            int barW = 235;
            int barH = 16;

            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(Color.WHITE);
            g2.drawString("HP", hudX + 10, barY + 13);

            g2.setColor(new Color(30, 41, 59));
            g2.fillRoundRect(barX, barY, barW, barH, 8, 8);

            Color hpColor = (hpRatio > 0.5) ? ACCENT_GREEN : (hpRatio > 0.25 ? ACCENT_GOLD : ACCENT_RED);
            int fillW = (int) (barW * hpRatio);
            if (fillW > 0) {
                g2.setColor(hpColor);
                g2.fillRoundRect(barX, barY, fillW, barH, 8, 8);
            }

            g2.setColor(new Color(148, 163, 184, 160));
            g2.drawRoundRect(barX, barY, barW, barH, 8, 8);

            g2.setColor(hpColor);
            g2.drawString(curHp + " / " + maxHp, barX + barW + 10, barY + 13);

            if (inCombat && isJupiterMechanics(st)) {
                g2.setColor(new Color(253, 186, 116, 225));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.drawString("Lực hút về tâm • Scatter Blaster mạnh ở gần", arena.x + arena.width - 255, arena.y + 60);
            }

            // [TV4] Gợi ý cơ chế Chương 4
            if (inCombat && isPlutoMechanics(st)) {
                g2.setColor(new Color(186, 230, 253, 225));
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                String plutoHint = bossPhaseActive
                        ? "Đổi súng 1/2/3 • Bắn MẢNG A/B để xuyên khiên"
                        : "Đổi súng 1/2/3 • Bám theo đường ngắm đỏ trong bóng tối";
                g2.drawString(plutoHint, arena.x + arena.width - 20 - g2.getFontMetrics().stringWidth(plutoHint), arena.y + 60);
            }

            if (inCombat && bossPhaseActive) {
                if (isAcidHydraStage(st) && !hydraHeads.isEmpty()) {
                    // [TV2] Màn 2-4: vẽ Acid Hydra
                    drawAcidHydra(g2, arena, st);
                } else if (isPlutoMechanics(st)) {
                    // [TV4] Chương 4: Shield Carrier / ARES Core có khiên
                    drawPlutoBoss(g2, arena, st);
                } else {
                    drawBossDreadnought(g2, arena, st);
                }
            }

            for (Bullet b : bullets) {
                if (b.turnRate > 0) {
                    // [TV2] Tên lửa tự dẫn Sao Kim: vẽ hình tên lửa (chỉ đạn tạo ở chương 2 mới có turnRate > 0)
                    drawVenusMissile(g2, b);
                    continue;
                }
                g2.setColor(b.color);
                g2.fillRoundRect((int) b.x - b.w / 2, (int) b.y - b.h / 2, b.w, b.h, 4, 4);
            }

            for (Obstacle obs : obstacles) {
                if (plutoDark) {
                    // [TV4] Thiên thạch trong bóng tối: thoắt ẩn thoắt hiện nhưng luôn le lói để người chơi còn tránh được
                    double ov = Math.max(0.35, plutoVisibility(obs.x, obs.y, (obs.seed % 97) / 16.0));
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1.0, ov)));
                }
                if (obs.indestructible) {
                    Rectangle r = obs.getBounds();
                    g2.setColor(obs.hitFlash > 0 ? new Color(100, 116, 139) : new Color(51, 65, 85));
                    g2.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
                    g2.setColor(ACCENT_RED);
                    g2.setStroke(new BasicStroke(2f));
                    g2.drawRoundRect(r.x, r.y, r.width, r.height, 6, 6);
                    g2.setColor(new Color(226, 232, 240));
                    g2.drawLine(r.x + 7, r.y + 7, r.x + r.width - 7, r.y + r.height - 7);
                } else if (obs.isDrone) {
                    drawAresDrone(g2, obs);
                } else {
                    drawPittedBrownMeteor(g2, obs);
                }
                if (plutoDark) g2.setComposite(AlphaComposite.SrcOver);
            }

            drawSmallExplosions(g2);

            // [TV4] Chương 4: mảng năng lượng, drone, tia xuyên giáp, laser địch, đạn Ion (tự phát sáng)
            if (inCombat && isPlutoMechanics(st)) {
                drawPlutoLayer(g2, arena, st);
                if (st.chapter == 4 && st.stageInChapter == 4) {
                    drawAresShockwave(g2, arena);
                }
            }

            // [TV2] Sao Kim (2-1, 2-2, 2-4): mây axit che mờ ~25% khung chơi.
            // Vẽ SAU kẻ địch/đạn (để che chúng) nhưng TRƯỚC chữ nổi và tàu người chơi.
            if (inCombat && isVenusMechanics(st)) {
                drawAcidClouds(g2, arena);
            }

            for (FloatingText ft : floatingTexts) {
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.setColor(ft.color);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(ft.text, (int) ft.x - fm.stringWidth(ft.text) / 2, (int) ft.y);
            }

            // Vẽ chiến cơ Aurora
            Color decalColor = getDecalColor();
            AffineTransform oldTx = g2.getTransform();
            g2.translate(shipX, shipY);

            if (glowEffectsEnabled) {
                g2.setColor(new Color(decalColor.getRed(), decalColor.getGreen(), decalColor.getBlue(), 55));
                g2.fillOval(-22, -22, 44, 44);
            }

            g2.setColor(decalColor);
            g2.fillPolygon(new int[]{-6, 0, 6}, new int[]{14, 25, 14}, 3);

            g2.setColor(Color.WHITE);
            g2.fillPolygon(new int[]{0, -18, 0, 18}, new int[]{-22, 14, 7, 14}, 4);

            g2.setColor(weaponColors[currentWeaponIndex]);
            g2.fillOval(-4, -5, 8, 9);
            g2.setTransform(oldTx);

            // Hộp thoại Radio đầu màn
            if (inCombat && radioBannerTimer > 0 && !finished) {
                int rw = Math.min(540, arena.width - 40);
                int rh = 58;
                int rx = arena.x + (arena.width - rw) / 2;
                int ry = arena.y + arena.height - rh - 14;
                g2.setColor(new Color(15, 23, 42, 238));
                g2.fillRoundRect(rx, ry, rw, rh, 10, 10);
                g2.setColor(ACCENT_GOLD);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(rx, ry, rw, rh, 10, 10);

                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                g2.setColor(ACCENT_GOLD);
                g2.drawString("[RADIO] " + radioSpeaker + ":", rx + 12, ry + 20);

                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.setColor(TEXT_MAIN);
                String clip = radioText.length() > 92 ? radioText.substring(0, 89) + "..." : radioText;
                g2.drawString(clip, rx + 12, ry + 40);
            }

            if (inCombat && isPlutoMechanics(st) && st.chapter == 4 && st.stageInChapter == 4) {
                drawAresBlindness(g2, arena);
            }

            if (finished) {
                int boxW = 410;
                int boxH = 140;
                int bx = arena.x + (arena.width - boxW) / 2;
                int by = arena.y + (arena.height - boxH) / 2;

                g2.setColor(new Color(15, 23, 42, 245));
                g2.fillRoundRect(bx, by, boxW, boxH, 14, 14);
                g2.setColor(won ? ACCENT_GREEN : ACCENT_RED);
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawRoundRect(bx, by, boxW, boxH, 14, 14);

                g2.setFont(new Font("SansSerif", Font.BOLD, 18));
                g2.setColor(won ? ACCENT_GREEN : ACCENT_RED);
                String msg = won
                        ? ("THẮNG MÀN " + st.getCode() + "! (+" + st.rewardGold + " Lõi)")
                        : "CHIẾN CƠ AURORA HƯ HỎNG!";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, bx + (boxW - fm.stringWidth(msg)) / 2, by + 48);

                g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
                g2.setColor(TEXT_MUTED);
                String subMsg = won
                        ? "Nhấn vào khung để tiến tới màn tiếp theo."
                        : "Nhấn vào khung để tái xuất kích màn " + st.getCode() + ".";
                FontMetrics fm2 = g2.getFontMetrics();
                g2.drawString(subMsg, bx + (boxW - fm2.stringWidth(subMsg)) / 2, by + 86);
            }

            g2.dispose();
        }

        private static class FloatingText {
            final double x;
            double y;
            final String text;
            final Color color;
            double life;

            FloatingText(double x, double y, String text, Color color, double life) {
                this.x = x;
                this.y = y;
                this.text = text;
                this.color = color;
                this.life = life;
            }
        }

        private static class SmallExplosion {
            final double x, y;
            double life;
            final double maxLife;
            final double maxRadius;
            final boolean indestructibleHit;
            final List<Spark> sparks;

            SmallExplosion(double x, double y, double maxLife, double maxRadius, boolean indestructibleHit, List<Spark> sparks) {
                this.x = x;
                this.y = y;
                this.life = maxLife;
                this.maxLife = maxLife;
                this.maxRadius = maxRadius;
                this.indestructibleHit = indestructibleHit;
                this.sparks = sparks;
            }
        }

        private static class Spark {
            double dx = 0, dy = 0;
            double vx, vy;
            final float size;

            Spark(double vx, double vy, float size) {
                this.vx = vx;
                this.vy = vy;
                this.size = size;
            }
        }

        private static class Bullet {
            double x, y, vx, vy;
            final int damage;
            final Color color;
            final int w, h;
            final boolean fromEnemy;
            final boolean homing;
            final boolean scatterFalloff;
            double traveledDist = 0;
            // [TV2] Thời gian sống còn lại (giây). -1 = không giới hạn (hành vi cũ của mọi viên đạn).
            double life = -1;
            // [TV2] Tốc độ quay tối đa (radian/giây). 0 = bẻ hướng kiểu cũ (không giới hạn góc quay).
            double turnRate = 0;

            Bullet(double x, double y, double vx, double vy, int damage, Color color, int w, int h,
                   boolean fromEnemy, boolean homing, boolean scatterFalloff) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.damage = damage;
                this.color = color;
                this.w = w;
                this.h = h;
                this.fromEnemy = fromEnemy;
                this.homing = homing;
                this.scatterFalloff = scatterFalloff;
            }

            // [TV2] Constructor cho tên lửa tự dẫn Sao Kim: có thời gian sống và giới hạn tốc độ quay.
            // Constructor cũ ở trên giữ nguyên nên mọi chỗ tạo đạn hiện có không bị ảnh hưởng.
            Bullet(double x, double y, double vx, double vy, int damage, Color color, int w, int h,
                   boolean fromEnemy, double life, double turnRate) {
                this(x, y, vx, vy, damage, color, w, h, fromEnemy, true, false);
                this.life = life;
                this.turnRate = turnRate;
            }

            int getEffectiveDamage() {
                if (!scatterFalloff) return damage;
                double ratio = Math.min(1.0, traveledDist / 340.0);
                double mult = 1.60 - ratio * 1.05;
                return Math.max(1, (int) Math.round(damage * mult));
            }
        }

        /**
         * [TV2] Một đầu của boss Acid Hydra (màn 2-4).
         * Mỗi đầu có máu riêng, nhịp bắn riêng; hp <= 0 nghĩa là đầu đã bị phá hủy.
         * Vị trí thực tế được tính từ vị trí thân boss + offsetX/offsetY.
         */
        private static class HydraHead {
            final int index;              // 0 = trái, 1 = giữa, 2 = phải
            final double offsetX, offsetY;
            final int maxHp;
            int hp;
            final double fireInterval;
            final int missilesPerShot;
            double fireTimer;
            double hitFlash = 0;
            int burstRemaining = 0;
            double shieldTextCooldown = 0; // tránh hiện chữ "LÁ CHẮN!" liên tục

            HydraHead(int index, double offsetX, double offsetY, int maxHp,
                      double fireInterval, int missilesPerShot, double firstShotDelay) {
                this.index = index;
                this.offsetX = offsetX;
                this.offsetY = offsetY;
                this.maxHp = maxHp;
                this.hp = maxHp;
                this.fireInterval = fireInterval;
                this.missilesPerShot = missilesPerShot;
                this.fireTimer = firstShotDelay;
            }

            boolean isDestroyed() {
                return hp <= 0;
            }
        }

        // [TV4] Drone Sao Diêm Vương (không dùng Obstacle để có thể ẩn/hiện, chặn mảng, bắn laser riêng)
        private static class PlutoDrone {
            double x, y, tx, ty, fireTimer, seed, hitFlash;
            int hp, panelIdx = -1, slot = -1;
            boolean guard, holding, dead;
        }

        // [TV4] Tia laser của địch: có giai đoạn ngắm (wind) rồi mới bắn (active)
        private static class PlutoLaser {
            PlutoDrone drone;      // nguồn là drone; null nghĩa là nguồn là boss
            double offX;           // độ lệch ngang so với boss
            double ox, oy, angle, angleOff, wind, active, width;
            boolean track, hit;
            int dmg;
        }

        // [TV4] Đạn Ion Laser (xuyên drone: nhớ drone đã trúng để mỗi drone chỉ nhận 1 lần)
        private static class PlutoBolt {
            double x, y;
            final List<PlutoDrone> hitDrones = new ArrayList<>();
        }

        // [TV4] Tia xuyên giáp từ mảng năng lượng tới boss (chỉ để vẽ)
        private static class PlutoBeam {
            double x1, y1, x2, y2;
            double t = 0.45;
        }

        private static class Obstacle {
            double x, y;
            final int w, h;
            final boolean indestructible;
            final boolean isDrone;
            int hp;
            double vx;
            final double vy;
            double angle = 0;
            final double rotSpeed;
            final long seed;
            double hitFlash = 0;
            double fireTimer = 1.2;
            // [TV2] Sao Kim: đếm thời gian để đổi chiều zigzag
            double zigzagTimer = 0;
            // [TV2] Sao Kim: tên lửa mà drone này đã bắn ra (null = chưa bắn).
            // Không cần xóa khi tên lửa biến mất: drone tự kiểm tra bằng bullets.contains(...)
            Bullet activeMissile = null;

            Obstacle(double x, double y, int w, int h, boolean indestructible, boolean isDrone,
                     int hp, double vx, double vy, double rotSpeed, long seed) {
                this.x = x;
                this.y = y;
                this.w = w;
                this.h = h;
                this.indestructible = indestructible;
                this.isDrone = isDrone;
                this.hp = hp;
                this.vx = vx;
                this.vy = vy;
                this.rotSpeed = rotSpeed;
                this.seed = seed;
            }

            Rectangle getBounds() {
                return new Rectangle((int) (x - w / 2.0), (int) (y - h / 2.0), w, h);
            }
        }
    }

    // =========================================================================
    // 7. CÁC HỘP THOẠI TƯƠNG TÁC KHI BẤM MỞ
    // =========================================================================
    private JDialog createStyledModal(String title, int width, int height) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(BG_DARK);
        dialog.setLayout(new BorderLayout(12, 12));
        return dialog;
    }

    private void openGraphicsSettingsDialog() {
        JDialog dialog = createStyledModal("SETTING ĐỒ HỌA", 440, 310);

        JPanel content = new JPanel(new GridLayout(4, 1, 10, 12));
        content.setBackground(BG_PANEL);
        content.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(ACCENT_CYAN, 1, true),
                new EmptyBorder(18, 20, 18, 20)
        ));

        JPanel rowQuality = new JPanel(new BorderLayout(10, 0));
        rowQuality.setOpaque(false);
        JLabel lblQ = new JLabel("Chất lượng nền vũ trụ:");
        lblQ.setForeground(TEXT_MAIN);
        lblQ.setFont(new Font("SansSerif", Font.BOLD, 13));
        String[] qualities = {"Thấp (Tối ưu)", "Trung bình (Cân bằng)", "Cao (Đầy đủ sao băng)"};
        JComboBox<String> cbQuality = new JComboBox<>(qualities);
        cbQuality.setSelectedIndex(graphicsQualityIndex);
        rowQuality.add(lblQ, BorderLayout.WEST);
        rowQuality.add(cbQuality, BorderLayout.EAST);

        JPanel rowFps = new JPanel(new BorderLayout(10, 0));
        rowFps.setOpaque(false);
        JLabel lblFps = new JLabel("Giới hạn khung hình (FPS):");
        lblFps.setForeground(TEXT_MAIN);
        lblFps.setFont(new Font("SansSerif", Font.BOLD, 13));
        String[] fpsOpts = {"30 FPS", "60 FPS"};
        JComboBox<String> cbFps = new JComboBox<>(fpsOpts);
        cbFps.setSelectedIndex(targetFps == 30 ? 0 : 1);
        rowFps.add(lblFps, BorderLayout.WEST);
        rowFps.add(cbFps, BorderLayout.EAST);

        JCheckBox chkGlow = new JCheckBox("Bật hiệu ứng hào quang & tia Laser", glowEffectsEnabled);
        chkGlow.setOpaque(false);
        chkGlow.setForeground(ACCENT_CYAN);
        chkGlow.setFont(new Font("SansSerif", Font.BOLD, 13));

        JButton btnApply = createStyledButton("Áp dụng cài đặt", ACCENT_GREEN, true);
        btnApply.addActionListener(e -> {
            graphicsQualityIndex = cbQuality.getSelectedIndex();
            targetFps = cbFps.getSelectedIndex() == 0 ? 30 : 60;
            glowEffectsEnabled = chkGlow.isSelected();

            rootBg.applyGraphicsQuality(graphicsQualityIndex);
            centerArenaPanel.applyFpsSetting(targetFps);
            dialog.dispose();
        });

        content.add(rowQuality);
        content.add(rowFps);
        content.add(chkGlow);
        content.add(btnApply);

        JPanel pad = new JPanel(new BorderLayout());
        pad.setBackground(BG_DARK);
        pad.setBorder(new EmptyBorder(14, 14, 14, 14));
        pad.add(content, BorderLayout.CENTER);

        dialog.add(pad, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void openCreditDialog() {
        JDialog dialog = createStyledModal("CREDITS - NHÓM PHÁT TRIỂN", 560, 530);

        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(BG_PANEL);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(ACCENT_GOLD, 1, true),
                new EmptyBorder(18, 22, 18, 22)
        ));

        JLabel title = new JLabel(GAME_TITLE.toUpperCase(), SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(ACCENT_GOLD);

        JLabel body = new JLabel(
                "<html><div style='text-align:center;'>"
                        + "<font color='#a3b2c8'>BÀI TẬP LỚN – LẬP TRÌNH HƯỚNG ĐỐI TƯỢNG</font><br/><br/>"
                        + "<font color='#eac16a'><b>DEVELOPMENT TEAM</b></font><br/><br/>"
                        + "Thái Thành Công — 202516331<br/>"
                        + "Bùi Đăng Hoàng — 202516377<br/>"
                        + "Dương Đình Quân — 202516466<br/>"
                        + "Hoàng Quốc Việt — 202516509<br/>"
                        + "Nguyễn Sơn Hải — 202516367<br/><br/>"
                        + "<font color='#eac16a'><b>POWERED BY</b></font><br/>"
                        + "Java · Java Swing · Java 2D<br/>"
                        + "Object-Oriented Programming · IntelliJ IDEA<br/><br/>"
                        + "<font color='#eac16a'><b>SPECIAL THANKS</b></font><br/>"
                        + "Cảm ơn mọi người đã hỗ trợ và trải nghiệm trò chơi.<br/><br/>"
                        + "<font color='#eac16a'><b>THANK YOU FOR PLAYING!</b></font><br/>"
                        + "<font color='#a3b2c8'>2026 · Educational Project</font>"
                        + "</div></html>", SwingConstants.CENTER);
        body.setFont(new Font("SansSerif", Font.PLAIN, 14));
        body.setForeground(TEXT_MAIN);

        JButton btnClose = createStyledButton("Đóng", ACCENT_CYAN, false);
        btnClose.addActionListener(e -> dialog.dispose());

        card.add(title, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(btnClose, BorderLayout.SOUTH);

        JPanel pad = new JPanel(new BorderLayout());
        pad.setBackground(BG_DARK);
        pad.setBorder(new EmptyBorder(14, 14, 14, 14));
        pad.add(card, BorderLayout.CENTER);

        dialog.add(pad, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    // Lưu tiến trình trên máy, không cần thư viện ngoài.
    private java.util.prefs.Preferences progressStore() {
        return java.util.prefs.Preferences.userRoot().node("fighting-the-last-night/hard-v1");
    }

    private void loadProgress() {
        try {
            java.util.prefs.Preferences p = progressStore();
            unlockedStageIndex = Math.max(1, Math.min(stages.size(), p.getInt("unlocked", 1)));
            selectedStageIndex = Math.max(1, Math.min(unlockedStageIndex, p.getInt("selected", unlockedStageIndex)));
            viewedChapter = getSelectedStageInfo().chapter;
            gold = Math.max(0, p.getInt("gold", gold));
            weaponLevel = Math.max(1, p.getInt("weaponLevel", weaponLevel));
            shieldLevel = Math.max(1, p.getInt("shieldLevel", shieldLevel));
            currentWeaponIndex = Math.max(0, Math.min(2, p.getInt("weapon", currentWeaponIndex)));
            selectedDecal = p.get("decal", selectedDecal);
            for (QuestItem q : questList) {
                q.current = Math.max(0, Math.min(q.target, p.getInt("quest." + q.id + ".current", q.current)));
                q.claimed = p.getBoolean("quest." + q.id + ".claimed", q.claimed);
            }
            for (int i = 0; i < mailList.size(); i++) {
                MailItem m = mailList.get(i);
                m.claimed = p.getBoolean("mail." + i + ".claimed", m.claimed);
                m.read = p.getBoolean("mail." + i + ".read", m.read);
            }
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, "Không thể đọc bản lưu.", "Lỗi tải tiến trình", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void saveProgress() throws java.util.prefs.BackingStoreException {
        java.util.prefs.Preferences p = progressStore();
        p.putInt("unlocked", unlockedStageIndex);
        p.putInt("selected", Math.min(selectedStageIndex, unlockedStageIndex));
        p.putInt("gold", gold);
        p.putInt("weaponLevel", weaponLevel);
        p.putInt("shieldLevel", shieldLevel);
        p.putInt("weapon", currentWeaponIndex);
        p.put("decal", selectedDecal);
        for (QuestItem q : questList) {
            p.putInt("quest." + q.id + ".current", q.current);
            p.putBoolean("quest." + q.id + ".claimed", q.claimed);
        }
        for (int i = 0; i < mailList.size(); i++) {
            MailItem m = mailList.get(i);
            p.putBoolean("mail." + i + ".claimed", m.claimed);
            p.putBoolean("mail." + i + ".read", m.read);
        }
        p.flush();
    }

    private boolean exitPromptOpen = false;

    private void confirmExitGame() {
        if (exitPromptOpen) return;
        exitPromptOpen = true;
        if (centerArenaPanel != null) centerArenaPanel.gameTimer.stop();
        try {
            int choice = JOptionPane.showOptionDialog(this,
                    "Bạn có muốn lưu tiến trình chơi trước khi thoát game không?",
                    "Lưu tiến trình", JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE, null,
                    new Object[]{"Không", "Có"}, "Có");
            if (choice == JOptionPane.CLOSED_OPTION) return;
            if (choice == 1) {
                try {
                    saveProgress();
                } catch (java.util.prefs.BackingStoreException | SecurityException ex) {
                    JOptionPane.showMessageDialog(this, "Không thể lưu tiến trình. Vui lòng thử lại.",
                            "Lỗi lưu", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            if (choice == 0) {
                try {
                    java.util.prefs.Preferences p = progressStore();
                    p.clear();
                    p.flush();
                } catch (java.util.prefs.BackingStoreException | SecurityException ex) {
                    JOptionPane.showMessageDialog(this, "Không thể xóa tiến trình. Vui lòng thử lại.",
                            "Lỗi xóa tiến trình", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            shutdownAllTimers();
            dispose();
            System.exit(0);
        } finally {
            exitPromptOpen = false;
            if (isDisplayable() && centerArenaPanel != null) {
                centerArenaPanel.lastNanoTime = System.nanoTime();
                centerArenaPanel.gameTimer.start();
            }
        }
    }

    private void openStageListDialog() {
        JDialog dialog = createStyledModal("DANH SÁCH MÀN CHƠI - 4 HÀNH TINH", 560, 470);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(BG_DARK);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel topBar = new JPanel(new BorderLayout(8, 0));
        topBar.setBackground(BG_PANEL);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(56, 189, 248, 90), 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));

        JButton btnPrev = createStyledButton("< Chương trước", ACCENT_CYAN, false);
        JButton btnNext = createStyledButton("Chương sau >", ACCENT_CYAN, false);
        JLabel lblChapter = new JLabel("", SwingConstants.CENTER);
        lblChapter.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblChapter.setForeground(ACCENT_GOLD);

        JPanel list = new JPanel(new GridLayout(STAGES_PER_CHAPTER, 1, 0, 8));
        list.setOpaque(false);

        Runnable rebuildChapterList = new Runnable() {
            @Override
            public void run() {
                lblChapter.setText(chapterTitles[viewedChapter - 1]);
                list.removeAll();

                for (StageInfo st : stages) {
                    if (st.chapter != viewedChapter) continue;

                    boolean unlocked = st.globalIndex <= unlockedStageIndex;
                    boolean selected = st.globalIndex == selectedStageIndex;

                    JPanel row = new JPanel(new BorderLayout(10, 4));
                    row.setBackground(selected ? new Color(30, 48, 88) : BG_CARD);
                    row.setBorder(BorderFactory.createCompoundBorder(
                            new LineBorder(selected ? ACCENT_GREEN : (unlocked ? ACCENT_CYAN : new Color(71, 85, 105)), 1, true),
                            new EmptyBorder(8, 12, 8, 12)
                    ));

                    JLabel info = new JLabel(
                            "<html><b>Màn " + st.getCode() + ": " + st.name + "</b>"
                                    + (st.isBoss ? " <font color='#FACC15'>[BOSS HÀNH TINH]</font>" : "")
                                    + "<br/><font color='#CBD5E1'>Giai đoạn: " + st.difficulty
                                    + " | Thưởng: +" + st.rewardGold + " Lõi</font></html>"
                    );
                    info.setForeground(unlocked ? TEXT_MAIN : TEXT_MUTED);
                    info.setFont(new Font("SansSerif", Font.PLAIN, 12));

                    JButton btnPick = createStyledButton(
                            unlocked ? "Chọn & Vào Màn" : "Chưa mở khóa",
                            unlocked ? ACCENT_GREEN : new Color(71, 85, 105),
                            unlocked
                    );
                    btnPick.setEnabled(unlocked);
                    btnPick.addActionListener(e -> {
                        selectStage(st.globalIndex);
                        dialog.dispose();
                        centerArenaPanel.startMatch();
                        centerArenaPanel.requestFocusInWindow();
                    });

                    row.add(info, BorderLayout.CENTER);
                    row.add(btnPick, BorderLayout.EAST);
                    list.add(row);
                }

                list.revalidate();
                list.repaint();
                refreshStageSideUI();
            }
        };

        btnPrev.addActionListener(e -> {
            viewedChapter = (viewedChapter - 2 + CHAPTER_COUNT) % CHAPTER_COUNT + 1;
            rebuildChapterList.run();
        });
        btnNext.addActionListener(e -> {
            viewedChapter = (viewedChapter % CHAPTER_COUNT) + 1;
            rebuildChapterList.run();
        });

        topBar.add(btnPrev, BorderLayout.WEST);
        topBar.add(lblChapter, BorderLayout.CENTER);
        topBar.add(btnNext, BorderLayout.EAST);

        rebuildChapterList.run();

        root.add(topBar, BorderLayout.NORTH);
        root.add(list, BorderLayout.CENTER);

        dialog.add(root, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private int weaponUpgradeCost() {
        long level = weaponLevel;
        return (int) Math.min(Integer.MAX_VALUE, 500.0 * level * level);
    }

    private void openUpgradeDialog() {
        JDialog dialog = createStyledModal("KHO ĐỒ - TÂN TRANG CHIẾN CƠ AURORA", 460, 300);

        JPanel box = new JPanel(new GridLayout(4, 1, 10, 10));
        box.setBackground(BG_PANEL);
        box.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(ACCENT_CYAN, 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));

        JLabel statusLbl = new JLabel("", SwingConstants.CENTER);
        statusLbl.setFont(new Font("SansSerif", Font.BOLD, 14));
        statusLbl.setForeground(ACCENT_GOLD);
        Runnable syncLbl = () -> statusLbl.setText(
                "Lõi Dữ Liệu: " + gold + "   |   Vũ khí: Lv." + weaponLevel + "   |   Giáp: Lv." + shieldLevel
        );
        syncLbl.run();

        JButton btnUpWeapon = createStyledButton("Nâng cấp Vũ khí (+Sát thương) - " + weaponUpgradeCost() + " Lõi", ACCENT_CYAN, true);
        btnUpWeapon.addActionListener(e -> {
            if (spendGold(weaponUpgradeCost())) {
                weaponLevel++;
                btnUpWeapon.setText("Nâng cấp Vũ khí (+Sát thương) - " + weaponUpgradeCost() + " Lõi");
                completeQuestById("Q_UPGRADE");
                syncLbl.run();
                refreshHangarCompactUI();
                refreshQuestCompactBar();
            }
        });

        JButton btnUpShield = createStyledButton("Nâng cấp Giáp & Thân tàu (+25 HP) - 200 Lõi", ACCENT_CYAN, true);
        btnUpShield.addActionListener(e -> {
            if (spendGold(200)) {
                shieldLevel++;
                completeQuestById("Q_UPGRADE");
                syncLbl.run();
                refreshHangarCompactUI();
                refreshQuestCompactBar();
                centerArenaPanel.repaint();
            }
        });

        JButton btnClose = createStyledButton("Hoàn tất", TEXT_MUTED, false);
        btnClose.addActionListener(e -> dialog.dispose());

        box.add(statusLbl);
        box.add(btnUpWeapon);
        box.add(btnUpShield);
        box.add(btnClose);

        JPanel pad = new JPanel(new BorderLayout());
        pad.setBackground(BG_DARK);
        pad.setBorder(new EmptyBorder(14, 14, 14, 14));
        pad.add(box, BorderLayout.CENTER);

        dialog.add(pad, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void openDecalDialog() {
        JDialog dialog = createStyledModal("KHO ĐỒ - TRANG TRÍ PHI THUYỀN", 430, 260);

        JPanel box = new JPanel(new GridLayout(3, 1, 10, 12));
        box.setBackground(BG_PANEL);
        box.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(ACCENT_GOLD, 1, true),
                new EmptyBorder(18, 20, 18, 20)
        ));

        JLabel title = new JLabel("Chọn màu động cơ & hào quang khiên phi thuyền:", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 13));
        title.setForeground(TEXT_MAIN);

        String[] decals = {"Vệt sáng Xanh", "Ngọn lửa Vàng Kim", "Vỏ thép Tím Thiên Hà"};
        JComboBox<String> decalCombo = new JComboBox<>(decals);
        decalCombo.setSelectedItem(selectedDecal);
        decalCombo.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JButton btnApply = createStyledButton("Áp dụng trang trí", ACCENT_GOLD, true);
        btnApply.addActionListener(e -> {
            selectedDecal = (String) decalCombo.getSelectedItem();
            refreshHangarCompactUI();
            centerArenaPanel.repaint();
            dialog.dispose();
        });

        box.add(title);
        box.add(decalCombo);
        box.add(btnApply);

        JPanel pad = new JPanel(new BorderLayout());
        pad.setBackground(BG_DARK);
        pad.setBorder(new EmptyBorder(14, 14, 14, 14));
        pad.add(box, BorderLayout.CENTER);

        dialog.add(pad, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void openMailDialog() {
        JDialog dialog = createStyledModal("HÒM THÔNG BÁO - LIÊN MINH TRÁI ĐẤT", 680, 410);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(BG_DARK);
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);

        JTextArea contentArea = new JTextArea("Chọn một thông báo bên trái để xem nội dung...");
        contentArea.setEditable(false);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        contentArea.setBackground(BG_CARD);
        contentArea.setForeground(TEXT_MAIN);
        contentArea.setBorder(new EmptyBorder(14, 14, 14, 14));

        JButton btnClaimMail = createStyledButton("Nhận quà đính kèm", ACCENT_GOLD, true);
        btnClaimMail.setVisible(false);
        final MailItem[] activeMailHolder = {null};

        btnClaimMail.addActionListener(e -> {
            MailItem m = activeMailHolder[0];
            if (m != null && m.goldGift > 0 && !m.claimed) {
                m.claimed = true;
                addGold(m.goldGift);
                btnClaimMail.setEnabled(false);
                btnClaimMail.setText("Đã nhận +" + m.goldGift + " Lõi");
            }
        });

        Runnable rebuildMailList = new Runnable() {
            @Override
            public void run() {
                listPanel.removeAll();
                for (MailItem mail : mailList) {
                    JPanel row = new JPanel(new BorderLayout(8, 4));
                    row.setBackground(BG_CARD);
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
                    row.setBorder(BorderFactory.createCompoundBorder(
                            new LineBorder(mail.read ? new Color(71, 85, 105) : ACCENT_CYAN, 1, true),
                            new EmptyBorder(8, 10, 8, 10)
                    ));

                    JLabel lbl = new JLabel((mail.read ? "" : "[Mới] ") + mail.title);
                    lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
                    lbl.setForeground(mail.read ? TEXT_MUTED : ACCENT_GOLD);

                    JButton btnOpen = createStyledButton("Đọc", ACCENT_CYAN, !mail.read);
                    btnOpen.addActionListener(ev -> {
                        mail.read = true;
                        activeMailHolder[0] = mail;
                        updateMailButtonBadge();
                        contentArea.setText(
                                "TIÊU ĐỀ: " + mail.title + "\n"
                                        + "NGƯỜI GỬI: " + mail.sender + "\n"
                                        + "----------------------------------------\n\n"
                                        + mail.content
                                        + (mail.goldGift > 0 ? "\n\nQuà đính kèm: +" + mail.goldGift + " Lõi Dữ Liệu" : "")
                        );
                        if (mail.goldGift > 0) {
                            btnClaimMail.setVisible(true);
                            btnClaimMail.setEnabled(!mail.claimed);
                            btnClaimMail.setText(mail.claimed ? "Đã nhận quà" : "Nhận +" + mail.goldGift + " Lõi");
                        } else {
                            btnClaimMail.setVisible(false);
                        }
                        run();
                    });

                    row.add(lbl, BorderLayout.CENTER);
                    row.add(btnOpen, BorderLayout.EAST);
                    listPanel.add(row);
                    listPanel.add(Box.createVerticalStrut(8));
                }
                listPanel.revalidate();
                listPanel.repaint();
            }
        };
        rebuildMailList.run();

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setPreferredSize(new Dimension(280, 0));
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);

        JPanel rightDetail = new JPanel(new BorderLayout(0, 8));
        rightDetail.setOpaque(false);
        rightDetail.add(contentArea, BorderLayout.CENTER);
        rightDetail.add(btnClaimMail, BorderLayout.SOUTH);

        root.add(scroll, BorderLayout.WEST);
        root.add(rightDetail, BorderLayout.CENTER);

        dialog.add(root, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void openQuestDialog() {
        JDialog dialog = createStyledModal("BẢNG NHIỆM VỤ CHIẾN DỊCH", 580, 380);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(BG_DARK);
        listPanel.setBorder(new EmptyBorder(14, 16, 14, 16));

        Runnable rebuildQuests = new Runnable() {
            @Override
            public void run() {
                listPanel.removeAll();
                for (QuestItem q : questList) {
                    JPanel row = new JPanel(new BorderLayout(10, 4));
                    row.setBackground(BG_CARD);
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
                    row.setBorder(BorderFactory.createCompoundBorder(
                            new LineBorder(new Color(51, 65, 85), 1, true),
                            new EmptyBorder(10, 14, 10, 14)
                    ));

                    JLabel info = new JLabel(
                            "<html><b>[" + q.type + "]</b> " + q.description
                                    + " <font color='#38BDF8'>(" + q.current + "/" + q.target + ")</font></html>"
                    );
                    info.setFont(new Font("SansSerif", Font.PLAIN, 13));
                    info.setForeground(TEXT_MAIN);

                    boolean canClaim = q.current >= q.target && !q.claimed;
                    JButton btnClaim = createStyledButton(
                            q.claimed ? "Đã nhận" : (canClaim ? "Nhận +" + q.reward + " Lõi" : "Đang làm"),
                            canClaim ? ACCENT_GREEN : new Color(71, 85, 105),
                            canClaim
                    );
                    btnClaim.setEnabled(canClaim);
                    btnClaim.addActionListener(e -> {
                        q.claimed = true;
                        addGold(q.reward);
                        refreshQuestCompactBar();
                        run();
                    });

                    row.add(info, BorderLayout.CENTER);
                    row.add(btnClaim, BorderLayout.EAST);
                    listPanel.add(row);
                    listPanel.add(Box.createVerticalStrut(8));
                }
                listPanel.revalidate();
                listPanel.repaint();
            }
        };
        rebuildQuests.run();

        dialog.add(new JScrollPane(listPanel), BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    // =========================================================================
    // 8. CÁC HÀM ĐỒNG BỘ DỮ LIỆU & TRẠNG THÁI UI
    // =========================================================================
    private StageInfo getSelectedStageInfo() {
        for (StageInfo s : stages) {
            if (s.globalIndex == selectedStageIndex) return s;
        }
        return stages.get(0);
    }

    private void selectStage(int stageIdx) {
        if (stageIdx < 1 || stageIdx > unlockedStageIndex || stageIdx > stages.size()) return;
        selectedStageIndex = stageIdx;
        viewedChapter = getSelectedStageInfo().chapter;
        centerArenaPanel.stopCombatToStandby();
        refreshStageSideUI();
    }

    private void completeStage(int stageIdx) {
        StageInfo st = getSelectedStageInfo();
        addGold(st.rewardGold);
        completeQuestById("Q_STAGE_ANY");
        if (st.chapter == 3) {
            completeQuestById("Q_JUPITER");
        }
        if (stageIdx == unlockedStageIndex && unlockedStageIndex < stages.size()) {
            unlockedStageIndex = Math.min(stages.size(), stageIdx + 1);
        }
        refreshStageSideUI();
        refreshHangarCompactUI();
        refreshQuestCompactBar();
        updateMailButtonBadge();
    }

    private void refreshAllLobbyUI() {
        goldLabel.setText("Lõi Dữ Liệu (Vàng): " + gold);
        viewedChapter = getSelectedStageInfo().chapter;
        refreshStageSideUI();
        refreshHangarCompactUI();
        refreshQuestCompactBar();
        updateMailButtonBadge();
        centerArenaPanel.stopCombatToStandby();
    }

    private void refreshStageSideUI() {
        StageInfo st = getSelectedStageInfo();
        chapterHeaderLabel.setText(chapterTitles[viewedChapter - 1]);
        selectedStageSummaryLabel.setText("Màn " + st.getCode() + ": " + st.name);
        stageMapCanvas.reloadChapterStages(viewedChapter);
        stageMapCanvas.repaint();
    }

    private void refreshHangarCompactUI() {
        hangarCompactLabel.setText(
                "<html><div style='text-align:center; line-height:1.35;'>"
                        + "Vũ khí: <b>Lv." + weaponLevel + "</b> | Giáp: <b>Lv." + shieldLevel + "</b><br/>"
                        + "Máu: <font color='#4ADE80'><b>" + getMaxPlayerHp() + "</b></font> | Sát thương: <font color='#F87171'><b>" + getCurrentDamageText() + "</b></font><br/>"
                        + "Súng: <font color='#38BDF8'>" + weaponShortNames[currentWeaponIndex] + "</font><br/>"
                        + "Decal: <font color='#FACC15'>" + selectedDecal + "</font>"
                        + "</div></html>"
        );
        shipPreviewCanvas.repaint();
    }

    private void refreshQuestCompactBar() {
        QuestItem featured = questList.get(0);
        int doneCount = 0;
        for (QuestItem q : questList) {
            if (q.current >= q.target) doneCount++;
        }
        for (QuestItem q : questList) {
            if (q.current >= q.target && !q.claimed) {
                featured = q;
                break;
            }
        }
        if (featured.claimed) {
            for (QuestItem q : questList) {
                if (!q.claimed) {
                    featured = q;
                    break;
                }
            }
        }

        questBarTitleLabel.setText("[" + featured.type + "] " + featured.description);
        questBarProgress.setMaximum(featured.target);
        questBarProgress.setValue(Math.min(featured.current, featured.target));
        questBarProgress.setString(Math.min(featured.current, featured.target) + "/" + featured.target);

        boolean canClaim = featured.current >= featured.target && !featured.claimed;
        btnQuickClaimQuest.setVisible(canClaim);
        if (canClaim) {
            btnQuickClaimQuest.setText("Nhận +" + featured.reward + " Lõi");
        }
        btnOpenQuestModal.setText("Mở Bảng Nhiệm Vụ (" + doneCount + "/" + questList.size() + ")");
    }

    private void updateMailButtonBadge() {
        int unread = 0;
        for (MailItem m : mailList) {
            if (!m.read) unread++;
        }
        btnTopMail.setText(unread > 0 ? "Hòm thông báo (" + unread + " mới)" : "Hòm thông báo");
    }

    private void completeQuestById(String id) {
        for (QuestItem q : questList) {
            if (q.id.equals(id) && q.current < q.target) {
                q.current++;
            }
        }
    }

    private boolean spendGold(int amount) {
        if (gold < amount) {
            JOptionPane.showMessageDialog(this, "Không đủ Lõi Dữ Liệu (Vàng)!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        gold -= amount;
        goldLabel.setText("Lõi Dữ Liệu (Vàng): " + gold);
        return true;
    }

    private void addGold(int amount) {
        gold += amount;
        goldLabel.setText("Lõi Dữ Liệu (Vàng): " + gold);
    }

    private JButton createStyledButton(String text, Color accent, boolean solid) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        if (solid) {
            btn.setBackground(accent);
            btn.setForeground(BG_DARK);
        } else {
            btn.setBackground(new Color(15, 22, 44));
            btn.setForeground(accent);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(accent, 1, true),
                    new EmptyBorder(6, 12, 6, 12)
            ));
        }
        return btn;
    }

    // =========================================================================
    // 9. NỀN VŨ TRỤ + HÀNH TINH GIỮA MÀN HÌNH CHỜ + LASER GÂY NỔ
    // =========================================================================
    private class StarfieldBackgroundPanel extends JPanel {
        private final List<Star> stars = new ArrayList<>();
        private final List<ExplosionSpark> sparks = new ArrayList<>();
        private final Random random = new Random();
        private final Timer twinkleTimer;
        private double phase = 0;
        private double cloudDrift = 0;

        private double shootingX = -100;
        private double shootingY = -100;
        private boolean shootingActive = false;

        private int laserCooldown = 35;
        private int laserFramesLeft = 0;
        private int explosionFramesLeft = 0;
        private final int maxExplosionFrames = 28;

        StarfieldBackgroundPanel() {
            setBackground(BG_DARK);
            rebuildStars(130);

            twinkleTimer = new Timer(33, e -> {
                if (!isShowing()) return;
                phase += 0.08;
                cloudDrift += 0.35;

                if (graphicsQualityIndex >= 1) {
                    if (!shootingActive && random.nextInt(140) == 0) {
                        shootingActive = true;
                        shootingX = random.nextInt(Math.max(1, getWidth() / 2));
                        shootingY = random.nextInt(Math.max(1, getHeight() / 3));
                    }
                    if (shootingActive) {
                        shootingX += 14;
                        shootingY += 7;
                        if (shootingX > getWidth() + 100 || shootingY > getHeight() + 100) {
                            shootingActive = false;
                        }
                    }
                } else {
                    shootingActive = false;
                }

                if (!topHeaderPanel.isVisible()) {
                    if (laserFramesLeft > 0) {
                        laserFramesLeft--;
                    } else if (laserCooldown > 0) {
                        laserCooldown--;
                    } else {
                        laserFramesLeft = 10;
                        explosionFramesLeft = maxExplosionFrames;
                        laserCooldown = 65 + random.nextInt(35);
                        spawnExplosionSparks();
                    }
                } else {
                    laserFramesLeft = 0;
                    explosionFramesLeft = 0;
                    sparks.clear();
                }

                if (explosionFramesLeft > 0) {
                    explosionFramesLeft--;
                }
                Iterator<ExplosionSpark> spIt = sparks.iterator();
                while (spIt.hasNext()) {
                    ExplosionSpark sp = spIt.next();
                    sp.x += sp.vx;
                    sp.y += sp.vy;
                    sp.vx *= 0.94;
                    sp.vy *= 0.94;
                    sp.life--;
                    if (sp.life <= 0) spIt.remove();
                }

                repaint();
            });
            twinkleTimer.start();
        }

        void stopTimer() {
            if (twinkleTimer != null) twinkleTimer.stop();
        }

        private void spawnExplosionSparks() {
            sparks.clear();
            for (int i = 0; i < 30; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double spd = 2.0 + random.nextDouble() * 5.8;
                sparks.add(new ExplosionSpark(
                        0, 0,
                        Math.cos(ang) * spd,
                        Math.sin(ang) * spd,
                        16 + random.nextInt(12),
                        3 + random.nextInt(4)
                ));
            }
        }

        void applyGraphicsQuality(int qualityIdx) {
            int count = (qualityIdx == 0) ? 55 : (qualityIdx == 1 ? 130 : 240);
            rebuildStars(count);
            repaint();
        }

        private void rebuildStars(int count) {
            stars.clear();
            for (int i = 0; i < count; i++) {
                stars.add(new Star(
                        random.nextDouble(),
                        random.nextDouble(),
                        1 + random.nextInt(3),
                        random.nextDouble() * Math.PI * 2,
                        0.04 + random.nextDouble() * 0.08,
                        random.nextBoolean()
                ));
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            GradientPaint gp = new GradientPaint(0, 0, new Color(6, 9, 22), 0, h, new Color(14, 22, 48));
            g2.setPaint(gp);
            g2.fillRect(0, 0, w, h);

            for (Star s : stars) {
                int x = (int) (s.nx * w);
                int y = (int) (s.ny * h);
                double wave = 0.5 + 0.5 * Math.sin(phase * s.speed * 15 + s.offset);
                int alpha = (int) (60 + wave * 195);

                Color starColor = s.warmTint
                        ? new Color(255, 244, 214, alpha)
                        : new Color(186, 230, 253, alpha);
                g2.setColor(starColor);
                g2.fillOval(x, y, s.size, s.size);

                if (graphicsQualityIndex >= 1 && s.size == 3 && wave > 0.78) {
                    g2.setColor(new Color(255, 255, 255, (int) (alpha * 0.75)));
                    g2.drawLine(x - 4, y + 1, x + 6, y + 1);
                    g2.drawLine(x + 1, y - 4, x + 1, y + 6);
                }
            }

            if (shootingActive) {
                GradientPaint tail = new GradientPaint(
                        (float) shootingX, (float) shootingY, new Color(255, 255, 255, 220),
                        (float) (shootingX - 70), (float) (shootingY - 35), new Color(56, 189, 248, 0)
                );
                g2.setPaint(tail);
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine((int) shootingX, (int) shootingY, (int) (shootingX - 70), (int) (shootingY - 35));
            }

            if (!topHeaderPanel.isVisible()) {
                drawTitlePlanetLaserAndExplosion(g2, w, h);
            }

            g2.dispose();
        }

        private void drawTitlePlanetLaserAndExplosion(Graphics2D g2, int w, int h) {
            int planetX = w / 2 + 15;
            int planetY = h / 2 + 25;
            int planetR = Math.max(92, Math.min(w, h) / 5);

            int shakeX = explosionFramesLeft > 16 ? random.nextInt(7) - 3 : 0;
            int shakeY = explosionFramesLeft > 16 ? random.nextInt(7) - 3 : 0;

            drawLivingPlanet(g2, planetX + shakeX, planetY + shakeY, planetR);

            int shipX = 86;
            int shipY = 96 + (int) (Math.sin(phase * 1.4) * 3);
            double angle = Math.atan2(planetY - shipY, planetX - shipX);

            int muzzleX = (int) (shipX + Math.cos(angle) * 24);
            int muzzleY = (int) (shipY + Math.sin(angle) * 24);

            int hitX = (int) (planetX - Math.cos(angle) * (planetR * 0.78));
            int hitY = (int) (planetY - Math.sin(angle) * (planetR * 0.78));

            if (laserFramesLeft > 0) {
                float alphaFactor = Math.min(1f, laserFramesLeft / 5f);
                if (glowEffectsEnabled) {
                    g2.setColor(new Color(239, 68, 68, (int) (110 * alphaFactor)));
                    g2.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(muzzleX, muzzleY, hitX, hitY);
                }

                g2.setColor(new Color(248, 113, 113, (int) (240 * alphaFactor)));
                g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(muzzleX, muzzleY, hitX, hitY);

                g2.setColor(new Color(255, 235, 238, (int) (255 * alphaFactor)));
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(muzzleX, muzzleY, hitX, hitY);
            }

            if (explosionFramesLeft > 0) {
                drawExplosionOnPlanet(g2, hitX + shakeX, hitY + shakeY);
            }

            AffineTransform oldTx = g2.getTransform();
            g2.translate(shipX, shipY);
            g2.rotate(angle);

            int flameLen = 12 + (int) (Math.sin(phase * 3.0) * 4);
            g2.setColor(new Color(56, 189, 248, 210));
            g2.fillPolygon(new int[]{-16, -16 - flameLen, -16}, new int[]{-5, 0, 5}, 3);

            g2.setColor(new Color(30, 64, 175));
            g2.fillPolygon(new int[]{-12, -18, 6}, new int[]{-16, -24, -6}, 3);
            g2.fillPolygon(new int[]{-12, -18, 6}, new int[]{16, 24, 6}, 3);

            g2.setColor(new Color(226, 232, 240));
            g2.fillPolygon(new int[]{24, -14, -8, -14}, new int[]{0, -12, 0, 12}, 4);
            g2.setColor(ACCENT_CYAN);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawPolygon(new int[]{24, -14, -8, -14}, new int[]{0, -12, 0, 12}, 4);

            g2.setColor(laserFramesLeft > 0 ? new Color(239, 68, 68) : ACCENT_CYAN);
            g2.fillOval(-2, -4, 9, 8);

            g2.setTransform(oldTx);
        }

        private void drawLivingPlanet(Graphics2D g2, int cx, int cy, int r) {
            if (glowEffectsEnabled) {
                int haloR = (int) (r * 1.35 + Math.sin(phase * 1.5) * 4);
                g2.setColor(new Color(56, 189, 248, 30));
                g2.fillOval(cx - haloR, cy - haloR, haloR * 2, haloR * 2);
            }

            AffineTransform oldTx = g2.getTransform();
            g2.translate(cx, cy);
            g2.rotate(Math.toRadians(-20));
            g2.setColor(new Color(148, 163, 184, 105));
            g2.setStroke(new BasicStroke(7f));
            g2.drawArc((int) (-r * 1.72), (int) (-r * 0.40), (int) (r * 3.44), (int) (r * 0.80), 0, 180);
            g2.setTransform(oldTx);

            GradientPaint bodyGrad = new GradientPaint(
                    cx - r, cy - r, new Color(56, 189, 248),
                    cx + r, cy + r, new Color(30, 27, 75)
            );
            g2.setPaint(bodyGrad);
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);

            Shape oldClip = g2.getClip();
            g2.setClip(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));

            int shift = (int) (cloudDrift % (r * 2));
            g2.setColor(new Color(14, 165, 233, 85));
            g2.fillRoundRect(cx - r + shift - r, cy - r / 2, r * 2, r / 4, 24, 24);
            g2.fillRoundRect(cx - r + shift + r, cy - r / 2, r * 2, r / 4, 24, 24);

            g2.setColor(new Color(129, 140, 248, 70));
            g2.fillRoundRect(cx - r - shift / 2, cy + r / 6, r * 2, r / 5, 24, 24);

            g2.setColor(new Color(15, 23, 42, 95));
            g2.fillOval(cx - r / 2, cy - r / 3, r / 3, r / 4);
            g2.fillOval(cx + r / 5, cy + r / 6, r / 4, r / 5);

            g2.setColor(new Color(5, 8, 20, 130));
            g2.fillArc(cx - r, cy - r, r * 2, r * 2, -85, 175);

            g2.setClip(oldClip);

            g2.setColor(new Color(125, 211, 252, 150));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawOval(cx - r, cy - r, r * 2, r * 2);

            g2.translate(cx, cy);
            g2.rotate(Math.toRadians(-20));
            g2.setColor(new Color(186, 230, 253, 145));
            g2.setStroke(new BasicStroke(6f));
            g2.drawArc((int) (-r * 1.72), (int) (-r * 0.40), (int) (r * 3.44), (int) (r * 0.80), 180, 180);
            g2.setTransform(oldTx);
        }

        private void drawExplosionOnPlanet(Graphics2D g2, int ex, int ey) {
            float progress = 1f - (explosionFramesLeft / (float) maxExplosionFrames);
            int shockR = (int) (18 + progress * 78);
            int alpha = Math.max(0, (int) ((1f - progress) * 240));

            g2.setColor(new Color(251, 146, 60, alpha));
            g2.setStroke(new BasicStroke(4f * (1f - progress) + 1f));
            g2.drawOval(ex - shockR, ey - shockR, shockR * 2, shockR * 2);

            int fireR = (int) (34 * (1f - progress * 0.55));
            g2.setColor(new Color(239, 68, 68, alpha));
            g2.fillOval(ex - fireR, ey - fireR, fireR * 2, fireR * 2);

            int midR = (int) (fireR * 0.7);
            g2.setColor(new Color(250, 204, 21, alpha));
            g2.fillOval(ex - midR, ey - midR, midR * 2, midR * 2);

            int coreR = (int) (fireR * 0.38);
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.fillOval(ex - coreR, ey - coreR, coreR * 2, coreR * 2);

            for (ExplosionSpark sp : sparks) {
                int pa = Math.min(255, sp.life * 14);
                g2.setColor(sp.life > 12 ? new Color(253, 224, 71, pa) : new Color(249, 115, 22, pa));
                g2.fillOval((int) (ex + sp.x) - sp.size / 2, (int) (ey + sp.y) - sp.size / 2, sp.size, sp.size);
            }
        }

        private static class ExplosionSpark {
            double x, y, vx, vy;
            int life;
            final int size;

            ExplosionSpark(double x, double y, double vx, double vy, int life, int size) {
                this.x = x;
                this.y = y;
                this.vx = vx;
                this.vy = vy;
                this.life = life;
                this.size = size;
            }
        }

        private static class Star {
            final double nx, ny;
            final int size;
            final double offset;
            final double speed;
            final boolean warmTint;

            Star(double nx, double ny, int size, double offset, double speed, boolean warmTint) {
                this.nx = nx;
                this.ny = ny;
                this.size = size;
                this.offset = offset;
                this.speed = speed;
                this.warmTint = warmTint;
            }
        }
    }

    // =========================================================================
    // 10. CÁC LỚP MÔ HÌNH DỮ LIỆU
    // =========================================================================
    private static class StageInfo {
        final int globalIndex;
        final int chapter;
        final int stageInChapter;
        final String name;
        final String difficulty;
        final int targetGoal;
        final int rewardGold;
        final boolean isBoss;

        StageInfo(int globalIndex, int chapter, int stageInChapter, String name, String difficulty, int targetGoal, int rewardGold, boolean isBoss) {
            this.globalIndex = globalIndex;
            this.chapter = chapter;
            this.stageInChapter = stageInChapter;
            this.name = name;
            this.difficulty = difficulty;
            this.targetGoal = targetGoal;
            this.rewardGold = rewardGold;
            this.isBoss = isBoss;
        }

        String getCode() {
            return chapter + "-" + stageInChapter;
        }
    }

    private static class MailItem {
        final String title;
        final String sender;
        final String content;
        final int goldGift;
        boolean claimed;
        boolean read;

        MailItem(String title, String sender, String content, int goldGift, boolean claimed, boolean read) {
            this.title = title;
            this.sender = sender;
            this.content = content;
            this.goldGift = goldGift;
            this.claimed = claimed;
            this.read = read;
        }
    }

    private static class QuestItem {
        final String id;
        final String type;
        final String description;
        int current;
        final int target;
        final int reward;
        boolean claimed;

        QuestItem(String id, String type, String description, int current, int target, int reward, boolean claimed) {
            this.id = id;
            this.type = type;
            this.description = description;
            this.current = current;
            this.target = target;
            this.reward = reward;
            this.claimed = claimed;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new SpaceShooterAlpha().setVisible(true);
        });
    }
}