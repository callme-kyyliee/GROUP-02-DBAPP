package ph.cloudkitchen.customer;

import ph.cloudkitchen.customer.dao.CustomerDAO;
import ph.cloudkitchen.customer.dao.Customer;
import ph.cloudkitchen.customer.dao.OrderDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Random;

public class OrderFrame extends JFrame {

    private String email;
    private JLabel lblPoints;
    private final DefaultTableModel cartModel = new DefaultTableModel(new Object[]{"Item", "Price", "Qty", "Subtotal"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };
    private final JTable cartTable = new JTable(cartModel);
    private JTextField txtPointsToUse;
    private JLabel lblTotal;
    private double cartTotal = 0;

    private final String[] menuItems = {"Pizza", "Spaghetti", "Ramen", "Rice Bowl", "Sushi"};
    private final double[] menuPrices = new double[5];

    public OrderFrame(String email) {
        this.email = email;
        setTitle("Order Food - " + email);
        setSize(800, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        Customer customer = CustomerDAO.getCustomerByEmail(email);
        if (customer == null) {
            JOptionPane.showMessageDialog(this, "Customer not found!");
            dispose();
            return;
        }

        // Random prices for menu items
        Random rand = new Random();
        for (int i = 0; i < menuPrices.length; i++) {
            menuPrices[i] = 50 + rand.nextInt(151); // ₱50 - ₱200
        }

        // ---------------- Left Panel: Menu ----------------
        JPanel menuPanel = new JPanel(new GridLayout(menuItems.length, 2, 5, 5));
        menuPanel.setBorder(BorderFactory.createTitledBorder("Menu"));
        for (int i = 0; i < menuItems.length; i++) {
            String item = menuItems[i];
            double price = menuPrices[i];
            JLabel lbl = new JLabel(item + " - ₱" + price);
            JButton btn = new JButton("Add");
            int index = i;
            btn.addActionListener(e -> addToCart(item, menuPrices[index]));
            menuPanel.add(lbl);
            menuPanel.add(btn);
        }
        add(menuPanel, BorderLayout.WEST);

        // ---------------- Center Panel: Cart ----------------
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBorder(BorderFactory.createTitledBorder("Cart"));
        cartTable.setFillsViewportHeight(true);
        centerPanel.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        // Cart total label
        lblTotal = new JLabel("Total: ₱0.0");
        lblTotal.setFont(new Font("Arial", Font.BOLD, 14));
        centerPanel.add(lblTotal, BorderLayout.NORTH);

        // Remove button below cart
        JButton btnRemove = new JButton("Remove Selected Item");
        btnRemove.addActionListener(e -> removeFromCart());
        JPanel removePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        removePanel.add(btnRemove);
        centerPanel.add(removePanel, BorderLayout.SOUTH);

        add(centerPanel, BorderLayout.CENTER);

        // ---------------- Bottom Panel: Points & Checkout ----------------
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        // Loyalty points display
        lblPoints = new JLabel("Loyalty Points: " + customer.getLoyaltyPoints());
        //lblPoints.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomPanel.add(lblPoints);
        bottomPanel.add(Box.createRigidArea(new Dimension(0, 5)));

        // Points input + checkout
        JPanel pointsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pointsPanel.add(new JLabel("Points to Use:"));
        txtPointsToUse = new JTextField(5);
        pointsPanel.add(txtPointsToUse);

        JButton btnCheckout = new JButton("Checkout");
        btnCheckout.addActionListener(e -> checkout(customer));
        pointsPanel.add(btnCheckout);

        bottomPanel.add(pointsPanel);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    // -------------------- ADD TO CART --------------------
    private void addToCart(String item, double price) {
        for (int i = 0; i < cartModel.getRowCount(); i++) {
            if (cartModel.getValueAt(i, 0).equals(item)) {
                int qty = (int) cartModel.getValueAt(i, 2) + 1;
                cartModel.setValueAt(qty, i, 2);
                cartModel.setValueAt(price * qty, i, 3);
                updateTotal();
                return;
            }
        }
        cartModel.addRow(new Object[]{item, price, 1, price});
        updateTotal();
    }

    // -------------------- REMOVE ITEM --------------------
    private void removeFromCart() {
        int selected = cartTable.getSelectedRow();
        if (selected != -1) {
            cartModel.removeRow(selected);
            updateTotal();
        } else {
            JOptionPane.showMessageDialog(this, "Select an item to remove.");
        }
    }

    // -------------------- UPDATE TOTAL --------------------
    private void updateTotal() {
        cartTotal = 0;
        for (int i = 0; i < cartModel.getRowCount(); i++) {
            cartTotal += (double) cartModel.getValueAt(i, 3);
        }
        lblTotal.setText("Total: ₱" + cartTotal);
    }

    // -------------------- CHECKOUT --------------------
    private void checkout(Customer customer) {
        int pointsToUse = 0;
        try {
            String pointsText = txtPointsToUse.getText().trim();
            if (!pointsText.isEmpty()) {
                pointsToUse = Integer.parseInt(pointsText);
                if (pointsToUse < 0)
                    throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid number of points to use.");
            return;
        }

        if (pointsToUse > customer.getLoyaltyPoints()) pointsToUse = customer.getLoyaltyPoints();
        if (pointsToUse > cartTotal) pointsToUse = (int) cartTotal;

        double finalTotal = cartTotal - pointsToUse;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Original Total: ₱" + cartTotal +
                        "\nPoints Used: " + pointsToUse +
                        "\nFinal Total: ₱" + finalTotal +
                        "\n\nConfirm Checkout?",
                "Confirm Checkout",
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            boolean success = OrderDAO.insertOrderWithPoints(customer.getCustomerId(), finalTotal, pointsToUse);
            if (success) {
                Customer updated = CustomerDAO.getCustomerByEmail(email);
                lblPoints.setText("Loyalty Points: " + updated.getLoyaltyPoints());
                JOptionPane.showMessageDialog(this, "Order placed successfully!\nRemaining Points: " + updated.getLoyaltyPoints());
                cartModel.setRowCount(0);
                cartTotal = 0;
                lblTotal.setText("Total: ₱0.0");
                txtPointsToUse.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Failed to place order.");
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new OrderFrame("test@example.com").setVisible(true));
    }
}
