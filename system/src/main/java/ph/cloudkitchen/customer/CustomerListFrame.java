package ph.cloudkitchen.customer;

import ph.cloudkitchen.customer.dao.CustomerDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.Vector;

public class CustomerListFrame extends JFrame {

    private final DefaultTableModel model;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;

    // Pagination
    private final int pageSize = 25;
    private int currentPage = 1;
    private int totalPages = 1;
    private List<CustomerDAO.CustomerRow> allRows;

    private final JLabel lblPageInfo = new JLabel("Page 1/1");
    private final JTextField txtSearch = new JTextField(20);

    public CustomerListFrame() {
        setTitle("All Customers");
        setSize(900, 520);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        // --- Top panel: search + refresh ---
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        top.add(new JLabel("Search:"));
        top.add(txtSearch);
        JButton btnGo = new JButton("Go");
        JButton btnClear = new JButton("Clear");
        JButton btnRefresh = new JButton("Refresh");
        top.add(btnGo);
        top.add(btnClear);
        top.add(btnRefresh);
        add(top, BorderLayout.NORTH);

        // --- Table ---
        model = new DefaultTableModel(
                new Object[]{"ID", "Name", "Email", "Contact", "Status", "Created At", "Updated At", "Actions"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 7; // only Actions editable
            }
        };
        table = new JTable(model);
        table.setRowHeight(34);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        table.getColumn("Actions").setCellRenderer(new ActionCellRenderer());
        table.getColumn("Actions").setCellEditor(new ActionCellEditor());

        add(new JScrollPane(table), BorderLayout.CENTER);

        // --- Bottom: pagination ---
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        JButton btnPrev = new JButton("Prev");
        JButton btnNext = new JButton("Next");
        bottom.add(btnPrev);
        bottom.add(lblPageInfo);
        bottom.add(btnNext);
        add(bottom, BorderLayout.SOUTH);

        // --- Listeners ---
        btnGo.addActionListener(e -> applySearchAndReset());
        btnClear.addActionListener(e -> { txtSearch.setText(""); applySearchAndReset(); });
        btnRefresh.addActionListener(e -> loadAllRows());
        btnPrev.addActionListener(e -> { if (currentPage > 1) { currentPage--; renderPage(); } });
        btnNext.addActionListener(e -> { if (currentPage < totalPages) { currentPage++; renderPage(); } });

        // Initial load
        loadAllRows();
    }

    private void applySearchAndReset() {
        String q = txtSearch.getText().trim();
        if (q.isEmpty()) {
            loadAllRows();
        } else {
            allRows = CustomerDAO.searchCustomers(q);
            currentPage = 1;
            computePages();
            renderPage();
        }
    }

    private void loadAllRows() {
        allRows = CustomerDAO.getAllCustomersDetailed();
        currentPage = 1;
        computePages();
        renderPage();
    }

    private void computePages() {
        int total = allRows == null ? 0 : allRows.size();
        totalPages = Math.max(1, (int) Math.ceil(total / (double) pageSize));
        if (currentPage > totalPages) currentPage = totalPages;
    }

    private void renderPage() {
        model.setRowCount(0);
        if (allRows == null || allRows.isEmpty()) {
            lblPageInfo.setText("No customers");
            return;
        }

        int start = (currentPage - 1) * pageSize;
        int end = Math.min(start + pageSize, allRows.size());
        for (int i = start; i < end; i++) {
            CustomerDAO.CustomerRow r = allRows.get(i);
            Vector<Object> row = new Vector<>();
            row.add(r.id);
            row.add(r.name);
            row.add(r.email);
            row.add(r.contact);
            row.add(r.status);
            row.add(r.createdAt == null ? "" : r.createdAt.toString());
            row.add(r.updatedAt == null ? "" : r.updatedAt.toString());
            JButton btnLoyalty = new JButton("View Loyalty");
            btnLoyalty.addActionListener(e -> showLoyaltyList(r.id)); // Open loyalty list for selected customer
            row.add(btnLoyalty);
            model.addRow(row);
        }
        lblPageInfo.setText("Page " + currentPage + " / " + totalPages);
    }

