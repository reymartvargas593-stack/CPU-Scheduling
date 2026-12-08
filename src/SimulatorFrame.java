import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

public class SimulatorFrame extends JFrame {

    // Obsidian Abyss Theme Colors
    private static final Color CANVAS_BG = new Color(11, 13, 18);
    private static final Color HEADER_GRADIENT_START = new Color(18, 23, 34);
    private static final Color HEADER_GRADIENT_END = new Color(30, 52, 72);
    private static final Color TEXT_PRIMARY = new Color(238, 244, 250);
    private static final Color TEXT_MUTED = new Color(148, 168, 190);

    private static final Color TRENCH_ACCENT = new Color(24, 92, 118);
    private static final Color TRENCH_SURFACE = new Color(16, 23, 33);
    private static final Color TRENCH_BORDER = new Color(68, 152, 184);

    private static final Color INDIGO_ACCENT = new Color(46, 56, 112);
    private static final Color INDIGO_SURFACE = new Color(18, 21, 35);
    private static final Color INDIGO_BORDER = new Color(112, 130, 212);

    private static final Color VIOLET_ACCENT = new Color(84, 38, 112);
    private static final Color VIOLET_SURFACE = new Color(22, 16, 32);
    private static final Color VIOLET_BORDER = new Color(166, 98, 214);

    private static final Color CYAN_ACCENT = new Color(20, 108, 116);
    private static final Color CYAN_SURFACE = new Color(15, 25, 28);
    private static final Color CYAN_BORDER = new Color(62, 184, 194);

    private static final Color MAGMA_SURFACE = new Color(25, 16, 22);
    private static final Color MAGMA_BORDER = new Color(214, 72, 102);

    private static final Color REMOVE_RED = new Color(148, 32, 48);
    private static final Color RESET_GRAY = new Color(56, 64, 78);

    private static final Color[] PROCESS_COLORS = {
            TRENCH_ACCENT,
            INDIGO_ACCENT,
            VIOLET_ACCENT,
            CYAN_ACCENT,
            new Color(122, 40, 68),
            new Color(34, 72, 128),
            new Color(62, 46, 118)
    };

    // Controls
    private final JComboBox<SchedulingEngine.Algorithm> algorithmDropdown;
    private final JTextField rowCountInput;
    private final JLabel quantumLabel;
    private final JTextField quantumInput;
    private final JCheckBox showMathCheckbox;
    private final JCheckBox animateCheckbox;
    private final JComboBox<String> speedDropdown;

    // Process Input & Output Tables
    private final DefaultTableModel processInputModel;
    private final JTable processInputTable;
    private final JLabel ruleHintLabel;

    private final DefaultTableModel resultTableModel;
    private final JTable resultTable;

    // Summary Tiles
    private final JLabel summaryAlgorithmLabel;
    private final JLabel summaryOrderLabel;
    private final JLabel summaryAvgTatLabel;
    private final JLabel summaryAvgWtLabel;
    private final JLabel summaryCpuActiveLabel;

    // Timeline & Computation Log
    private final AnimatedGanttPanel ganttPanel;
    private final JPanel computationCard;
    private final JTextArea computationTextArea;

    private SimulationResult latestResult;

    public SimulatorFrame() {
        super("CPU Scheduling Simulator ");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 880);
        setLocationRelativeTo(null);
        getContentPane().setBackground(CANVAS_BG);
        setLayout(new BorderLayout(12, 12));

        // Initialize core controls
        algorithmDropdown = createDropdown(SchedulingEngine.Algorithm.values(), 12);
        rowCountInput = createCenteredInput("4", 3);
        quantumLabel = createLabel("Quantum:");
        quantumInput = createCenteredInput("2", 3);

        showMathCheckbox = createCheckbox("Show Math", true);
        animateCheckbox = createCheckbox("Animate", true);
        speedDropdown = createDropdown(new String[]{"Slow", "Normal", "Fast"}, 11);
        speedDropdown.setSelectedIndex(1);

        ruleHintLabel = createRuleBadge();
        processInputModel = createEditableTableModel("Process ID", "Arrival (AT)", "Burst (BT)", "Priority");
        processInputTable = createStyledTable(processInputModel);

        summaryAlgorithmLabel = new JLabel("-");
        summaryOrderLabel = new JLabel("-");
        summaryAvgTatLabel = new JLabel("-");
        summaryAvgWtLabel = new JLabel("-");
        summaryCpuActiveLabel = new JLabel("-");

        ganttPanel = new AnimatedGanttPanel();
        resultTableModel = createReadOnlyTableModel("Process", "AT", "BT", "Priority", "CT", "TAT", "WT");
        resultTable = createStyledTable(resultTableModel);

        computationTextArea = createLogTextArea();
        computationCard = buildComputationCard();

        // Assemble layout
        add(buildHeaderBar(), BorderLayout.NORTH);

        JPanel workspace = new JPanel(new BorderLayout(12, 0));
        workspace.setOpaque(false);
        workspace.setBorder(new EmptyBorder(0, 14, 14, 14));
        workspace.add(buildLeftSidebar(), BorderLayout.WEST);
        workspace.add(buildRightDashboard(), BorderLayout.CENTER);
        add(workspace, BorderLayout.CENTER);

        // Register listeners
        algorithmDropdown.addActionListener(e -> refreshAlgorithmControls());
        rowCountInput.addActionListener(e -> resetRowsToCount());
        quantumInput.addActionListener(e -> runSimulation());
        speedDropdown.addActionListener(e -> applySelectedAnimationSpeed());
        showMathCheckbox.addActionListener(e -> toggleComputationCard());

