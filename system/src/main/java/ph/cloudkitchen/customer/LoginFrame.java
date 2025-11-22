package ph.cloudkitchen.customer;

import ph.cloudkitchen.customer.dao.CustomerDAO;

import javax.swing.*;
import java.awt.event.*;

public class LoginFrame extends JFrame {
    private JTextField txtEmail;
    private JButton btnLogin;
    private JButton btnCreate;

    public LoginFrame() {
        setTitle("Cloud Kitchen Login");
        setSize(350, 150);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(null);

        // ---------- Email label and field (hidden initially) ----------
        JLabel lblEmail = new JLabel("Email / Admin:");
        lblEmail.setBounds(20, 20, 120, 25);
        lblEmail.setVisible(false);
        add(lblEmail);

        txtEmail = new JTextField();
        txtEmail.setBounds(140, 20, 150, 25);
        txtEmail.setVisible(false);
        add(txtEmail);

        // ---------- Login button ----------
        btnLogin = new JButton("Login");
        btnLogin.setBounds(50, 60, 100, 25);
        add(btnLogin);

        // ---------- Create Account button ----------
        btnCreate = new JButton("Create Account");
        btnCreate.setBounds(180, 60, 150, 25);
        add(btnCreate);

        // ---------- Show email field when Login clicked ----------
        btnLogin.addActionListener(e -> {
            lblEmail.setVisible(true);
            txtEmail.setVisible(true);
            setSize(350, 200); // expand frame to fit text field

            // reposition buttons
            btnLogin.setText("Submit");
            btnLogin.setBounds(50, 100, 100, 25);
            btnCreate.setBounds(180, 100, 150, 25);

            // Remove old listener and add new for actual login
            for (ActionListener al : btnLogin.getActionListeners()) {
                btnLogin.removeActionListener(al);
            }

            btnLogin.addActionListener(ev -> handleLogin());
        });

        // ---------- Create Account button ----------
        btnCreate.addActionListener(e -> showCreateAccountDialog());
    }

    // ---------- Handle actual login ----------
    private void handleLogin() {
        String email = txtEmail.getText().trim();

        if (email.equalsIgnoreCase("admin")) {
            JOptionPane.showMessageDialog(this, "Admin login successful!");
            new AdminDashboard().setVisible(true);
            dispose();
            return;
        }

        String status = CustomerDAO.getCustomerStatus(email);

        if (status == null) {
            JOptionPane.showMessageDialog(this, "Invalid login or account deleted!");
        } else if ("banned".equals(status)) {
            JOptionPane.showMessageDialog(this, "Your account has been banned. Contact support.");
        } else if ("deactivated".equals(status)) {
            boolean reacted = CustomerDAO.reactivateCustomerIfDeactivated(email);
            if (reacted) {
                JOptionPane.showMessageDialog(this, "Account reactivated. Customer login successful!");
                new CustomerDashboard(email).setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to reactivate account. Contact support.");
            }
        } else if ("active".equals(status)) {
            JOptionPane.showMessageDialog(this, "Customer login successful!");
            new CustomerDashboard(email).setVisible(true);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Unhandled account status: " + status);
        }
    }

    // ---------- Create Account Dialog ----------
    private void showCreateAccountDialog() {
        JDialog createDialog = new JDialog(this, "Create Account", true);
        createDialog.setSize(420, 420);
        createDialog.setLayout(null);
        createDialog.setLocationRelativeTo(this);

        JLabel lblFirstName = new JLabel("First Name:");
        lblFirstName.setBounds(20, 20, 120, 25);
        createDialog.add(lblFirstName);
        JTextField txtFirstName = new JTextField();
        txtFirstName.setBounds(140, 20, 240, 25);
        createDialog.add(txtFirstName);

        JLabel lblLastName = new JLabel("Last Name:");
        lblLastName.setBounds(20, 60, 120, 25);
        createDialog.add(lblLastName);
        JTextField txtLastName = new JTextField();
        txtLastName.setBounds(140, 60, 240, 25);
        createDialog.add(txtLastName);

        JLabel lblEmail = new JLabel("Email:");
        lblEmail.setBounds(20, 100, 120, 25);
        createDialog.add(lblEmail);
        JTextField txtEmailCreate = new JTextField();
        txtEmailCreate.setBounds(140, 100, 240, 25);
        createDialog.add(txtEmailCreate);

        JLabel lblContact = new JLabel("Contact Number:");
        lblContact.setBounds(20, 140, 120, 25);
        createDialog.add(lblContact);
        JTextField txtContact = new JTextField();
        txtContact.setBounds(140, 140, 240, 25);
        createDialog.add(txtContact);

        // --- Address fields ---
        JLabel lblHouse = new JLabel("House / Street:");
        lblHouse.setBounds(20, 180, 120, 25);
        createDialog.add(lblHouse);
        JTextField txtHouse = new JTextField();
        txtHouse.setBounds(140, 180, 240, 25);
        createDialog.add(txtHouse);

        JLabel lblBarangay = new JLabel("Barangay:");
        lblBarangay.setBounds(20, 220, 120, 25);
        createDialog.add(lblBarangay);
        JTextField txtBarangay = new JTextField();
        txtBarangay.setBounds(140, 220, 240, 25);
        createDialog.add(txtBarangay);

        JLabel lblCity = new JLabel("City:");
        lblCity.setBounds(20, 260, 120, 25);
        createDialog.add(lblCity);
        JTextField txtCity = new JTextField();
        txtCity.setBounds(140, 260, 240, 25);
        createDialog.add(txtCity);

        JLabel lblProvince = new JLabel("Province:");
        lblProvince.setBounds(20, 300, 120, 25);
        createDialog.add(lblProvince);
        JTextField txtProvince = new JTextField();
        txtProvince.setBounds(140, 300, 240, 25);
        createDialog.add(txtProvince);

        JLabel lblZip = new JLabel("Zipcode:");
        lblZip.setBounds(20, 340, 120, 25);
        createDialog.add(lblZip);
        JTextField txtZip = new JTextField();
        txtZip.setBounds(140, 340, 240, 25);
        createDialog.add(txtZip);

        JButton btnSubmit = new JButton("Create Account");
        btnSubmit.setBounds(140, 370, 150, 30);
        createDialog.add(btnSubmit);

        btnSubmit.addActionListener(e -> {
            String firstName = txtFirstName.getText().trim();
            String lastName = txtLastName.getText().trim();
            String email = txtEmailCreate.getText().trim();
            String contactNumber = txtContact.getText().trim();
            String house = txtHouse.getText().trim();
            String barangay = txtBarangay.getText().trim();
            String city = txtCity.getText().trim();
            String province = txtProvince.getText().trim();
            String zipcode = txtZip.getText().trim();

            if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(createDialog, "Please fill all required fields!");
                return;
            }

            boolean success = CustomerDAO.createCustomer(firstName, lastName, email, contactNumber,
                    house, barangay, city, province, zipcode);

            if (success) {
                JOptionPane.showMessageDialog(createDialog, "Account created successfully! Please login.");
                createDialog.dispose();
            } else {
                JOptionPane.showMessageDialog(createDialog, "Failed to create account. Email may already exist.");
            }
        });

        createDialog.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