    private void showLoyaltyList(int customerId) {
        // Create a new dialog or frame to display loyalty information
        JDialog loyaltyDialog = new JDialog(this, "Customer Loyalty Program", true);
        loyaltyDialog.setSize(850, 450);
        loyaltyDialog.setLocationRelativeTo(this);
        
        // Create a table to display loyalty points
        DefaultTableModel loyaltyModel = new DefaultTableModel(
                new Object[]{"Loyalty ID", "Order ID", "Points Added", "Points Used", "Tier", "Status", "Date"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        JTable loyaltyTable = new JTable(loyaltyModel);
        loyaltyTable.setFillsViewportHeight(true);
        loyaltyDialog.add(new JScrollPane(loyaltyTable), BorderLayout.CENTER);

        // Fetch loyalty data for the customer
        List<CustomerDAO.Loyalty> loyaltyEntries = CustomerDAO.getLoyaltyEntriesForCustomer(customerId);
        
        // Add loyalty data to the table model
        for (CustomerDAO.Loyalty entry : loyaltyEntries) {
            loyaltyModel.addRow(new Object[]{
                    entry.getLoyaltyId(),
                    entry.getOrderId(),
                    entry.getPointsAdded(),
                    entry.getPointsUsed(),
                    entry.getLoyaltyTier(),
                    entry.getPointsStatus(),
                    entry.getLoyaltyDateTime()
            });
        }

        // Set dialog to be visible
        loyaltyDialog.setVisible(true);
    }


    // ---------------- Action Cell ----------------
    private class ActionCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        public ActionCellRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 6, 0));
            add(new JButton("Ban") {{ setEnabled(false); }}); // Placeholder for actions
            add(new JButton("Unban") {{ setEnabled(false); }});
            add(new JButton("Delete") {{ setEnabled(false); }});
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    private class ActionCellEditor extends AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        private final JButton btnBan = new JButton("Ban");
        private final JButton btnUnban = new JButton("Unban");
        private final JButton btnDelete = new JButton("Delete");
        private int editingRow = -1;

        ActionCellEditor() {
            panel.add(btnBan);
            panel.add(btnUnban);
            panel.add(btnDelete);

            btnBan.addActionListener(e -> doAction("ban"));
            btnUnban.addActionListener(e -> doAction("unban"));
            btnDelete.addActionListener(e -> doAction("delete"));
        }

        private void doAction(String action) {
            if (editingRow < 0) return;

            int customerId = (int) model.getValueAt(editingRow, 0);
            String email = (String) model.getValueAt(editingRow, 2);
            boolean ok = false;

            switch (action) {
                case "ban":
                    ok = CustomerDAO.updateCustomerStatusById(customerId, "banned");
                    if (ok) JOptionPane.showMessageDialog(CustomerListFrame.this, email + " banned.");
                    break;
                case "unban":
                    ok = CustomerDAO.updateCustomerStatusById(customerId, "active");
                    if (ok) JOptionPane.showMessageDialog(CustomerListFrame.this, email + " unbanned.");
                    break;
                case "delete":
                    int confirm = JOptionPane.showConfirmDialog(CustomerListFrame.this,
                            "Are you sure you want to DELETE " + email + " permanently?",
                            "Confirm Delete", JOptionPane.YES_NO_OPTION);
                    if (confirm != JOptionPane.YES_OPTION) { fireEditingStopped(); return; }
                    ok = CustomerDAO.updateCustomerStatusById(customerId, "deleted");
                    if (ok) JOptionPane.showMessageDialog(CustomerListFrame.this, email + " deleted.");
                    break;
            }

            if (ok) loadAllRows();
            else JOptionPane.showMessageDialog(CustomerListFrame.this, "Action failed for " + email);

            fireEditingStopped();
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int viewRow, int viewCol) {
            editingRow = table.convertRowIndexToModel(viewRow);
            return panel;
        }

        @Override
        public Object getCellEditorValue() { return null; }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CustomerListFrame().setVisible(true));
    }
}