        applySelectedAnimationSpeed();
        resetRowsToCount();
        refreshAlgorithmControls();
    }

    // --- LAYOUT BUILDERS ---

    private JPanel buildHeaderBar() {
        JPanel headerBar = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setPaint(new GradientPaint(0, 0, HEADER_GRADIENT_START, getWidth(), getHeight(), HEADER_GRADIENT_END));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        headerBar.setOpaque(false);
        headerBar.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, TRENCH_BORDER),
                new EmptyBorder(12, 18, 12, 18)
        ));

        JLabel title = new JLabel("CPU Scheduling Simulator");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("• FCFS • SJF • Round Robin • Priority Scheduling");
        subtitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        subtitle.setForeground(TEXT_MUTED);

        JPanel titleGroup = new JPanel(new GridLayout(2, 1, 0, 2));
        titleGroup.setOpaque(false);
        titleGroup.add(title);
        titleGroup.add(subtitle);

        JPanel presetGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        presetGroup.setBackground(TRENCH_SURFACE);
        presetGroup.setBorder(new CompoundBorder(new LineBorder(TRENCH_BORDER, 1), new EmptyBorder(4, 10, 4, 10)));

        JLabel samplesLabel = new JLabel("Samples:");
        samplesLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        samplesLabel.setForeground(Color.WHITE);

        JButton fcfsSample = createButton("FCFS", TRENCH_ACCENT);
        JButton sjfSample = createButton("SJF", CYAN_ACCENT);
        JButton rrSample = createButton("Round Robin", INDIGO_ACCENT);
        JButton prioritySample = createButton("Priority", VIOLET_ACCENT);

        fcfsSample.addActionListener(e -> applyPreset(SchedulingEngine.Algorithm.FCFS, "2", new int[][]{
                {0, 5, 1}, {1, 3, 2}, {2, 8, 3}, {3, 6, 4}
        }));
        sjfSample.addActionListener(e -> applyPreset(SchedulingEngine.Algorithm.SJF, "2", new int[][]{
                {0, 7, 1}, {2, 4, 2}, {4, 1, 3}, {5, 4, 4}
        }));
        rrSample.addActionListener(e -> applyPreset(SchedulingEngine.Algorithm.RR, "2", new int[][]{
                {0, 5, 1}, {1, 4, 2}, {2, 2, 3}, {4, 1, 4}
        }));
        prioritySample.addActionListener(e -> applyPreset(SchedulingEngine.Algorithm.PRIORITY, "2", new int[][]{
                {0, 4, 2}, {1, 3, 1}, {2, 1, 4}, {3, 5, 3}
        }));

        presetGroup.add(samplesLabel);
        presetGroup.add(fcfsSample);
        presetGroup.add(sjfSample);
        presetGroup.add(rrSample);
        presetGroup.add(prioritySample);

        headerBar.add(titleGroup, BorderLayout.WEST);
        headerBar.add(presetGroup, BorderLayout.EAST);
        return headerBar;
    }

    private JPanel buildLeftSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 10));
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(420, 0));

        sidebar.add(buildSettingsCard(), BorderLayout.NORTH);
        sidebar.add(buildProcessTableCard(), BorderLayout.CENTER);
        return sidebar;
    }

    private JPanel buildSettingsCard() {
        JPanel card = createSectionCard("Step 1: Choose Algorithm & Settings", TRENCH_ACCENT, TRENCH_SURFACE, TRENCH_BORDER);

        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);

        JPanel algorithmRow = new JPanel(new BorderLayout(8, 0));
        algorithmRow.setOpaque(false);
        algorithmRow.add(createLabel("Algorithm:"), BorderLayout.WEST);
        algorithmRow.add(algorithmDropdown, BorderLayout.CENTER);

        JButton setRowsButton = createButton("Set Rows", CYAN_ACCENT);
        JButton randomButton = createButton("Random Data", VIOLET_ACCENT);
        setRowsButton.addActionListener(e -> resetRowsToCount());
        randomButton.addActionListener(e -> fillRandomProcesses());

        JPanel countRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        countRow.setOpaque(false);
        countRow.add(createLabel("Count:"));
        countRow.add(rowCountInput);
        countRow.add(setRowsButton);
        countRow.add(randomButton);
        countRow.add(quantumLabel);
        countRow.add(quantumInput);

        JPanel optionsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        optionsRow.setOpaque(false);
        optionsRow.add(showMathCheckbox);
        optionsRow.add(animateCheckbox);
        optionsRow.add(speedDropdown);

        JButton runButton = createButton("RUN SIMULATION", TRENCH_ACCENT);
        JButton compareButton = createButton("COMPARE ALL", INDIGO_ACCENT);
        JButton replayButton = createButton("REPLAY CHART", VIOLET_ACCENT);
        JButton resetButton = createButton("RESET", RESET_GRAY);

        runButton.addActionListener(e -> runSimulation());
        compareButton.addActionListener(e -> showComparisonDialog());
        replayButton.addActionListener(e -> ganttPanel.startAnimation(true));
        resetButton.addActionListener(e -> resetSimulator());

        JPanel actionGrid = new JPanel(new GridLayout(2, 2, 8, 8));
        actionGrid.setBackground(INDIGO_SURFACE);
        actionGrid.setBorder(new CompoundBorder(new LineBorder(TRENCH_BORDER, 1), new EmptyBorder(8, 8, 8, 8)));
        actionGrid.add(runButton);
        actionGrid.add(compareButton);
        actionGrid.add(replayButton);
        actionGrid.add(resetButton);

        stack.add(algorithmRow);
        stack.add(Box.createVerticalStrut(8));
        stack.add(countRow);
        stack.add(Box.createVerticalStrut(6));
        stack.add(optionsRow);
        stack.add(Box.createVerticalStrut(8));
        stack.add(actionGrid);

        card.add(stack, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildProcessTableCard() {
        JPanel card = createSectionCard("Step 2: Enter Process Details", INDIGO_ACCENT, INDIGO_SURFACE, INDIGO_BORDER);

        JButton addRowButton = createButton("+ ADD ROW", CYAN_ACCENT);
        JButton removeRowButton = createButton("- REMOVE ROW", REMOVE_RED);
        addRowButton.addActionListener(e -> appendProcessRow());
        removeRowButton.addActionListener(e -> deleteLastProcessRow());

        JPanel rowButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        rowButtons.setOpaque(false);
        rowButtons.add(addRowButton);
        rowButtons.add(removeRowButton);

        JPanel topControls = new JPanel(new BorderLayout(0, 6));
        topControls.setOpaque(false);
        topControls.add(ruleHintLabel, BorderLayout.NORTH);
        topControls.add(rowButtons, BorderLayout.SOUTH);

        JScrollPane tableScroll = new JScrollPane(processInputTable);
        tableScroll.getViewport().setBackground(INDIGO_SURFACE);
        tableScroll.setBorder(new LineBorder(INDIGO_BORDER, 1));

        JLabel tipLabel = new JLabel("Tip: Click any cell to edit • AT >= 0, BT > 0, Priority >= 0 (1 = highest)");
        tipLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        tipLabel.setForeground(TEXT_MUTED);
        tipLabel.setBorder(new EmptyBorder(4, 2, 0, 2));

        card.add(topControls, BorderLayout.NORTH);
        card.add(tableScroll, BorderLayout.CENTER);
        card.add(tipLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildRightDashboard() {
        JPanel dashboard = new JPanel(new BorderLayout(10, 10));
        dashboard.setOpaque(false);

        JPanel summaryRow = new JPanel(new GridLayout(1, 5, 10, 0));
        summaryRow.setOpaque(false);
        summaryRow.add(createSummaryTile("Algorithm", summaryAlgorithmLabel, TRENCH_BORDER, TRENCH_SURFACE));
        summaryRow.add(createSummaryTile("Order", summaryOrderLabel, INDIGO_BORDER, INDIGO_SURFACE));
        summaryRow.add(createSummaryTile("Avg TAT", summaryAvgTatLabel, CYAN_BORDER, CYAN_SURFACE));
        summaryRow.add(createSummaryTile("Avg WT", summaryAvgWtLabel, VIOLET_BORDER, VIOLET_SURFACE));
        summaryRow.add(createSummaryTile("CPU Active", summaryCpuActiveLabel, MAGMA_BORDER, MAGMA_SURFACE));

        JPanel ganttCard = createSectionCard(
                "Step 3: Gantt Chart Timeline (Hover over a block for exact times)",
                CYAN_ACCENT, CYAN_SURFACE, CYAN_BORDER
        );
        JScrollPane ganttScroll = new JScrollPane(ganttPanel);
        ganttScroll.setPreferredSize(new Dimension(0, 132));
        ganttScroll.getViewport().setBackground(CYAN_SURFACE);
        ganttScroll.setBorder(new LineBorder(CYAN_BORDER, 1));
        ganttCard.add(ganttScroll, BorderLayout.CENTER);

        JPanel resultsCard = createSectionCard(
                "Step 4: Process Scheduling Results",
                TRENCH_ACCENT, TRENCH_SURFACE, TRENCH_BORDER
        );
        JScrollPane resultScroll = new JScrollPane(resultTable);
        resultScroll.getViewport().setBackground(TRENCH_SURFACE);
        resultScroll.setBorder(new LineBorder(TRENCH_BORDER, 1));
        resultsCard.add(resultScroll, BorderLayout.CENTER);

        JPanel upperSection = new JPanel(new BorderLayout(0, 10));
        upperSection.setOpaque(false);
        upperSection.add(summaryRow, BorderLayout.NORTH);
        upperSection.add(ganttCard, BorderLayout.CENTER);

        JPanel lowerSection = new JPanel(new GridLayout(2, 1, 0, 10));
        lowerSection.setOpaque(false);
        lowerSection.add(resultsCard);
        lowerSection.add(computationCard);

        dashboard.add(upperSection, BorderLayout.NORTH);
        dashboard.add(lowerSection, BorderLayout.CENTER);
        return dashboard;
    }

    private JPanel buildComputationCard() {
        JPanel card = createSectionCard(
                "Step 5: Step-by-Step Computation & Save",
                VIOLET_ACCENT, VIOLET_SURFACE, VIOLET_BORDER
        );

        JButton copyButton = createButton("Copy Steps", TRENCH_ACCENT);
        JButton saveTxtButton = createButton("Save .TXT", CYAN_ACCENT);
        JButton saveMdButton = createButton("Save .MD", INDIGO_ACCENT);

        copyButton.addActionListener(e -> copyStepsToClipboard());
        saveTxtButton.addActionListener(e -> saveAsTextFile());
        saveMdButton.addActionListener(e -> saveAsMarkdownFile());

        JPanel exportBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        exportBar.setOpaque(false);
        exportBar.add(copyButton);
        exportBar.add(saveTxtButton);
        exportBar.add(saveMdButton);

        JScrollPane logScroll = new JScrollPane(computationTextArea);
        logScroll.setBorder(new LineBorder(VIOLET_BORDER, 1));

        card.add(exportBar, BorderLayout.NORTH);
        card.add(logScroll, BorderLayout.CENTER);
        return card;
    }

    // --- UI COMPONENT FACTORIES ---

    private JPanel createSectionCard(String title, Color headerBg, Color bodyBg, Color borderColor) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(bodyBg);
        card.setBorder(new LineBorder(borderColor, 1));

        JPanel headerStrip = new JPanel(new BorderLayout());
        headerStrip.setBackground(headerBg);
        headerStrip.setBorder(new EmptyBorder(6, 12, 6, 12));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(Color.WHITE);
        headerStrip.add(titleLabel, BorderLayout.WEST);

        JPanel contentArea = new JPanel(new BorderLayout(6, 6));
        contentArea.setOpaque(false);
        contentArea.setBorder(new EmptyBorder(6, 10, 10, 10));

        card.add(headerStrip, BorderLayout.NORTH);
        card.add(contentArea, BorderLayout.CENTER);

        return new JPanel(new BorderLayout()) {
            {
                setOpaque(false);
                super.add(card, BorderLayout.CENTER);
            }

            @Override
            public Component add(Component comp) {
                return contentArea.add(comp);
            }

            @Override
            public void add(Component comp, Object constraints) {
                contentArea.add(comp, constraints);
            }
        };
    }

    private JButton createButton(String text, Color backgroundColor) {
        JButton button = new JButton(text);
        button.setBackground(backgroundColor);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 11));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new CompoundBorder(new LineBorder(Color.WHITE, 1), new EmptyBorder(6, 11, 6, 11)));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(backgroundColor.darker());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(backgroundColor);
            }
        });
        return button;
    }

    private JPanel createSummaryTile(String caption, JLabel valueLabel, Color borderColor, Color cardBg) {
        JPanel tile = new JPanel(new BorderLayout(0, 4));
        tile.setBackground(cardBg);
        Border outerLine = new LineBorder(borderColor, 1);
        Border leftStrip = BorderFactory.createMatteBorder(0, 4, 0, 0, borderColor);
        tile.setBorder(new CompoundBorder(new CompoundBorder(outerLine, leftStrip), new EmptyBorder(8, 10, 8, 10)));

        JLabel captionLabel = new JLabel(caption.toUpperCase());
        captionLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        captionLabel.setForeground(TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        valueLabel.setForeground(Color.WHITE);

        tile.add(captionLabel, BorderLayout.NORTH);
        tile.add(valueLabel, BorderLayout.CENTER);
        return tile;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT_PRIMARY);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return label;
    }

    private JTextField createCenteredInput(String initialValue, int columns) {
        JTextField field = new JTextField(initialValue, columns);
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setBackground(Color.WHITE);
        field.setForeground(CANVAS_BG);
        field.setFont(new Font("Segoe UI", Font.BOLD, 12));
        field.setBorder(new CompoundBorder(new LineBorder(TRENCH_BORDER, 1), new EmptyBorder(4, 6, 4, 6)));
        return field;
    }

    private <T> JComboBox<T> createDropdown(T[] items, int fontSize) {
        JComboBox<T> dropdown = new JComboBox<>(items);
        dropdown.setBackground(Color.WHITE);
        dropdown.setForeground(CANVAS_BG);
        dropdown.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
        dropdown.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return dropdown;
    }

    private JCheckBox createCheckbox(String label, boolean checked) {
        JCheckBox checkbox = new JCheckBox(label, checked);
        checkbox.setOpaque(false);
        checkbox.setForeground(TEXT_PRIMARY);
        checkbox.setFont(new Font("Segoe UI", Font.BOLD, 12));
        checkbox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return checkbox;
    }

    private JLabel createRuleBadge() {
        JLabel badge = new JLabel();
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(Color.WHITE);
        badge.setOpaque(true);
        badge.setBackground(TRENCH_ACCENT);
        badge.setBorder(new CompoundBorder(new LineBorder(INDIGO_BORDER, 1), new EmptyBorder(6, 8, 6, 8)));
        return badge;
    }

    private JTextArea createLogTextArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setBackground(new Color(9, 11, 16));
        area.setForeground(TEXT_PRIMARY);
        area.setCaretColor(Color.WHITE);
        area.setFont(new Font("Consolas", Font.PLAIN, 12));
        area.setBorder(new EmptyBorder(10, 12, 10, 12));
        return area;
    }

    private DefaultTableModel createEditableTableModel(Object... columns) {
        return new DefaultTableModel(columns, 0);
    }

    private DefaultTableModel createReadOnlyTableModel(Object... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setShowGrid(true);
        table.setGridColor(TRENCH_BORDER);
        table.setIntercellSpacing(new Dimension(6, 2));
        table.getTableHeader().setBackground(TRENCH_ACCENT);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setReorderingAllowed(false);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel cell = (JLabel) super.getTableCellRendererComponent(
                        tbl, value, isSelected, hasFocus, row, column);
                cell.setHorizontalAlignment(JLabel.CENTER);

                if (column == 0 && value != null) {
                    cell.setBackground(getProcessColor(value.toString()));
                    cell.setForeground(Color.WHITE);
                    cell.setFont(new Font("Segoe UI", Font.BOLD, 12));
                } else if (isSelected) {
                    cell.setBackground(TRENCH_ACCENT);
                    cell.setForeground(Color.WHITE);
                    cell.setFont(new Font("Segoe UI", Font.BOLD, 12));
                } else {
                    cell.setBackground(row % 2 == 0 ? new Color(13, 17, 25) : new Color(21, 28, 40));
                    cell.setForeground(TEXT_PRIMARY);
                    cell.setFont(new Font("Segoe UI", column >= 4 ? Font.BOLD : Font.PLAIN, 12));
                }
                return cell;
            }
        });
        return table;
    }

    private static Color getProcessColor(String processId) {
        if (processId == null) {
            return PROCESS_COLORS[0];
        }
        String numbersOnly = processId.replaceAll("\\D+", "");
        if (!numbersOnly.isEmpty()) {
            try {
                int index = Math.max(0, Integer.parseInt(numbersOnly) - 1);
                return PROCESS_COLORS[index % PROCESS_COLORS.length];
            } catch (NumberFormatException ignored) {
            }
        }
        return PROCESS_COLORS[Math.abs(processId.hashCode()) % PROCESS_COLORS.length];
    }

    // --- TABLE & SIMULATION ACTIONS ---

    private void stopActiveTableEdit() {
        if (processInputTable.isEditing()) {
            processInputTable.getCellEditor().stopCellEditing();
        }
    }

    private void appendProcessRow() {
        stopActiveTableEdit();
        int nextNumber = processInputModel.getRowCount() + 1;
        if (nextNumber > 100) {
            showWarning("Maximum of 100 processes reached.");
            return;
        }
        processInputModel.addRow(new Object[]{"P" + nextNumber, nextNumber - 1, 4, 1});
        rowCountInput.setText(String.valueOf(processInputModel.getRowCount()));
    }

    private void deleteLastProcessRow() {
        stopActiveTableEdit();
        int rowCount = processInputModel.getRowCount();
        if (rowCount <= 1) {
            showWarning("At least 1 process is required.");
            return;
        }
        processInputModel.removeRow(rowCount - 1);
        rowCountInput.setText(String.valueOf(processInputModel.getRowCount()));
    }

    private void resetRowsToCount() {
        stopActiveTableEdit();
        int count;
        try {
            count = Integer.parseInt(rowCountInput.getText().trim());
            if (count <= 0 || count > 100) {
                showWarning("Enter a process count between 1 and 100.");
                return;
            }
        } catch (NumberFormatException ex) {
            showWarning("Process count must be a whole number.");
            return;
        }

        processInputModel.setRowCount(0);
        for (int i = 0; i < count; i++) {
            processInputModel.addRow(new Object[]{"P" + (i + 1), i, 4, 1});
        }
        refreshAlgorithmControls();
    }

    private void fillRandomProcesses() {
        stopActiveTableEdit();
        if (processInputModel.getRowCount() == 0) {
            resetRowsToCount();
        }
        int count = processInputModel.getRowCount();
        Random random = new Random();
        for (int i = 0; i < count; i++) {
            int arrival = (i == 0) ? 0 : random.nextInt(Math.max(3, count * 2));
            int burst = 1 + random.nextInt(8);
            int priority = 1 + random.nextInt(5);
            processInputModel.setValueAt(arrival, i, 1);
            processInputModel.setValueAt(burst, i, 2);
            processInputModel.setValueAt(priority, i, 3);
        }
        runSimulation();
    }

    private void applyPreset(SchedulingEngine.Algorithm algorithm, String quantum, int[][] sampleRows) {
        stopActiveTableEdit();
        algorithmDropdown.setSelectedItem(algorithm);
        quantumInput.setText(quantum);
        rowCountInput.setText(String.valueOf(sampleRows.length));

        processInputModel.setRowCount(0);
        for (int i = 0; i < sampleRows.length; i++) {
            processInputModel.addRow(new Object[]{
                    "P" + (i + 1), sampleRows[i][0], sampleRows[i][1], sampleRows[i][2]
            });
        }
        refreshAlgorithmControls();
        runSimulation();
    }

    private void refreshAlgorithmControls() {
        SchedulingEngine.Algorithm selected = (SchedulingEngine.Algorithm) algorithmDropdown.getSelectedItem();
        boolean isRoundRobin = selected == SchedulingEngine.Algorithm.RR;
        boolean isPriority = selected == SchedulingEngine.Algorithm.PRIORITY;

        quantumLabel.setVisible(isRoundRobin);
        quantumInput.setVisible(isRoundRobin);

        setColumnVisible(processInputTable, 3, isPriority);
        setColumnVisible(resultTable, 3, isPriority);

        if (selected == SchedulingEngine.Algorithm.FCFS) {
            ruleHintLabel.setText("FCFS: Earlier arrival time (AT) goes first.");
        } else if (selected == SchedulingEngine.Algorithm.SJF) {
            ruleHintLabel.setText("SJF: Shortest burst time (BT) among arrived jobs goes first.");
        } else if (selected == SchedulingEngine.Algorithm.RR) {
            ruleHintLabel.setText("Round Robin: Each job gets up to Quantum time per turn.");
        } else {
            ruleHintLabel.setText("Priority: Smaller priority number runs first.");
        }
    }

    private void setColumnVisible(JTable table, int columnIndex, boolean visible) {
        if (columnIndex < 0 || columnIndex >= table.getColumnModel().getColumnCount()) {
            return;
        }
        TableColumn column = table.getColumnModel().getColumn(columnIndex);
        if (visible) {
            column.setMinWidth(55);
            column.setMaxWidth(120);
            column.setPreferredWidth(72);
        } else {
            column.setMinWidth(0);
            column.setMaxWidth(0);
            column.setPreferredWidth(0);
        }
    }

    private int readValidQuantum() {
        SchedulingEngine.Algorithm selected = (SchedulingEngine.Algorithm) algorithmDropdown.getSelectedItem();
        if (selected != SchedulingEngine.Algorithm.RR) {
            try {
                int q = Integer.parseInt(quantumInput.getText().trim());
                return q > 0 ? q : 2;
            } catch (NumberFormatException ignored) {
                return 2;
            }
        }
        try {
            int quantum = Integer.parseInt(quantumInput.getText().trim());
            if (quantum <= 0) {
                showWarning("Time Quantum must be a positive integer greater than 0.");
                return -1;
            }
            return quantum;
        } catch (NumberFormatException ex) {
            showWarning("Time Quantum must be a valid integer.");
            return -1;
        }
    }

    private List<ProcessItem> readValidProcesses(boolean enforcePriority) {
        stopActiveTableEdit();
        SchedulingEngine.Algorithm selected = (SchedulingEngine.Algorithm) algorithmDropdown.getSelectedItem();
        boolean validatePriority = enforcePriority || (selected == SchedulingEngine.Algorithm.PRIORITY);

        int rowCount = processInputModel.getRowCount();
        if (rowCount == 0) {
            showWarning("Please add at least one process first.");
            return null;
        }

        List<ProcessItem> processes = new ArrayList<>();
        for (int row = 0; row < rowCount; row++) {
            String pid = String.valueOf(processInputModel.getValueAt(row, 0)).trim();
            if (pid.isEmpty()) {
                showWarning("Process ID in row " + (row + 1) + " cannot be empty.");
                return null;
            }
            try {
                int arrival = Integer.parseInt(String.valueOf(processInputModel.getValueAt(row, 1)).trim());
                int burst = Integer.parseInt(String.valueOf(processInputModel.getValueAt(row, 2)).trim());
                int priority = parsePriorityCell(row, validatePriority);

                if (arrival < 0) {
                    showWarning("Arrival Time for " + pid + " cannot be negative.");
                    return null;
                }
                if (burst <= 0) {
                    showWarning("Burst Time for " + pid + " must be greater than 0.");
                    return null;
                }
                if (priority < 0) {
                    showWarning("Priority for " + pid + " cannot be negative.");
                    return null;
                }
                processes.add(new ProcessItem(pid, arrival, burst, priority));
            } catch (NumberFormatException ex) {
                showWarning("Invalid number in row " + (row + 1) + " (" + pid + "). Please enter whole numbers.");
                return null;
            }
        }
        return processes;
    }

    private int parsePriorityCell(int row, boolean strict) {
        String raw = String.valueOf(processInputModel.getValueAt(row, 3)).trim();
        if (strict) {
            return Integer.parseInt(raw);
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private void runSimulation() {
        SchedulingEngine.Algorithm algorithm = (SchedulingEngine.Algorithm) algorithmDropdown.getSelectedItem();
        int quantum = readValidQuantum();
        if (quantum <= 0) {
            return;
        }

        List<ProcessItem> processes = readValidProcesses(false);
        if (processes == null) {
            return;
        }

        latestResult = SchedulingEngine.simulate(algorithm, processes, quantum);
        renderSimulationResult(latestResult, algorithm == SchedulingEngine.Algorithm.PRIORITY);
    }

    private void renderSimulationResult(SimulationResult result, boolean showPriority) {
        summaryAlgorithmLabel.setText(result.getAlgorithmName());
        summaryOrderLabel.setText(String.join(" -> ", result.getExecutionOrder()));
        summaryAvgTatLabel.setText(String.format("%.2f ms", result.getAverageTurnaroundTime()));
        summaryAvgWtLabel.setText(String.format("%.2f ms", result.getAverageWaitingTime()));
        summaryCpuActiveLabel.setText(String.format("%.1f%%", result.getCpuUtilizationPercent()));

        ganttPanel.setBlocks(result.getGanttBlocks(), animateCheckbox.isSelected());

        resultTableModel.setRowCount(0);
        for (ProcessItem process : result.getProcesses()) {
            resultTableModel.addRow(new Object[]{
                    process.getProcessId(),
                    process.getArrivalTime(),
                    process.getBurstTime(),
                    showPriority ? process.getPriority() : "-",
                    process.getCompletionTime(),
                    process.getTurnaroundTime(),
                    process.getWaitingTime()
            });
        }
        setColumnVisible(resultTable, 3, showPriority);

        computationTextArea.setText(result.getComputationSteps());
        computationTextArea.setCaretPosition(0);
        toggleComputationCard();
    }

    private void toggleComputationCard() {
        computationCard.setVisible(showMathCheckbox.isSelected());
        revalidate();
        repaint();
    }

    private void showComparisonDialog() {
        List<ProcessItem> processes = readValidProcesses(true);
        if (processes == null) {
            return;
        }
        int quantum = readValidQuantum();
        if (quantum <= 0) {
            return;
        }

        DefaultTableModel comparisonModel = createReadOnlyTableModel(
                "Algorithm", "Execution Order", "Avg TAT", "Avg WT", "CPU Active"
        );

        for (SchedulingEngine.Algorithm algorithm : SchedulingEngine.Algorithm.values()) {
            SimulationResult result = SchedulingEngine.simulate(algorithm, processes, quantum);
            comparisonModel.addRow(new Object[]{
                    result.getAlgorithmName(),
                    String.join(" -> ", result.getExecutionOrder()),
                    String.format("%.2f ms", result.getAverageTurnaroundTime()),
                    String.format("%.2f ms", result.getAverageWaitingTime()),
                    String.format("%.1f%%", result.getCpuUtilizationPercent())
            });
        }

        JDialog dialog = new JDialog(this, "Algorithm Comparison (Quantum = " + quantum + ")", true);
        dialog.setSize(860, 300);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().setBackground(CANVAS_BG);

        JTable table = new JTable(comparisonModel);
        table.setRowHeight(30);
        table.setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.setBackground(INDIGO_SURFACE);
        table.setForeground(TEXT_PRIMARY);
        table.getTableHeader().setBackground(TRENCH_ACCENT);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        JButton closeButton = createButton("Close", TRENCH_ACCENT);
        closeButton.addActionListener(e -> dialog.dispose());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.add(closeButton);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(12, 12, 12, 12));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);

        dialog.add(content, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    // --- EXPORT & CLIPBOARD ---

    private void copyStepsToClipboard() {
        String steps = computationTextArea.getText();
        if (steps == null || steps.trim().isEmpty()) {
            showWarning("Run a simulation first before copying steps.");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(steps), null);
        JOptionPane.showMessageDialog(this, "Step-by-step computation copied to clipboard.", "Copied", JOptionPane.INFORMATION_MESSAGE);
    }

    private void saveAsTextFile() {
        if (latestResult == null) {
            showWarning("Run a simulation first before saving a report.");
            return;
        }
        StringBuilder report = new StringBuilder();
        report.append("CPU SCHEDULING SIMULATION REPORT\n");
        report.append("============================================================\n");
        report.append("Algorithm       : ").append(latestResult.getAlgorithmName()).append("\n");
        report.append("Execution Order : ").append(String.join(" -> ", latestResult.getExecutionOrder())).append("\n");
        report.append(String.format("Average TAT     : %.2f ms%n", latestResult.getAverageTurnaroundTime()));
        report.append(String.format("Average WT      : %.2f ms%n", latestResult.getAverageWaitingTime()));
        report.append("------------------------------------------------------------\n");
        report.append("PID\tAT\tBT\tPrio\tCT\tTAT\tWT\n");
        for (ProcessItem p : latestResult.getProcesses()) {
            report.append(String.format("%s\t%d\t%d\t%d\t%d\t%d\t%d%n",
                    p.getProcessId(), p.getArrivalTime(), p.getBurstTime(), p.getPriority(),
                    p.getCompletionTime(), p.getTurnaroundTime(), p.getWaitingTime()));
        }
        report.append("\n").append(latestResult.getComputationSteps());

        promptAndSaveFile("Save Simulation Report (.txt)", "simulation-report.txt", "Text Files (*.txt)", "txt", report.toString());
    }

    private void saveAsMarkdownFile() {
        if (latestResult == null) {
            showWarning("Run a simulation first before saving a Markdown summary.");
            return;
        }
        StringBuilder md = new StringBuilder();
        md.append("# CPU Scheduling Simulation Summary\n\n");
        md.append("- **Algorithm:** ").append(latestResult.getAlgorithmName()).append("\n");
        md.append("- **Execution Order:** ").append(String.join(" -> ", latestResult.getExecutionOrder())).append("\n");
        md.append(String.format("- **Average Turnaround Time (TAT):** %.2f ms%n", latestResult.getAverageTurnaroundTime()));
        md.append(String.format("- **Average Waiting Time (WT):** %.2f ms%n%n", latestResult.getAverageWaitingTime()));
        md.append("| Process | AT | BT | Priority | CT | TAT | WT |\n");
        md.append("| --- | --- | --- | --- | --- | --- | --- |\n");
        for (ProcessItem p : latestResult.getProcesses()) {
            md.append(String.format("| %s | %d | %d | %d | %d | %d | %d |%n",
                    p.getProcessId(), p.getArrivalTime(), p.getBurstTime(), p.getPriority(),
                    p.getCompletionTime(), p.getTurnaroundTime(), p.getWaitingTime()));
        }
        md.append("\n### Step-by-Step Computation\n```text\n");
        md.append(latestResult.getComputationSteps());
        md.append("```\n");

        promptAndSaveFile("Save Simulation Summary (.md)", "CPU-Scheduling-Summary.md", "Markdown Files (*.md)", "md", md.toString());
    }

    private void promptAndSaveFile(String dialogTitle, String defaultFileName, String filterLabel, String extension, String content) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(dialogTitle);
        chooser.setSelectedFile(new File(defaultFileName));
        chooser.setFileFilter(new FileNameExtensionFilter(filterLabel, extension));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase().endsWith("." + extension)) {
                target = new File(target.getParentFile(), target.getName() + "." + extension);
            }
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8))) {
                writer.write(content);
                JOptionPane.showMessageDialog(this, "Saved to:\n" + target.getAbsolutePath(), "Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                showWarning("Could not save file: " + ex.getMessage());
            }
        }
    }

    private void applySelectedAnimationSpeed() {
        String speed = String.valueOf(speedDropdown.getSelectedItem());
        if ("Slow".equals(speed)) {
            ganttPanel.setStepSize(0.06);
        } else if ("Fast".equals(speed)) {
            ganttPanel.setStepSize(0.28);
        } else {
            ganttPanel.setStepSize(0.14);
        }
    }

    private void resetSimulator() {
        latestResult = null;
        rowCountInput.setText("4");
        quantumInput.setText("2");
        algorithmDropdown.setSelectedIndex(0);
        showMathCheckbox.setSelected(true);
        animateCheckbox.setSelected(true);
        speedDropdown.setSelectedIndex(1);
        resetRowsToCount();

        summaryAlgorithmLabel.setText("-");
        summaryOrderLabel.setText("-");
        summaryAvgTatLabel.setText("-");
        summaryAvgWtLabel.setText("-");
        summaryCpuActiveLabel.setText("-");
        ganttPanel.setBlocks(Collections.emptyList(), false);
        resultTableModel.setRowCount(0);
        computationTextArea.setText("");
        toggleComputationCard();
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Check Input", JOptionPane.WARNING_MESSAGE);
    }

    // --- ANIMATED GANTT CHART COMPONENT ---

    private static class AnimatedGanttPanel extends JPanel {
        private static final int UNIT_WIDTH_PX = 44;
        private static final int MARGIN_X = 26;
        private static final int BAR_TOP_Y = 22;
        private static final int BAR_HEIGHT = 46;

        private List<GanttBlock> blocks = Collections.emptyList();
        private final Timer timer;
        private int completedBlocks = 0;
        private double activeBlockProgress = 0.0;
        private double stepSize = 0.14;

        public AnimatedGanttPanel() {
            setBackground(CYAN_SURFACE);
            timer = new Timer(25, e -> advanceFrame());
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    updateHoverTooltip(e.getX(), e.getY());
                }
            });
        }

        private void updateHoverTooltip(int mouseX, int mouseY) {
            if (blocks.isEmpty() || mouseY < BAR_TOP_Y || mouseY > BAR_TOP_Y + BAR_HEIGHT) {
                setToolTipText(null);
                return;
            }
            int x = MARGIN_X;
            for (GanttBlock block : blocks) {
                int duration = Math.max(1, block.getDuration());
                int width = duration * UNIT_WIDTH_PX;
                if (mouseX >= x && mouseX <= x + width) {
                    String type = block.isIdle() ? "Idle" : "Process";
                    setToolTipText(String.format("%s (%s): %d -> %d (Duration: %d)",
                            block.getLabel(), type, block.getStartTime(), block.getEndTime(), duration));
                    return;
                }
                x += width;
            }
            setToolTipText(null);
        }

        public void setStepSize(double stepSize) {
            this.stepSize = stepSize;
        }

        public void setBlocks(List<GanttBlock> newBlocks, boolean animate) {
            timer.stop();
            this.blocks = (newBlocks != null) ? newBlocks : Collections.emptyList();

            int totalTime = this.blocks.isEmpty() ? 0 : this.blocks.get(this.blocks.size() - 1).getEndTime();
            int panelWidth = Math.max(700, MARGIN_X * 2 + totalTime * UNIT_WIDTH_PX);
            setPreferredSize(new Dimension(panelWidth, 108));

            if (this.blocks.isEmpty()) {
                completedBlocks = 0;
                activeBlockProgress = 0.0;
                revalidate();
                repaint();
            } else if (animate) {
                startAnimation(true);
            } else {
                completedBlocks = this.blocks.size();
                activeBlockProgress = 1.0;
                revalidate();
                repaint();
            }
        }

        public void startAnimation(boolean restart) {
            if (blocks.isEmpty()) {
                return;
            }
            timer.stop();
            if (restart) {
                completedBlocks = 0;
                activeBlockProgress = 0.0;
            }
            timer.start();
            revalidate();
            repaint();
        }

        private void advanceFrame() {
            if (blocks.isEmpty() || completedBlocks >= blocks.size()) {
                completedBlocks = blocks.size();
                activeBlockProgress = 1.0;
                timer.stop();
                repaint();
                return;
            }

            activeBlockProgress += stepSize;
            if (activeBlockProgress >= 1.0) {
                completedBlocks++;
                if (completedBlocks >= blocks.size()) {
                    completedBlocks = blocks.size();
                    activeBlockProgress = 1.0;
                    timer.stop();
                } else {
                    activeBlockProgress = 0.0;
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (blocks.isEmpty()) {
                g2.setColor(TEXT_MUTED);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2.drawString("Click RUN SIMULATION or pick a sample above to view the timeline.", MARGIN_X, BAR_TOP_Y + 26);
                return;
            }

            int x = MARGIN_X;
            int playheadX = MARGIN_X;

            for (int i = 0; i < blocks.size(); i++) {
                GanttBlock block = blocks.get(i);
                int duration = Math.max(1, block.getDuration());
                int fullWidth = duration * UNIT_WIDTH_PX;
                Color fillColor = block.isIdle() ? new Color(36, 46, 58) : getProcessColor(block.getLabel());

                double progress = (i < completedBlocks) ? 1.0
                        : (i == completedBlocks) ? Math.min(1.0, Math.max(0.0, activeBlockProgress)) : 0.0;

                g2.setStroke(new BasicStroke(1.0f));
                g2.setColor(CYAN_BORDER);
                g2.drawRoundRect(x + 1, BAR_TOP_Y, Math.max(4, fullWidth - 2), BAR_HEIGHT, 10, 10);

                int drawnWidth = (int) Math.round(fullWidth * progress);
                if (drawnWidth > 2) {
                    g2.setColor(fillColor);
                    g2.fillRoundRect(x + 1, BAR_TOP_Y, Math.max(4, drawnWidth - 2), BAR_HEIGHT, 10, 10);

                    g2.setStroke(new BasicStroke(1.5f));
                    g2.setColor(Color.WHITE);
                    g2.drawRoundRect(x + 1, BAR_TOP_Y, Math.max(4, drawnWidth - 2), BAR_HEIGHT, 10, 10);

                    if (progress > 0.35) {
                        g2.setColor(Color.WHITE);
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                        String label = block.getLabel();
                        int textWidth = g2.getFontMetrics().stringWidth(label);
                        g2.drawString(label, x + (fullWidth - textWidth) / 2, BAR_TOP_Y + BAR_HEIGHT / 2 + 4);
                    }
                }

                g2.setColor(TEXT_PRIMARY);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                String startLabel = String.valueOf(block.getStartTime());
                g2.drawString(startLabel, x - g2.getFontMetrics().stringWidth(startLabel) / 2, BAR_TOP_Y + BAR_HEIGHT + 18);

                if (i == blocks.size() - 1) {
                    String endLabel = String.valueOf(block.getEndTime());
                    g2.drawString(endLabel, x + fullWidth - g2.getFontMetrics().stringWidth(endLabel) / 2, BAR_TOP_Y + BAR_HEIGHT + 18);
                }

                if (i < completedBlocks) {
                    playheadX = x + fullWidth;
                } else if (i == completedBlocks) {
                    playheadX = x + drawnWidth;
                }

                x += fullWidth;
            }

            if (timer.isRunning()) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawLine(playheadX, BAR_TOP_Y - 6, playheadX, BAR_TOP_Y + BAR_HEIGHT + 6);
                g2.fillOval(playheadX - 4, BAR_TOP_Y - 10, 8, 8);
            }
        }
    }
}