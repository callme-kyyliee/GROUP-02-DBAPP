package ph.cloudkitchen.customer;

import ph.cloudkitchen.customer.dao.CustomerDAO;
import ph.cloudkitchen.customer.dao.Customer;
import ph.cloudkitchen.customer.dao.OrderDAO;

import java.sql.Timestamp;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CustomerDashboard extends JFrame {

    private String email;

    public CustomerDashboard(String email) {
        this.email = email;
        setTitle("Customer Dashboard - " + email);
        setSize(650, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        add(mainPanel);

        JLabel lblWelcome = new JLabel("Welcome, " + email + "!");
        lblWelcome.setFont(new Font("Arial", Font.BOLD, 18));
        lblWelcome.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainPanel.add(lblWelcome, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel();
        btnPanel.setLayout(new BoxLayout(btnPanel, BoxLayout.Y_AXIS));
        btnPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainPanel.add(btnPanel, BorderLayout.CENTER);

        JButton btnViewProfile = new JButton("View Profile");
        JButton btnOrderFood = new JButton("Order Food");
        JButton btnLogout = new JButton("Log Out");

        Dimension btnSize = new Dimension(220, 35);
        JButton[] buttons = {btnViewProfile, btnOrderFood, btnLogout};

        for (JButton btn : buttons) {
            btn.setMaximumSize(btnSize);
            btn.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnPanel.add(btn);
            btnPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        btnViewProfile.addActionListener(e -> openProfilePage());
        btnOrderFood.addActionListener(e -> openOrderFrame());
        btnLogout.addActionListener(e -> logout());
    }

    private Customer getCustomerOrShowError() {
        Customer customer = CustomerDAO.getCustomerByEmail(email);
        if (customer == null) {
            JOptionPane.showMessageDialog(this, "Customer not found!");
        }
        return customer;
    }

    private void openProfilePage() {
        Customer customer = getCustomerOrShowError();
        if (customer == null) return;

        JFrame profileFrame = new JFrame("Profile - " + email);
        profileFrame.setSize(500, 500);
        profileFrame.setLocationRelativeTo(this);
        profileFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        profileFrame.add(mainPanel);

        JLabel lblName = new JLabel("Name: " + customer.getFullName());
        JLabel lblEmail = new JLabel("Email: " + customer.getEmail());
        JLabel lblContact = new JLabel("Contact: " + customer.getContactNumber());
        JLabel lblStatus = new JLabel("Status: " + customer.getStatus());
        JLabel lblPoints = new JLabel("Loyalty Points: " + customer.getLoyaltyPoints());
        JLabel lblTier = new JLabel("Loyalty Tier: " + customer.getLoyaltyTier());

        mainPanel.add(lblName);
        mainPanel.add(lblEmail);
        mainPanel.add(lblContact);
        mainPanel.add(lblStatus);
        mainPanel.add(lblPoints);
        mainPanel.add(lblTier);

        mainPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        JPanel btnPanel = new JPanel();
        btnPanel.setLayout(new BoxLayout(btnPanel, BoxLayout.Y_AXIS));
        mainPanel.add(btnPanel);

        JButton btnViewOrders = new JButton("View Order History");
        JButton btnSubmitFeedback = new JButton("Submit Feedback");
        JButton btnViewFeedback = new JButton("View Feedback History");
        JButton btnDeactivate = new JButton("Deactivate Profile");
        JButton btnDelete = new JButton("Delete Profile");

        Dimension btnSize = new Dimension(200, 35);
        JButton[] buttons = {btnViewOrders, btnSubmitFeedback, btnViewFeedback, btnDeactivate, btnDelete};

        for (JButton btn : buttons) {
            btn.setMaximumSize(btnSize);
            btn.setAlignmentX(Component.CENTER_ALIGNMENT);
            btnPanel.add(btn);
            btnPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        btnViewOrders.addActionListener(e -> viewOrderHistory(lblPoints, lblTier));
        btnSubmitFeedback.addActionListener(e -> openFeedbackDialog());
        btnViewFeedback.addActionListener(e -> viewFeedbackHistory());
        btnDeactivate.addActionListener(e -> deactivateProfile());
        btnDelete.addActionListener(e -> deleteProfile());

        profileFrame.setVisible(true);
    }

    private void deactivateProfile() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to deactivate your profile?",
                "Confirm Deactivation",
                JOptionPane.YES_NO_OPTION);

        if (choice == JOptionPane.YES_OPTION) {
            boolean success = CustomerDAO.deactivateCustomer(email);
            if (success) {
                JOptionPane.showMessageDialog(this, "Your profile has been deactivated. Logging out...");
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to deactivate profile. Try again.");
            }
        }
    }

    private void deleteProfile() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to DELETE your profile? This action is irreversible!",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION);

        if (choice == JOptionPane.YES_OPTION) {
            boolean success = CustomerDAO.deleteCustomer(email);
            if (success) {
                JOptionPane.showMessageDialog(this, "Your profile has been permanently deleted. Goodbye!");
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to delete profile. Try again.");
            }
        }
    }

    private void openOrderFrame() {
        SwingUtilities.invokeLater(() -> {
            OrderFrame orderFrame = new OrderFrame(email) {
                @Override
                public void dispose() {
                    super.dispose();
                    refreshLoyaltyInfo();
                }
            };
            orderFrame.setVisible(true);
        });
    }

    private void refreshLoyaltyInfo() {
        Customer customer = CustomerDAO.getCustomerByEmail(email);
        if (customer == null) return;
        System.out.println("Updated points: " + customer.getLoyaltyPoints());
    }

    // -------------------- ORDER HISTORY --------------------
    private void viewOrderHistory(JLabel lblPoints, JLabel lblTier) {
        JDialog dialog = new JDialog(this, "Order History", true);
        dialog.setSize(700, 400);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new BorderLayout());
        dialog.setContentPane(panel);

        String[] columns = {"Order ID", "Order Date", "Order Time", "Fulfilled Time", "Total Amount", "Status"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton btnCancelOrder = new JButton("Cancel Selected Pending Order");
        panel.add(btnCancelOrder, BorderLayout.SOUTH);

        Runnable loadOrders = () -> {
            model.setRowCount(0);
            List<OrderDAO.Order> orders = OrderDAO.getCustomerOrders(email);
            if (orders != null) {
                for (OrderDAO.Order o : orders) {
                    String orderDate = "";
                    String orderTime = "";
                    String fulfilledTime = "";

                    java.time.LocalDateTime orderDT = o.getOrderDateTime();
                    Timestamp fulfilledDT = o.getOrderCompletedTime();

                    if (orderDT != null) {
                        orderDate = orderDT.toLocalDate().toString();
                        orderTime = orderDT.toLocalTime().toString();
                    }
                    if (fulfilledDT != null) {
                        fulfilledTime = fulfilledDT.toString();
                    }

                    model.addRow(new Object[]{
                            o.getOrderId(),
                            orderDate,
                            orderTime,
                            fulfilledTime,
                            o.getTotalAmount(),
                            o.getStatus()
                    });
                }
            }

            Customer updated = CustomerDAO.getCustomerByEmail(email);
            if (lblPoints != null) lblPoints.setText("Loyalty Points: " + updated.getLoyaltyPoints());
            if (lblTier != null) lblTier.setText("Loyalty Tier: " + updated.getLoyaltyTier());
        };

        loadOrders.run();

        btnCancelOrder.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                JOptionPane.showMessageDialog(dialog, "Please select an order to cancel.");
                return;
            }

            int orderId = (int) table.getValueAt(selectedRow, 0);
            String status = (String) table.getValueAt(selectedRow, 5);

            if (!"pending".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(dialog, "Only pending orders can be cancelled.");
                return;
            }

            int confirm = JOptionPane.showConfirmDialog(dialog,
                    "Are you sure you want to cancel Order #" + orderId + "?",
                    "Confirm Cancel",
                    JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                boolean success = OrderDAO.cancelOrder(orderId);
                if (success) {
                    JOptionPane.showMessageDialog(dialog, "Order #" + orderId + " has been cancelled.");
                    loadOrders.run();
                } else {
                    JOptionPane.showMessageDialog(dialog, "Failed to cancel order. Try again.");
                }
            }
        });

        dialog.setVisible(true);
    }

    // -------------------- SUBMIT FEEDBACK --------------------
    private void openFeedbackDialog() {
        Customer customer = getCustomerOrShowError();
        if (customer == null) return;

        // Get only fulfilled orders WITHOUT feedback
        List<OrderDAO.Order> eligibleOrders = OrderDAO.getCustomerOrdersWithoutFeedback(customer.getCustomerId());
        if (eligibleOrders.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No fulfilled orders available for feedback.");
            return;
        }

        JDialog feedbackDialog = new JDialog(this, "Submit Feedback", true);
        feedbackDialog.setSize(400, 400);
        feedbackDialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        feedbackDialog.add(panel);

        panel.add(new JLabel("Select Order:"));
        JComboBox<OrderDAO.Order> cbOrders = new JComboBox<>();
        for (OrderDAO.Order o : eligibleOrders) cbOrders.addItem(o);

        // Show friendly label
        cbOrders.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                if (value instanceof OrderDAO.Order order) {
                    value = "Order #" + order.getOrderId() + " - " + order.getOrderDateTime().toLocalDate();
                }
                return super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            }
        });
        panel.add(cbOrders);

        panel.add(new JLabel("Rating (1-5):"));
        JSpinner spRating = new JSpinner(new SpinnerNumberModel(5, 1, 5, 1));
        panel.add(spRating);

        panel.add(new JLabel("Category:"));
        JComboBox<String> cbCategory = new JComboBox<>(new String[]{
                "pricing", "food taste", "packaging", "delivery duration", "customer support"
        });
        panel.add(cbCategory);

        panel.add(new JLabel("Comments:"));
        JTextArea taComments = new JTextArea(5, 20);
        panel.add(new JScrollPane(taComments));

        JButton btnSubmit = new JButton("Submit Feedback");
        panel.add(Box.createRigidArea(new Dimension(0, 10)));
        panel.add(btnSubmit);

        btnSubmit.addActionListener(e -> {
            OrderDAO.Order selectedOrder = (OrderDAO.Order) cbOrders.getSelectedItem();
            int rating = (int) spRating.getValue();
            String category = (String) cbCategory.getSelectedItem();
            String comments = taComments.getText().trim();

            boolean success = CustomerDAO.submitFeedback(customer.getCustomerId(), selectedOrder.getOrderId(),
                    rating, category, comments);

            if (success) {
                JOptionPane.showMessageDialog(feedbackDialog, "Feedback submitted successfully!");
                feedbackDialog.dispose();
            } else {
                JOptionPane.showMessageDialog(feedbackDialog, "Failed to submit feedback. Try again.");
            }
        });

        feedbackDialog.setVisible(true);
    }

    // -------------------- VIEW FEEDBACK HISTORY --------------------
    private void viewFeedbackHistory() {
        Customer customer = getCustomerOrShowError();
        if (customer == null) return;

        JDialog dialog = new JDialog(this, "Feedback History", true);
        dialog.setSize(600, 400);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new BorderLayout());
        dialog.setContentPane(panel);

        String[] columns = {"Feedback ID", "Order ID", "Rating", "Category", "Comments", "Date Submitted"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        List<ph.cloudkitchen.customer.dao.CustomerDAO.Feedback> feedbackList =
                CustomerDAO.getFeedbackByCustomer(customer.getCustomerId());

        if (feedbackList != null) {
            for (ph.cloudkitchen.customer.dao.CustomerDAO.Feedback f : feedbackList) {
                model.addRow(new Object[]{
                        f.getFeedbackId(),
                        f.getOrderId(),
                        f.getRating(),
                        f.getCategory(),
                        f.getComments(),
                        f.getDateSubmitted()
                });
            }
        }

        dialog.setVisible(true);
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to log out?",
                "Confirm Log Out",
                JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            dispose();
            SwingUtilities.invokeLater(() -> {
                LoginFrame login = new LoginFrame();
                login.setVisible(true);
            });
        }
    }
}
