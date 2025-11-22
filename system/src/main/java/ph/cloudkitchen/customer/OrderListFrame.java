package ph.cloudkitchen.customer;

import ph.cloudkitchen.customer.dao.CustomerDAO;
import ph.cloudkitchen.customer.dao.OrderDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.Vector;

public class OrderListFrame extends JFrame {
    private final DefaultTableModel model;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;

    // Pagination
    private final int pageSize = 25;
    private int currentPage = 1;
    private int totalPages = 1;
    private List<OrderDAO.OrderRow> allRows;

    private final JLabel lblPageInfo = new JLabel("Page 1/1");
    private final JTextField txtSearch = new JTextField(20);

    public OrderListFrame() {
        setTitle("All Orders");
        setSize(1000, 550);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        // Top panel: search + refresh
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

        // Table model
        model = new DefaultTableModel(
                new Object[] { "Order ID", "Customer", "Order Date", "Order Time", "Fulfilled Time", "Total", "Status",
                        "Actions" },
                0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 7; // only Actions editable
            }
        };
        table = new JTable(model);
        table.setRowHeight(34);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        // Actions column setup
        table.getColumn("Actions").setCellRenderer(new ActionRenderer());
        table.getColumn("Actions").setCellEditor(new ActionEditor());

        JScrollPane scroll = new JScrollPane(table);
        add(scroll, BorderLayout.CENTER);

        // Bottom pagination
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        JButton btnPrev = new JButton("Prev");
        JButton btnNext = new JButton("Next");
        bottom.add(btnPrev);
        bottom.add(lblPageInfo);
        bottom.add(btnNext);
        add(bottom, BorderLayout.SOUTH);

        // Listeners
        btnGo.addActionListener(e -> applySearchAndReset());
        btnClear.addActionListener(e -> {
            txtSearch.setText("");
            applySearchAndReset();
        });
        btnRefresh.addActionListener(e -> loadAllRows());
        btnPrev.addActionListener(e -> {
            if (currentPage > 1) {
                currentPage--;
                renderPage();
            }
        });
        btnNext.addActionListener(e -> {
            if (currentPage < totalPages) {
                currentPage++;
                renderPage();
            }
        });

        // Initial load
        loadAllRows();
    }

    private void applySearchAndReset() {
        String q = txtSearch.getText().trim();
        if (q.isEmpty()) {
            loadAllRows();
        } else {
            allRows = OrderDAO.searchOrders(q);
            currentPage = 1;
            computePages();
            renderPage();
        }
    }

    private void loadAllRows() {
        allRows = OrderDAO.getAllOrderRows();
        currentPage = 1;
        computePages();
        renderPage();
    }

    private void computePages() {
        int total = allRows == null ? 0 : allRows.size();
        totalPages = Math.max(1, (int) Math.ceil(total / (double) pageSize));
        if (currentPage > totalPages)
            currentPage = totalPages;
    }

    private void renderPage() {
        model.setRowCount(0);
        if (allRows == null || allRows.isEmpty()) {
            lblPageInfo.setText("No orders");
            return;
        }

        int start = (currentPage - 1) * pageSize;
        int end = Math.min(start + pageSize, allRows.size());
        for (int i = start; i < end; i++) {
            OrderDAO.OrderRow r = allRows.get(i);
            Vector<Object> row = new Vector<>();
            row.add(r.orderId);
            row.add(CustomerDAO.getCustomerEmailById(r.customerId));

            // split order_date_time into date & time
            if (r.orderDateTime != null) {
                row.add(r.orderDateTime.toLocalDateTime().toLocalDate().toString());
                row.add(r.orderDateTime.toLocalDateTime().toLocalTime().toString());
            } else {
                row.add("");
                row.add("");
            }

            row.add(r.fulfilledTime != null ? r.fulfilledTime.toString() : "");
            row.add(r.totalAmount);
            row.add(r.status); // make sure your OrderRow.status maps to status_of in DB
            row.add("actions");
            model.addRow(row);
        }

        lblPageInfo.setText("Page " + currentPage + " / " + totalPages);
    }

    // ---------------- Action cell renderer/editor ----------------
    private class ActionRenderer extends JPanel implements TableCellRenderer {
        private final JButton btnFulfill = new JButton("Fulfill");
        private final JButton btnCancel = new JButton("Cancel");

        public ActionRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 6, 0));
            add(btnFulfill);
            add(btnCancel);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                int row, int col) {
            String status = (String) table.getValueAt(row, 6);
            boolean pending = "pending".equalsIgnoreCase(status);
            btnFulfill.setEnabled(pending);
            btnCancel.setEnabled(pending);
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    private class ActionEditor extends AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        private final JButton btnFulfill = new JButton("Fulfill");
        private final JButton btnCancel = new JButton("Cancel");
        private int editingModelRow = -1;

        public ActionEditor() {
            btnFulfill.setMargin(new Insets(2, 6, 2, 6));
            btnCancel.setMargin(new Insets(2, 6, 2, 6));
            panel.add(btnFulfill);
            panel.add(btnCancel);

            btnFulfill.addActionListener(e -> doFulfill());
            btnCancel.addActionListener(e -> doCancel());
        }

        private void doFulfill() {
            if (editingModelRow < 0)
                return;
            int orderId = (int) model.getValueAt(editingModelRow, 0);
            String status = (String) model.getValueAt(editingModelRow, 6);

            if (!"pending".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(OrderListFrame.this, "Only pending orders can be fulfilled.");
                fireEditingStopped();
                return;
            }

            boolean ok = OrderDAO.markOrderFulfilled(orderId);
            if (ok) {
                JOptionPane.showMessageDialog(OrderListFrame.this, "Order #" + orderId + " fulfilled.");
                loadAllRows();
            } else {
                JOptionPane.showMessageDialog(OrderListFrame.this, "Failed to fulfill order.");
            }
            fireEditingStopped();
        }

        private void doCancel() {
            if (editingModelRow < 0)
                return;
            int orderId = (int) model.getValueAt(editingModelRow, 0);
            String status = (String) model.getValueAt(editingModelRow, 6);

            if (!"pending".equalsIgnoreCase(status)) {
                JOptionPane.showMessageDialog(OrderListFrame.this, "Only pending orders can be cancelled.");
                fireEditingStopped();
                return;
            }

            boolean ok = OrderDAO.cancelOrder(orderId);
            if (ok) {
                JOptionPane.showMessageDialog(OrderListFrame.this, "Order #" + orderId + " cancelled.");
                loadAllRows();
            } else {
                JOptionPane.showMessageDialog(OrderListFrame.this, "Failed to cancel order.");
            }
            fireEditingStopped();
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int viewRow,
                int col) {
            editingModelRow = table.convertRowIndexToModel(viewRow);
            String status = (String) model.getValueAt(editingModelRow, 6);
            boolean pending = "pending".equalsIgnoreCase(status);
            btnFulfill.setEnabled(pending);
            btnCancel.setEnabled(pending);
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return null;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new OrderListFrame().setVisible(true));
    }
}

