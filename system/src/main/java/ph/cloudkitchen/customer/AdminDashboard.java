package ph.cloudkitchen.customer;

import ph.cloudkitchen.customer.dao.CustomerDAO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class AdminDashboard extends JFrame {

    private JButton btnViewAllCustomers;
    private JButton btnViewAllOrders;
    private JButton btnViewAllFeedback;  // Ensure this is declared correctly
    private JButton btnViewLoyalty;
    private JButton btnLogout;

    public AdminDashboard() {
        setTitle("Admin Dashboard");
        setSize(420, 350);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(null);

        // ---------- WELCOME PANEL ----------
        int totalCustomers = CustomerDAO.getTotalCustomers();

        JLabel welcomeLabel = new JLabel("Welcome, Admin!");
        welcomeLabel.setBounds(120, 10, 200, 25);

        JLabel totalCustomersLabel = new JLabel("Total Customers: " + totalCustomers);
        totalCustomersLabel.setBounds(120, 35, 200, 25);

        add(welcomeLabel);
        add(totalCustomersLabel);

        // ---------- BUTTONS ----------
        setupViewAllCustomersButton();
        setupViewAllOrdersButton();
        setupViewAllFeedbackButton();
        setupViewLoyaltyButton(); 
        setupLogoutButton();
    }

    // Setup button for viewing all customers
    private void setupViewAllCustomersButton() {
        btnViewAllCustomers = new JButton("View All Customers");
        btnViewAllCustomers.setBounds(110, 80, 200, 30);
        add(btnViewAllCustomers);

        btnViewAllCustomers.addActionListener(e -> {
            // Open the customer list frame
            CustomerListFrame listFrame = new CustomerListFrame();
            listFrame.setVisible(true);
        });
    }

    // Setup button for viewing all orders
    private void setupViewAllOrdersButton() {
        btnViewAllOrders = new JButton("View All Orders");
        btnViewAllOrders.setBounds(110, 120, 200, 30);
        add(btnViewAllOrders);

        btnViewAllOrders.addActionListener(e -> {
            // Open the order list frame
            OrderListFrame orderFrame = new OrderListFrame();
            orderFrame.setVisible(true);
        });
    }

    // Setup button for viewing all feedback
    private void setupViewAllFeedbackButton() {
        btnViewAllFeedback = new JButton("View All Feedback");
        btnViewAllFeedback.setBounds(110, 160, 200, 30);
        add(btnViewAllFeedback);

        btnViewAllFeedback.addActionListener(e -> {
            // Open the feedback list frame or dialog
            showAllFeedbackData();
        });
    }

    // Method to display all customer feedback in a dialog
    private void showAllFeedbackData() {
        // Create a new dialog to display all feedback data
        JDialog feedbackDialog = new JDialog(this, "All Customer Feedback", true);
        feedbackDialog.setSize(850, 450);
        feedbackDialog.setLocationRelativeTo(this);

        // Create a table model for feedback
        DefaultTableModel feedbackModel = new DefaultTableModel(
                new Object[]{"Feedback ID", "Customer ID", "Feedback", "Rating", "Date"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable feedbackTable = new JTable(feedbackModel);
        feedbackTable.setFillsViewportHeight(true);
        feedbackDialog.add(new JScrollPane(feedbackTable), BorderLayout.CENTER);

        // Fetch all feedback data
        List<CustomerDAO.Feedback> feedbackEntries = CustomerDAO.getAllFeedback(); // Get data for all feedback

        // Add the data to the table
        for (CustomerDAO.Feedback feedback : feedbackEntries) {
            feedbackModel.addRow(new Object[]{
                    feedback.getFeedbackId(),
                    feedback.getCustomerId(),
                    feedback.getComments(),  // Corrected from getFeedbackText() to getComments()
                    feedback.getRating(),
                    feedback.getDateSubmitted()  // Corrected from getCreatedAt() to getDateSubmitted()
            });
        }

        // Show the feedback dialog
        feedbackDialog.setVisible(true);
    }

    // Setup button for viewing the loyalty program (all customers' loyalty data)
    private void setupViewLoyaltyButton() {
        btnViewLoyalty = new JButton("View Loyalty Program");
        btnViewLoyalty.setBounds(110, 200, 200, 30); // Adjust bounds for better layout
        add(btnViewLoyalty);

        btnViewLoyalty.addActionListener(e -> {
            // Open a new dialog showing all customers' loyalty data
            showAllLoyaltyData();
        });
    }

    // Method to display all customers' loyalty data
    private void showAllLoyaltyData() {
        // Create a new dialog or frame to display all customers' loyalty information
        JDialog loyaltyDialog = new JDialog(this, "All Customers' Loyalty Program", true);
        loyaltyDialog.setSize(850, 450);
        loyaltyDialog.setLocationRelativeTo(this);

        // Create a table to display the loyalty data (all customers)
        DefaultTableModel loyaltyModel = new DefaultTableModel(
                new Object[]{"Loyalty ID", "Customer ID", "Customer Name", "Order ID", "Points Added", 
                            "Points Used", "Tier", "Status", "Date"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable loyaltyTable = new JTable(loyaltyModel);
        loyaltyTable.setFillsViewportHeight(true);
        loyaltyDialog.add(new JScrollPane(loyaltyTable), BorderLayout.CENTER);

        // Fetch all customers' loyalty data
        List<CustomerDAO.Loyalty> loyaltyEntries = CustomerDAO.getAllLoyaltyEntries(); // Get data for all customers

        // Add the data to the table
        for (CustomerDAO.Loyalty entry : loyaltyEntries) {
            loyaltyModel.addRow(new Object[]{
                    entry.getLoyaltyId(),
                    entry.getCustomerId(),
                    entry.getCustomerName(),
                    entry.getOrderId(),
                    entry.getPointsAdded(),
                    entry.getPointsUsed(),
                    entry.getLoyaltyTier(),
                    entry.getPointsStatus(),
                    entry.getLoyaltyDateTime()
            });
        }

        // Show the loyalty dialog
        loyaltyDialog.setVisible(true);
    }

    // Setup button for logging out
    private void setupLogoutButton() {
        btnLogout = new JButton("Log Out");
        btnLogout.setBounds(140, 240, 100, 25); // Adjusted position
        add(btnLogout);

        btnLogout.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to log out?",
                    "Confirm Log Out",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirm == JOptionPane.YES_OPTION) {
                dispose();
                SwingUtilities.invokeLater(() -> {
                    LoginFrame login = new LoginFrame();
                    login.setVisible(true);
                });
            }
        });
    }

    // Main method to launch the Admin Dashboard
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminDashboard().setVisible(true));
    }
}
