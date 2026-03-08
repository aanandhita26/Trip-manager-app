package com.tripmanager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.ArrayList;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.BufferedReader;
import org.json.JSONArray;
import org.json.JSONObject;
import javax.swing.table.DefaultTableModel;
import javax.swing.SpinnerDateModel;
import javax.swing.JSpinner;
import java.util.Date;
import javax.swing.JComboBox;
import javax.swing.table.DefaultTableCellRenderer;
import java.net.URLEncoder;

public class TripManagerSwingApp extends JFrame {
    private JPanel mainPanel;
    private JPanel tripListPanel;
    private DefaultListModel<String> tripListModel;
    private JList<String> tripList;
    private JButton addTripButton;
    private JButton deleteTripButton;
    private JButton openTripButton;
    private JPanel tripDetailPanel;
    private Trip currentTrip;

    private static final String API_BASE = "http://localhost:8080/api/trips";
    private List<Trip> trips = new ArrayList<>();

    // Trip model for Swing
    static class Trip {
        int id;
        String name;
        String destinationCity;
        String startDate;
        String endDate;
        double totalBudget;
        public String toString() {
            return name + " (" + destinationCity + ")";
        }
    }

    public TripManagerSwingApp() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // fallback to default
        }
        setTitle("Trip Manager");
        setSize(1000, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setupTripListPanel();
        mainPanel.add(tripListPanel, BorderLayout.CENTER);
        setContentPane(mainPanel);
        loadTripsFromBackend();
    }

    private void setupTripListPanel() {
        tripListPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                int w = getWidth(), h = getHeight();
                Color color1 = new Color(230, 245, 255);
                Color color2 = new Color(200, 220, 255);
                g2d.setPaint(new GradientPaint(0, 0, color1, 0, h, color2));
                g2d.fillRect(0, 0, w, h);
            }
        };
        tripListPanel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        // Header
        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        headerPanel.setOpaque(false);
        headerPanel.add(Box.createHorizontalStrut(12));
        JLabel titleLabel = new JLabel("Your Trips");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        titleLabel.setForeground(new Color(0, 102, 204));
        headerPanel.add(titleLabel);
        tripListPanel.add(headerPanel, BorderLayout.NORTH);

        // Trip list with custom renderer
        tripListModel = new DefaultListModel<>();
        tripList = new JList<>(tripListModel);
        tripList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JPanel card = new JPanel(new BorderLayout());
                card.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
                card.setBackground(isSelected ? new Color(180, 220, 255) : new Color(255, 255, 255));
                card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createEmptyBorder(8, 8, 8, 8),
                    BorderFactory.createLineBorder(new Color(200, 220, 240), 2, true)));
                JLabel nameLabel = new JLabel(value.toString());
                nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
                nameLabel.setForeground(new Color(0, 102, 204));
                card.add(nameLabel, BorderLayout.CENTER);
                card.setPreferredSize(new Dimension(0, 48));
                return card;
            }
        });
        tripList.setSelectionBackground(new Color(180, 220, 255));
        tripList.setSelectionForeground(new Color(0, 102, 204));
        tripList.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        tripList.setFixedCellHeight(64);
        JScrollPane scrollPane = new JScrollPane(tripList);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        scrollPane.getViewport().setBackground(new Color(240, 250, 255));
        tripListPanel.add(scrollPane, BorderLayout.CENTER);

        // Toolbar for actions
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 10));
        toolbar.setOpaque(false);
        addTripButton = new JButton("Add Trip");
        deleteTripButton = new JButton("Delete Trip");
        openTripButton = new JButton("Open Trip");
        addTripButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        deleteTripButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        openTripButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
        addTripButton.setBackground(new Color(220, 240, 255));
        deleteTripButton.setBackground(new Color(255, 220, 220));
        openTripButton.setBackground(new Color(220, 255, 220));
        addTripButton.setFocusPainted(false);
        deleteTripButton.setFocusPainted(false);
        openTripButton.setFocusPainted(false);
        toolbar.add(addTripButton);
        toolbar.add(deleteTripButton);
        toolbar.add(openTripButton);
        tripListPanel.add(toolbar, BorderLayout.SOUTH);

        // Event listeners
        addTripButton.addActionListener(e -> showAddTripDialog());
        deleteTripButton.addActionListener(e -> confirmDeleteTrip());
        openTripButton.addActionListener(e -> openSelectedTrip());
    }

    private void loadTripsFromBackend() {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL(API_BASE);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    JSONArray arr = new JSONArray(sb.toString());
                    trips.clear();
                    tripListModel.clear();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        Trip trip = new Trip();
                        trip.id = obj.getInt("id");
                        trip.name = obj.getString("name");
                        trip.destinationCity = obj.optString("destinationCity", "");
                        trip.startDate = obj.optString("startDate", "");
                        trip.endDate = obj.optString("endDate", "");
                        trip.totalBudget = obj.optDouble("totalBudget", 0.0);
                        trips.add(trip);
                        tripListModel.addElement(trip.toString());
                    }
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to load trips from backend.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error loading trips: " + ex.getMessage());
            }
        });
    }

    private void showAddTripDialog() {
        JTextField nameField = new JTextField();
        JTextField cityField = new JTextField();
        JTextField startField = new JTextField();
        JTextField endField = new JTextField();
        JTextField budgetField = new JTextField();
        JPanel panel = new JPanel(new GridLayout(0, 2));
        panel.add(new JLabel("Name:")); panel.add(nameField);
        panel.add(new JLabel("Destination City:")); panel.add(cityField);
        panel.add(new JLabel("Start Date (yyyy-mm-dd):")); panel.add(startField);
        panel.add(new JLabel("End Date (yyyy-mm-dd):")); panel.add(endField);
        panel.add(new JLabel("Total Budget:")); panel.add(budgetField);
        int result = JOptionPane.showConfirmDialog(this, panel, "Add Trip", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            addTripToBackend(nameField.getText(), cityField.getText(), startField.getText(), endField.getText(), budgetField.getText());
        }
    }

    private void addTripToBackend(String name, String city, String start, String end, String budget) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL(API_BASE);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                JSONObject obj = new JSONObject();
                obj.put("name", name);
                obj.put("destinationCity", city);
                obj.put("startDate", start);
                obj.put("endDate", end);
                obj.put("totalBudget", Double.parseDouble(budget));
                OutputStream os = conn.getOutputStream();
                os.write(obj.toString().getBytes());
                os.flush();
                os.close();
                if (conn.getResponseCode() == 200 || conn.getResponseCode() == 201) {
                    loadTripsFromBackend();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to add trip.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error adding trip: " + ex.getMessage());
            }
        });
    }

    private void confirmDeleteTrip() {
        int idx = tripList.getSelectedIndex();
        if (idx >= 0) {
            int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this trip?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                Trip trip = trips.get(idx);
                deleteTripFromBackend(trip.id);
            }
        } else {
            JOptionPane.showMessageDialog(this, "Please select a trip to delete.");
        }
    }

    private void deleteTripFromBackend(int tripId) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL(API_BASE + "/" + tripId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("DELETE");
                if (conn.getResponseCode() == 200 || conn.getResponseCode() == 204) {
                    loadTripsFromBackend();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to delete trip.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error deleting trip: " + ex.getMessage());
            }
        });
    }

    private void openSelectedTrip() {
        int idx = tripList.getSelectedIndex();
        if (idx >= 0) {
            currentTrip = trips.get(idx);
            showTripDetailPanel(currentTrip);
        } else {
            JOptionPane.showMessageDialog(this, "Please select a trip to open.");
        }
    }

    private JTable budgetTable;
    private DefaultTableModel budgetTableModel;
    private JTable expenseTable;
    private DefaultTableModel expenseTableModel;
    private JButton addBudgetButton;
    private JButton addExpenseButton;
    private JTable hotelTable;
    private DefaultTableModel hotelTableModel;
    private JTable attractionTable;
    private DefaultTableModel attractionTableModel;
    private JPanel imageGalleryPanel;
    private DefaultListModel<ImageIcon> imageListModel;
    private JList<ImageIcon> imageList;
    private JButton uploadImageButton;
    private List<String> budgetCategoryNames = new ArrayList<>();
    private JLabel budgetSummaryLabel;
    private JPanel budgetBarGraphPanel;
    private JPanel imageGridPanel; // Make imageGridPanel an instance variable
    private List<Long> budgetCategoryIds = new ArrayList<>(); // Store category IDs for each row
    private List<Long> expenseIds = new ArrayList<>(); // Store expense IDs for each row

    private void showTripDetailPanel(Trip trip) {
        try {
            System.out.println("showTripDetailPanel called for tripId: " + trip.id);
            if (tripDetailPanel != null) mainPanel.remove(tripDetailPanel);
            tripDetailPanel = new JPanel(new BorderLayout());
            tripDetailPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

            JTabbedPane tabbedPane = new JTabbedPane();

            // Description Tab
            JPanel infoPanel = new JPanel();
            infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
            infoPanel.setBackground(new Color(245, 250, 255));
            infoPanel.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

            JPanel cardPanel = new JPanel(new GridBagLayout());
            cardPanel.setBackground(new Color(255, 255, 255));
            cardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(180, 200, 230), 2),
                BorderFactory.createEmptyBorder(24, 32, 24, 32)));
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(10, 10, 10, 10);
            gbc.anchor = GridBagConstraints.WEST;
            gbc.gridx = 0; gbc.gridy = 0;
            URL iconUrl = getClass().getResource("/icons/tartal.jpg");
            JLabel iconLabel;
            if (iconUrl != null) {
                iconLabel = new JLabel(new ImageIcon(iconUrl));
                iconLabel.setPreferredSize(new Dimension(64, 64));
            } else {
                iconLabel = new JLabel();
                iconLabel.setPreferredSize(new Dimension(64, 64));
            }
            cardPanel.add(iconLabel, gbc);
            gbc.gridx = 1;
            JLabel titleLabel = new JLabel(trip.name);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
            titleLabel.setForeground(new Color(0, 102, 204));
            cardPanel.add(titleLabel, gbc);
            gbc.gridx = 0; gbc.gridy = 1;
            cardPanel.add(new JLabel("Destination City:"), gbc);
            gbc.gridx = 1;
            JLabel cityLabel = new JLabel(trip.destinationCity);
            cityLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
            cardPanel.add(cityLabel, gbc);
            gbc.gridx = 0; gbc.gridy = 2;
            cardPanel.add(new JLabel("Start Date:"), gbc);
            gbc.gridx = 1;
            JLabel startLabel = new JLabel(trip.startDate);
            startLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
            cardPanel.add(startLabel, gbc);
            gbc.gridx = 0; gbc.gridy = 3;
            cardPanel.add(new JLabel("End Date:"), gbc);
            gbc.gridx = 1;
            JLabel endLabel = new JLabel(trip.endDate);
            endLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
            cardPanel.add(endLabel, gbc);
            gbc.gridx = 0; gbc.gridy = 4;
            cardPanel.add(new JLabel("Total Budget:"), gbc);
            gbc.gridx = 1;
            JLabel budgetLabel = new JLabel(String.valueOf(trip.totalBudget));
            budgetLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
            budgetLabel.setForeground(new Color(0, 153, 76));
            cardPanel.add(budgetLabel, gbc);
            infoPanel.add(cardPanel);
            infoPanel.add(Box.createVerticalStrut(24));
            JLabel descNote = new JLabel("Trip Overview");
            descNote.setFont(new Font("Segoe UI", Font.BOLD, 18));
            descNote.setForeground(new Color(0, 102, 204));
            descNote.setAlignmentX(Component.CENTER_ALIGNMENT);
            infoPanel.add(descNote);
            infoPanel.add(Box.createVerticalStrut(8));
            JLabel descText = new JLabel("Plan your trip, manage your budget, and explore hotels, attractions, and memories!");
            descText.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            descText.setAlignmentX(Component.CENTER_ALIGNMENT);
            infoPanel.add(descText);
            tabbedPane.addTab("Description", infoPanel);

            // Budget & Expenses Tab (merged)
            budgetSummaryLabel = new JLabel();
            budgetSummaryLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
            budgetSummaryLabel.setForeground(new Color(0, 102, 204));
            budgetBarGraphPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    drawBudgetBarGraph(g, trip.id);
                }
            };
            budgetBarGraphPanel.setPreferredSize(new Dimension(600, 250));
            budgetBarGraphPanel.setBackground(new Color(245, 250, 255));
            budgetBarGraphPanel.setBorder(BorderFactory.createLineBorder(new Color(180, 200, 230), 2));
            JPanel summaryPanel = new JPanel(new BorderLayout());
            summaryPanel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
            summaryPanel.add(budgetSummaryLabel, BorderLayout.NORTH);
            summaryPanel.add(budgetBarGraphPanel, BorderLayout.CENTER);

            budgetTableModel = new DefaultTableModel(new Object[]{"Category", "Allocated", "Spent"}, 0);
            budgetTable = new JTable(budgetTableModel);
            budgetTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            budgetTable.setRowHeight(28);
            budgetTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
            budgetTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                    Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                    double allocated = 0, spent = 0;
                    try {
                        allocated = Double.parseDouble(table.getValueAt(row, 1).toString());
                        spent = Double.parseDouble(table.getValueAt(row, 2).toString());
                    } catch (Exception e) {}
                    if (allocated > 0 && spent >= allocated) {
                        c.setBackground(new Color(255, 102, 102)); // Red for exceeded
                        c.setForeground(Color.WHITE);
                        c.setFont(c.getFont().deriveFont(Font.BOLD));
                    } else if (allocated > 0 && spent / allocated >= 0.8) {
                        c.setBackground(new Color(255, 204, 102)); // Orange for warning
                        c.setForeground(Color.BLACK);
                        c.setFont(c.getFont().deriveFont(Font.BOLD));
                    } else {
                        c.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
                        c.setForeground(Color.BLACK);
                        c.setFont(c.getFont().deriveFont(Font.PLAIN));
                    }
                    return c;
                }
            });
            JScrollPane budgetScroll = new JScrollPane(budgetTable);
            budgetScroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            addBudgetButton = new JButton("Add Budget Category");
            addBudgetButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            addBudgetButton.addActionListener(e -> showAddBudgetDialog(trip.id));
            JPanel budgetPanel = new JPanel(new BorderLayout());
            budgetPanel.setBorder(BorderFactory.createTitledBorder("Budget Categories"));
            JPanel budgetButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            budgetButtonPanel.add(addBudgetButton);
            // Add Edit/Delete buttons for Budget Categories
            JButton editBudgetButton = new JButton("Edit Budget Category");
            editBudgetButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            editBudgetButton.addActionListener(e -> editSelectedBudgetCategory(trip.id));
            JButton deleteBudgetButton = new JButton("Delete Budget Category");
            deleteBudgetButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            deleteBudgetButton.addActionListener(e -> deleteSelectedBudgetCategory(trip.id));
            budgetButtonPanel.add(editBudgetButton);
            budgetButtonPanel.add(deleteBudgetButton);
            budgetPanel.add(budgetButtonPanel, BorderLayout.NORTH);
            budgetPanel.add(budgetScroll, BorderLayout.CENTER);

            expenseTableModel = new DefaultTableModel(new Object[]{"Description", "Amount", "Date", "Category"}, 0);
            expenseTable = new JTable(expenseTableModel);
            expenseTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            expenseTable.setRowHeight(28);
            expenseTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
            JScrollPane expenseScroll = new JScrollPane(expenseTable);
            expenseScroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            addExpenseButton = new JButton("Add Expense");
            addExpenseButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            addExpenseButton.addActionListener(e -> showAddExpenseDialog(trip.id));
            JPanel expensePanel = new JPanel(new BorderLayout());
            expensePanel.setBorder(BorderFactory.createTitledBorder("Expenses"));
            JPanel expenseButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            expenseButtonPanel.add(addExpenseButton);
            // Add Edit/Delete buttons for Expenses
            JButton editExpenseButton = new JButton("Edit Expense");
            editExpenseButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            editExpenseButton.addActionListener(e -> editSelectedExpense(trip.id));
            JButton deleteExpenseButton = new JButton("Delete Expense");
            deleteExpenseButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            deleteExpenseButton.addActionListener(e -> deleteSelectedExpense(trip.id));
            expenseButtonPanel.add(editExpenseButton);
            expenseButtonPanel.add(deleteExpenseButton);
            expensePanel.add(expenseButtonPanel, BorderLayout.NORTH);
            expensePanel.add(expenseScroll, BorderLayout.CENTER);

            JPanel budgetExpensePanel = new JPanel();
            budgetExpensePanel.setLayout(new BoxLayout(budgetExpensePanel, BoxLayout.Y_AXIS));
            budgetExpensePanel.add(summaryPanel);
            JPanel tablesPanel = new JPanel(new GridLayout(1, 2, 12, 12));
            tablesPanel.add(budgetPanel);
            tablesPanel.add(expensePanel);
            budgetExpensePanel.add(tablesPanel);
            tabbedPane.addTab("Budget & Expenses", budgetExpensePanel);

            // Hotel Recommendations Tab
            hotelTableModel = new DefaultTableModel(new Object[]{"Name", "Rating", "Address", "Food Type", "Price/Night", "Amenities", "Booking"}, 0);
            hotelTable = new JTable(hotelTableModel);
            hotelTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            hotelTable.setRowHeight(28);
            hotelTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
            JScrollPane hotelScroll = new JScrollPane(hotelTable);
            hotelScroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            JPanel hotelPanel = new JPanel(new BorderLayout());
            hotelPanel.setBorder(BorderFactory.createTitledBorder("Hotels"));
            hotelPanel.add(hotelScroll, BorderLayout.CENTER);
            tabbedPane.addTab("Hotel Recommendations", hotelPanel);

            // Tourist Attractions Tab
            attractionTableModel = new DefaultTableModel(new Object[]{"Name", "Address", "Distance", "Rating", "Ticket", "Category", "Best Time", "Duration"}, 0);
            attractionTable = new JTable(attractionTableModel);
            attractionTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            attractionTable.setRowHeight(28);
            attractionTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));
            JScrollPane attractionScroll = new JScrollPane(attractionTable);
            attractionScroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            JPanel attractionPanel = new JPanel(new BorderLayout());
            attractionPanel.setBorder(BorderFactory.createTitledBorder("Attractions"));
            attractionPanel.add(attractionScroll, BorderLayout.CENTER);
            tabbedPane.addTab("Tourist Attractions", attractionPanel);

            // Images Tab (grid layout)
            imageGalleryPanel = new JPanel(new BorderLayout());
            imageGalleryPanel.setBorder(BorderFactory.createTitledBorder("Trip Images"));
            imageGridPanel = new JPanel(new GridLayout(0, 4, 10, 10)); // 4 columns, adjust as needed
            JScrollPane imageScroll = new JScrollPane(imageGridPanel);
            imageScroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            uploadImageButton = new JButton("Upload Image");
            uploadImageButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            uploadImageButton.addActionListener(e -> showImageUploadDialog(trip.id));
            imageGalleryPanel.add(imageScroll, BorderLayout.CENTER);
            imageGalleryPanel.add(uploadImageButton, BorderLayout.SOUTH);
            tabbedPane.addTab("Images", imageGalleryPanel);

            tripDetailPanel.add(tabbedPane, BorderLayout.CENTER);

            JButton backButton = new JButton("Back to Trip List");
            backButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
            backButton.addActionListener(e -> {
                mainPanel.remove(tripDetailPanel);
                mainPanel.add(tripListPanel, BorderLayout.CENTER);
                mainPanel.revalidate();
                mainPanel.repaint();
            });
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
            buttonPanel.add(backButton);
            tripDetailPanel.add(buttonPanel, BorderLayout.PAGE_END);

            mainPanel.remove(tripListPanel);
            mainPanel.add(tripDetailPanel, BorderLayout.CENTER);
            mainPanel.revalidate();
            mainPanel.repaint();

            loadBudgetCategories(trip.id);
            loadExpenses(trip.id);
            loadHotels(trip.destinationCity);
            loadAttractions(trip.destinationCity);
            System.out.println("Calling loadImages for tripId: " + trip.id);
            loadImages(trip.id);
        } catch (Exception e) {
            System.out.println("Exception in showTripDetailPanel: " + e.getMessage());
        }
    }

    private void loadBudgetCategories(int tripId) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL(API_BASE + "/" + tripId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    JSONObject tripObj = new JSONObject(sb.toString());
                    JSONArray arr = tripObj.optJSONArray("budgetCategories");
                    budgetTableModel.setRowCount(0);
                    budgetCategoryNames.clear();
                    budgetCategoryIds.clear(); // Clear previous IDs
                    double totalAllocated = 0, totalSpent = 0;
                    StringBuilder warnings = new StringBuilder();
                    boolean overLimit = false;
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject obj = arr.getJSONObject(i);
                            String catName = obj.getString("categoryName");
                            double allocated = obj.getDouble("allocatedAmount");
                            double spent = obj.getDouble("spentAmount");
                            long catId = obj.getLong("id");
                            budgetTableModel.addRow(new Object[]{catName, allocated, spent});
                            budgetCategoryNames.add(catName);
                            budgetCategoryIds.add(catId); // Store ID
                            totalAllocated += allocated;
                            totalSpent += spent;
                            if (allocated > 0 && spent / allocated > 0.8 && spent <= allocated) {
                                warnings.append("Warning: ").append(catName).append(" expenses are nearing the budget!\n");
                            }
                            if (spent > allocated) {
                                warnings.append("Error: ").append(catName).append(" expenses have exceeded the budget!\n");
                                overLimit = true;
                            }
                        }
                    }
                    double totalBudget = tripObj.getDouble("totalBudget");
                    double remainingBudget = totalBudget - totalAllocated;
                    budgetSummaryLabel.setText("Total: " + totalBudget + " | Allocated: " + totalAllocated + " | Spent: " + totalSpent + " | Remaining: " + remainingBudget);
                    budgetBarGraphPanel.repaint();
                    if (totalSpent > totalBudget) {
                        warnings.append("Error: Total expenses have exceeded the overall budget!\n");
                        overLimit = true;
                    }
                    if (warnings.length() > 0 && !overLimit) {
                        JOptionPane.showMessageDialog(this, warnings.toString(), "Budget Warning", JOptionPane.WARNING_MESSAGE);
                    }
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error loading budget categories: " + ex.getMessage());
            }
        });
    }

    private void loadExpenses(int tripId) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL(API_BASE + "/" + tripId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    JSONObject tripObj = new JSONObject(sb.toString());
                    JSONArray arr = tripObj.optJSONArray("expenses");
                    expenseTableModel.setRowCount(0);
                    expenseIds.clear(); // Clear previous IDs
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject obj = arr.getJSONObject(i);
                            expenseTableModel.addRow(new Object[]{
                                obj.getString("description"),
                                obj.getDouble("amount"),
                                obj.getString("date"),
                                obj.getString("category")
                            });
                            expenseIds.add(obj.getLong("id")); // Store ID
                        }
                    }
                    budgetBarGraphPanel.repaint(); // Dynamically update bar graph after expenses change
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error loading expenses: " + ex.getMessage());
            }
        });
    }

    private void showAddBudgetDialog(int tripId) {
        JTextField categoryField = new JTextField();
        JTextField allocatedField = new JTextField();
        JPanel panel = new JPanel(new GridLayout(0, 2));
        panel.add(new JLabel("Category Name:")); panel.add(categoryField);
        panel.add(new JLabel("Allocated Amount:")); panel.add(allocatedField);
        int result = JOptionPane.showConfirmDialog(this, panel, "Add Budget Category", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            addBudgetCategory(tripId, categoryField.getText(), allocatedField.getText());
        }
    }

    private void addBudgetCategory(int tripId, String category, String allocated) {
        SwingUtilities.invokeLater(() -> {
            try {
                double newAllocated = Double.parseDouble(allocated);
                double totalAllocated = newAllocated;
                for (int i = 0; i < budgetTableModel.getRowCount(); i++) {
                    totalAllocated += Double.parseDouble(budgetTableModel.getValueAt(i, 1).toString());
                }
                double totalBudget = 0;
                // Fetch totalBudget from currentTrip
                for (Trip t : trips) {
                    if (t.id == tripId) {
                        totalBudget = t.totalBudget;
                        break;
                    }
                }
                if (totalAllocated > totalBudget) {
                    JOptionPane.showMessageDialog(this, "Cannot allocate more than total budget!", "Budget Limit Exceeded", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                URL url = new URL(API_BASE + "/" + tripId + "/budget-categories");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                JSONObject obj = new JSONObject();
                obj.put("categoryName", category);
                obj.put("allocatedAmount", newAllocated);
                OutputStream os = conn.getOutputStream();
                os.write(obj.toString().getBytes());
                os.flush();
                os.close();
                if (conn.getResponseCode() == 200 || conn.getResponseCode() == 201) {
                    loadBudgetCategories(tripId);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to add budget category.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error adding budget category: " + ex.getMessage());
            }
        });
    }

    private void showAddExpenseDialog(int tripId) {
        JTextField descField = new JTextField();
        JTextField amountField = new JTextField();
        JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        JComboBox<String> categoryCombo = new JComboBox<>(budgetCategoryNames.toArray(new String[0]));
        JPanel panel = new JPanel(new GridLayout(0, 2));
        panel.add(new JLabel("Description:")); panel.add(descField);
        panel.add(new JLabel("Amount:")); panel.add(amountField);
        panel.add(new JLabel("Date:")); panel.add(dateSpinner);
        panel.add(new JLabel("Category:")); panel.add(categoryCombo);
        int result = JOptionPane.showConfirmDialog(this, panel, "Add Expense", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            String dateStr = new java.text.SimpleDateFormat("yyyy-MM-dd").format((Date)dateSpinner.getValue());
            addExpense(tripId, descField.getText(), amountField.getText(), dateStr, (String)categoryCombo.getSelectedItem());
        }
    }

    private void addExpense(int tripId, String desc, String amount, String date, String category) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL(API_BASE + "/" + tripId + "/expenses");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                JSONObject obj = new JSONObject();
                obj.put("description", desc);
                obj.put("amount", Double.parseDouble(amount));
                obj.put("date", date);
                obj.put("category", category);
                OutputStream os = conn.getOutputStream();
                os.write(obj.toString().getBytes());
                os.flush();
                os.close();
                if (conn.getResponseCode() == 200 || conn.getResponseCode() == 201) {
                    loadExpenses(tripId);
                    loadBudgetCategories(tripId);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to add expense.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error adding expense: " + ex.getMessage());
            }
        });
    }

    private void loadHotels(String city) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL("http://localhost:8080/api/hotels/city/" + city);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    String response = sb.toString();
                    if (response.trim().startsWith("[")) {
                        JSONArray arr = new JSONArray(response);
                        hotelTableModel.setRowCount(0);
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject obj = arr.getJSONObject(i);
                            hotelTableModel.addRow(new Object[]{
                                obj.getString("name"),
                                obj.getDouble("rating"),
                                obj.getString("address"),
                                obj.getString("foodType"),
                                obj.getDouble("pricePerNight"),
                                obj.optString("amenities", ""),
                                obj.optString("bookingLink", "")
                            });
                        }
                    } else {
                        hotelTableModel.setRowCount(0);
                    }
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error loading hotels: " + ex.getMessage());
            }
        });
    }

    private void loadAttractions(String city) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL("http://localhost:8080/api/attractions/city/" + city);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    String response = sb.toString();
                    if (response.trim().startsWith("[")) {
                        JSONArray arr = new JSONArray(response);
                        attractionTableModel.setRowCount(0);
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject obj = arr.getJSONObject(i);
                            attractionTableModel.addRow(new Object[]{
                                obj.getString("name"),
                                obj.getString("address"),
                                obj.optString("distanceFromCenter", ""),
                                obj.getDouble("rating"),
                                obj.getDouble("ticketPrice"),
                                obj.optString("category", ""),
                                obj.optString("bestTimeToVisit", ""),
                                obj.optString("visitDuration", "")
                            });
                        }
                    } else {
                        attractionTableModel.setRowCount(0);
                    }
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error loading attractions: " + ex.getMessage());
            }
        });
    }

    private void loadImages(int tripId) {
        SwingUtilities.invokeLater(() -> {
            try {
                System.out.println("loadImages called for tripId: " + tripId); // Confirm method call
                URL url = new URL(API_BASE + "/" + tripId + "/images");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    JSONArray arr = new JSONArray(sb.toString());
                    System.out.println("Images array length: " + arr.length()); // Print array length
                    imageGridPanel.removeAll();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        String fileName = obj.getString("fileName");
                        String encodedFileName = URLEncoder.encode(fileName, "UTF-8");
                        String imageUrl = "http://localhost:8080/api/trips/" + tripId + "/images/" + encodedFileName;
                        System.out.println("Trying to load image: " + imageUrl); // Debug log
                        ImageIcon icon = null;
                        try {
                            java.awt.Image img = new ImageIcon(new URL(imageUrl)).getImage();
                            if (img != null && img.getWidth(null) > 0) {
                                icon = new ImageIcon(img.getScaledInstance(120, 120, Image.SCALE_SMOOTH));
                            } else {
                                throw new Exception("Image not loaded: " + imageUrl);
                            }
                        } catch (Exception e) {
                            System.out.println("Error loading image: " + imageUrl + " - " + e.getMessage());
                            icon = new ImageIcon(new BufferedImage(120, 120, BufferedImage.TYPE_INT_RGB));
                            Graphics g = icon.getImage().getGraphics();
                            g.setColor(Color.LIGHT_GRAY);
                            g.fillRect(0, 0, 120, 120);
                            g.setColor(Color.RED);
                            g.drawString("Image not found", 10, 60);
                            g.dispose();
                        }
                        JLabel imgLabel = new JLabel();
                        imgLabel.setIcon(icon);
                        imgLabel.setHorizontalAlignment(JLabel.CENTER);
                        imgLabel.setVerticalAlignment(JLabel.CENTER);
                        imgLabel.setBorder(BorderFactory.createLineBorder(new Color(180, 200, 230), 2));
                        // Add click listener to open image in dialog
                        String description = obj.optString("description", "");
                        String uploadDate = obj.optString("uploadDate", "");
                        imgLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        imgLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                            public void mouseClicked(java.awt.event.MouseEvent evt) {
                                JDialog dialog = new JDialog((JFrame)SwingUtilities.getWindowAncestor(imgLabel), "Image Viewer", true);
                                dialog.setLayout(new BorderLayout());
                                try {
                                    java.awt.Image fullImg = new ImageIcon(new URL(imageUrl)).getImage();
                                    ImageIcon fullIcon = new ImageIcon(fullImg.getScaledInstance(500, 500, Image.SCALE_SMOOTH));
                                    JLabel fullImgLabel = new JLabel(fullIcon);
                                    fullImgLabel.setHorizontalAlignment(JLabel.CENTER);
                                    fullImgLabel.setVerticalAlignment(JLabel.CENTER);
                                    dialog.add(fullImgLabel, BorderLayout.CENTER);
                                } catch (Exception e) {
                                    JLabel errorLabel = new JLabel("Image not found");
                                    errorLabel.setHorizontalAlignment(JLabel.CENTER);
                                    dialog.add(errorLabel, BorderLayout.CENTER);
                                }
                                JPanel infoPanel = new JPanel();
                                infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
                                infoPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
                                JLabel descLabel = new JLabel("Description: " + description);
                                descLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
                                JLabel dateLabel = new JLabel("Uploaded: " + uploadDate);
                                dateLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                                infoPanel.add(descLabel);
                                infoPanel.add(Box.createVerticalStrut(8));
                                infoPanel.add(dateLabel);
                                dialog.add(infoPanel, BorderLayout.SOUTH);
                                dialog.setSize(550, 600);
                                dialog.setLocationRelativeTo(imgLabel);
                                dialog.setVisible(true);
                            }
                        });
                        imageGridPanel.add(imgLabel);
                    }
                    imageGridPanel.revalidate();
                    imageGridPanel.repaint();
                }
                conn.disconnect();
            } catch (Exception ex) {
                System.out.println("Exception in loadImages: " + ex.getMessage());
                JOptionPane.showMessageDialog(this, "Error loading images: " + ex.getMessage());
            }
        });
    }

    private void showImageUploadDialog(int tripId) {
        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            String description = JOptionPane.showInputDialog(this, "Enter image description:");
            uploadImage(tripId, fileChooser.getSelectedFile(), description);
        }
    }

    private void uploadImage(int tripId, java.io.File file, String description) {
        SwingUtilities.invokeLater(() -> {
            try {
                String boundary = Long.toHexString(System.currentTimeMillis());
                URL url = new URL(API_BASE + "/" + tripId + "/images/upload");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setDoOutput(true);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                java.io.OutputStream output = conn.getOutputStream();
                java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.OutputStreamWriter(output, "UTF-8"), true);
                // Send file
                writer.append("--" + boundary).append("\r\n");
                writer.append("Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"").append("\r\n");
                writer.append("Content-Type: " + java.nio.file.Files.probeContentType(file.toPath())).append("\r\n");
                writer.append("\r\n").flush();
                java.nio.file.Files.copy(file.toPath(), output);
                output.flush();
                writer.append("\r\n").flush();
                // Send description
                writer.append("--" + boundary).append("\r\n");
                writer.append("Content-Disposition: form-data; name=\"description\"").append("\r\n");
                writer.append("\r\n").append(description).append("\r\n").flush();
                // End
                writer.append("--" + boundary + "--").append("\r\n").flush();
                writer.close();
                output.close();
                if (conn.getResponseCode() == 200 || conn.getResponseCode() == 201) {
                    loadImages(tripId);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to upload image.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error uploading image: " + ex.getMessage());
            }
        });
    }

    private void drawBudgetBarGraph(Graphics g, int tripId) {
        try {
            URL url = new URL(API_BASE + "/" + tripId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            if (conn.getResponseCode() == 200) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                JSONObject tripObj = new JSONObject(sb.toString());
                JSONArray arr = tripObj.optJSONArray("budgetCategories");
                double totalBudget = tripObj.getDouble("totalBudget");
                int barX = 40, barY = 40, barHeight = 40, barWidth = 600;
                // Draw total budget bar background
                g.setColor(new Color(220, 220, 220));
                g.fillRect(barX, barY, barWidth, barHeight);
                g.setColor(Color.BLACK);
                g.drawRect(barX, barY, barWidth, barHeight);
                // Draw category segments
                int currentX = barX;
                Color[] palette = {new Color(102,178,255), new Color(255,204,102), new Color(153,255,153), new Color(255,153,153), new Color(204,153,255), new Color(255,255,153)};
                int colorIdx = 0;
                if (arr != null && arr.length() > 0) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        double allocated = obj.getDouble("allocatedAmount");
                        double spent = obj.getDouble("spentAmount");
                        String cat = obj.getString("categoryName");
                        int segWidth = (int)(barWidth * (allocated / totalBudget));
                        Color catColor = palette[colorIdx % palette.length];
                        g.setColor(catColor);
                        g.fillRect(currentX, barY, segWidth, barHeight);
                        // Draw spent overlay
                        int spentWidth = (int)(segWidth * (spent / allocated));
                        g.setColor(catColor.darker());
                        g.fillRect(currentX, barY, spentWidth, barHeight);
                        // Draw category label
                        g.setColor(Color.BLACK);
                        g.drawRect(currentX, barY, segWidth, barHeight);
                        g.drawString(cat, currentX + 4, barY + barHeight/2 + 5);
                        currentX += segWidth;
                        colorIdx++;
                    }
                }
                // Draw legend
                int legendY = barY + barHeight + 20;
                colorIdx = 0;
                if (arr != null && arr.length() > 0) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        String cat = obj.getString("categoryName");
                        Color catColor = palette[colorIdx % palette.length];
                        g.setColor(catColor);
                        g.fillRect(barX + colorIdx*120, legendY, 20, 20);
                        g.setColor(catColor.darker());
                        g.fillRect(barX + colorIdx*120, legendY+10, 20, 10);
                        g.setColor(Color.BLACK);
                        g.drawRect(barX + colorIdx*120, legendY, 20, 20);
                        g.drawString(cat, barX + colorIdx*120 + 25, legendY + 15);
                        colorIdx++;
                    }
                }
                // Draw total budget label
                g.setColor(Color.BLACK);
                g.drawString("Total Budget: " + totalBudget, barX, barY - 10);
            }
            conn.disconnect();
        } catch (Exception ex) {
            g.setColor(Color.RED);
            g.drawString("Error loading bar graph", 10, 20);
        }
    }

    // Implement edit/delete logic for budget categories
    private void editSelectedBudgetCategory(int tripId) {
        int row = budgetTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a budget category to edit.");
            return;
        }
        String category = budgetTable.getValueAt(row, 0).toString();
        double allocated = Double.parseDouble(budgetTable.getValueAt(row, 1).toString());
        long categoryId = budgetCategoryIds.get(row); // Use ID
        JTextField categoryField = new JTextField(category);
        JTextField allocatedField = new JTextField(String.valueOf(allocated));
        JPanel panel = new JPanel(new GridLayout(0, 2));
        panel.add(new JLabel("Category Name:")); panel.add(categoryField);
        panel.add(new JLabel("Allocated Amount:")); panel.add(allocatedField);
        int result = JOptionPane.showConfirmDialog(this, panel, "Edit Budget Category", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            updateBudgetCategory(tripId, categoryId, categoryField.getText(), allocatedField.getText());
        }
    }
    private void updateBudgetCategory(int tripId, long categoryId, String newCategory, String allocated) {
        SwingUtilities.invokeLater(() -> {
            try {
                double updatedAllocated = Double.parseDouble(allocated);
                double totalAllocated = 0;
                for (int i = 0; i < budgetTableModel.getRowCount(); i++) {
                    if (budgetCategoryIds.get(i) == categoryId) {
                        totalAllocated += updatedAllocated;
                    } else {
                        totalAllocated += Double.parseDouble(budgetTableModel.getValueAt(i, 1).toString());
                    }
                }
                double totalBudget = 0;
                for (Trip t : trips) {
                    if (t.id == tripId) {
                        totalBudget = t.totalBudget;
                        break;
                    }
                }
                if (totalAllocated > totalBudget) {
                    JOptionPane.showMessageDialog(this, "Cannot allocate more than total budget!", "Budget Limit Exceeded", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                // Fetch spentAmount from the table model for the selected row
                int row = -1;
                for (int i = 0; i < budgetCategoryIds.size(); i++) {
                    if (budgetCategoryIds.get(i) == categoryId) {
                        row = i;
                        break;
                    }
                }
                double spentAmount = 0;
                if (row >= 0) {
                    spentAmount = Double.parseDouble(budgetTableModel.getValueAt(row, 2).toString());
                }
                URL url = new URL(API_BASE + "/" + tripId + "/budget-categories/" + categoryId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("PUT");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                JSONObject obj = new JSONObject();
                obj.put("categoryName", newCategory);
                obj.put("allocatedAmount", updatedAllocated);
                obj.put("spentAmount", spentAmount); // Include spentAmount if backend expects it
                OutputStream os = conn.getOutputStream();
                os.write(obj.toString().getBytes());
                os.flush();
                os.close();
                if (conn.getResponseCode() == 200 || conn.getResponseCode() == 204) {
                    loadBudgetCategories(tripId);
                    loadExpenses(tripId);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to update budget category.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error updating budget category: " + ex.getMessage());
            }
        });
    }
    private void deleteSelectedBudgetCategory(int tripId) {
        int row = budgetTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a budget category to delete.");
            return;
        }
        long categoryId = budgetCategoryIds.get(row); // Use ID
        String category = budgetTable.getValueAt(row, 0).toString();
        int confirm = JOptionPane.showConfirmDialog(this, "Delete budget category '" + category + "'?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            SwingUtilities.invokeLater(() -> {
                try {
                    URL url = new URL(API_BASE + "/" + tripId + "/budget-categories/" + categoryId);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("DELETE");
                    if (conn.getResponseCode() == 200 || conn.getResponseCode() == 204) {
                        loadBudgetCategories(tripId);
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to delete budget category.");
                    }
                    conn.disconnect();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error deleting budget category: " + ex.getMessage());
                }
            });
        }
    }

    // Implement edit/delete logic for expenses
    private void editSelectedExpense(int tripId) {
        int row = expenseTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an expense to edit.");
            return;
        }
        String desc = expenseTable.getValueAt(row, 0).toString();
        double amount = Double.parseDouble(expenseTable.getValueAt(row, 1).toString());
        String date = expenseTable.getValueAt(row, 2).toString();
        String category = expenseTable.getValueAt(row, 3).toString();
        long expenseId = expenseIds.get(row); // Use ID
        JTextField descField = new JTextField(desc);
        JTextField amountField = new JTextField(String.valueOf(amount));
        JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        try {
            ((SpinnerDateModel)dateSpinner.getModel()).setValue(new java.text.SimpleDateFormat("yyyy-MM-dd").parse(date));
        } catch (Exception e) {}
        JComboBox<String> categoryCombo = new JComboBox<>(budgetCategoryNames.toArray(new String[0]));
        categoryCombo.setSelectedItem(category);
        JPanel panel = new JPanel(new GridLayout(0, 2));
        panel.add(new JLabel("Description:")); panel.add(descField);
        panel.add(new JLabel("Amount:")); panel.add(amountField);
        panel.add(new JLabel("Date:")); panel.add(dateSpinner);
        panel.add(new JLabel("Category:")); panel.add(categoryCombo);
        int result = JOptionPane.showConfirmDialog(this, panel, "Edit Expense", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            String newDate = new java.text.SimpleDateFormat("yyyy-MM-dd").format((Date)dateSpinner.getValue());
            updateExpense(tripId, expenseId, descField.getText(), amountField.getText(), newDate, (String)categoryCombo.getSelectedItem());
        }
    }
    private void updateExpense(int tripId, long expenseId, String newDesc, String newAmount, String newDate, String newCategory) {
        SwingUtilities.invokeLater(() -> {
            try {
                URL url = new URL(API_BASE + "/" + tripId + "/expenses/" + expenseId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("PUT");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                JSONObject obj = new JSONObject();
                obj.put("description", newDesc);
                obj.put("amount", Double.parseDouble(newAmount));
                obj.put("date", newDate);
                obj.put("category", newCategory);
                OutputStream os = conn.getOutputStream();
                os.write(obj.toString().getBytes());
                os.flush();
                os.close();
                if (conn.getResponseCode() == 200 || conn.getResponseCode() == 204) {
                    loadExpenses(tripId);
                    loadBudgetCategories(tripId);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to update expense.");
                }
                conn.disconnect();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error updating expense: " + ex.getMessage());
            }
        });
    }
    private void deleteSelectedExpense(int tripId) {
        int row = expenseTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an expense to delete.");
            return;
        }
        long expenseId = expenseIds.get(row); // Use ID
        String desc = expenseTable.getValueAt(row, 0).toString();
        int confirm = JOptionPane.showConfirmDialog(this, "Delete expense '" + desc + "'?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            SwingUtilities.invokeLater(() -> {
                try {
                    URL url = new URL(API_BASE + "/" + tripId + "/expenses/" + expenseId);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("DELETE");
                    if (conn.getResponseCode() == 200 || conn.getResponseCode() == 204) {
                        loadExpenses(tripId);
                        loadBudgetCategories(tripId);
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to delete expense.");
                    }
                    conn.disconnect();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Error deleting expense: " + ex.getMessage());
                }
            });
        }
    }

    private ImageIcon loadIcon(String name, int size) {
        try {
            URL url = getClass().getResource("/icons/" + name);
            if (url != null) {
                Image img = new ImageIcon(url).getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
                return new ImageIcon(img);
            }
        } catch (Exception e) {}
        // fallback: blank icon
        BufferedImage blank = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = blank.createGraphics();
        g2.setColor(new Color(220,220,220));
        g2.fillRect(0,0,size,size);
        g2.dispose();
        return new ImageIcon(blank);
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TripManagerSwingApp app = new TripManagerSwingApp();
            app.setVisible(true);
        });
    }
}
