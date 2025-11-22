package ph.cloudkitchen.customer.dao;

import ph.cloudkitchen.customer.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrderDAO {

    // -------------------- INSERT ORDER WITH POINTS --------------------
    public static boolean insertOrderWithPoints(int customerId, double totalAmount, int pointsToUse) {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            // 1. Insert order
            String sql = "INSERT INTO customer_order (customer_id, total_amount, status_of) VALUES (?, ?, 'pending')";
            int orderId;
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, customerId);
                stmt.setDouble(2, totalAmount);
                stmt.executeUpdate();

                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) orderId = rs.getInt(1);
                    else throw new SQLException("Failed to get order ID");
                }
            }

            // 2. Deduct loyalty points (recorded in customer_loyalty)
            if (pointsToUse > 0) {
                String sqlLoyalty = """
                    INSERT INTO customer_loyalty
                    (customer_id, order_id, loyalty_points, loyalty_tier, points_status, points_added, points_used)
                    VALUES (?, ?, 0, ?, 'claimed', 0, ?)
                """;
                try (PreparedStatement stmt = conn.prepareStatement(sqlLoyalty)) {
                    stmt.setInt(1, customerId);
                    stmt.setInt(2, orderId);
                    stmt.setString(3, CustomerDAO.calculateLoyaltyTier(CustomerDAO.getTotalLoyaltyPoints(customerId)));
                    stmt.setInt(4, pointsToUse);
                    stmt.executeUpdate();
                }
            }

            conn.commit();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    // -------------------- MARK ORDER FULFILLED & ADD LOYALTY POINTS --------------------
    public static boolean markOrderFulfilled(int orderId) {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            // Get customer_id and totalAmount
            int customerId;
            double totalAmount;
            String sqlSelect = "SELECT customer_id, total_amount FROM customer_order WHERE order_id=? AND status_of='pending'";
            try (PreparedStatement stmt = conn.prepareStatement(sqlSelect)) {
                stmt.setInt(1, orderId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        customerId = rs.getInt("customer_id");
                        totalAmount = rs.getDouble("total_amount");
                    } else return false;
                }
            }

            // Update order status
            String sqlUpdate = "UPDATE customer_order SET status_of='fulfilled', order_completed_time=NOW() WHERE order_id=?";
            try (PreparedStatement stmt = conn.prepareStatement(sqlUpdate)) {
                stmt.setInt(1, orderId);
                stmt.executeUpdate();
            }

            // Add loyalty points earned
            int pointsToAdd = (int) (totalAmount / 10);
            String sqlLoyalty = """
                INSERT INTO customer_loyalty
                (customer_id, order_id, loyalty_points, loyalty_tier, points_status, points_added, points_used)
                VALUES (?, ?, ?, ?, 'added', ?, 0)
            """;
            try (PreparedStatement stmt = conn.prepareStatement(sqlLoyalty)) {
                stmt.setInt(1, customerId);
                stmt.setInt(2, orderId);
                stmt.setInt(3, CustomerDAO.getTotalLoyaltyPoints(customerId) + pointsToAdd);
                stmt.setString(4, CustomerDAO.calculateLoyaltyTier(CustomerDAO.getTotalLoyaltyPoints(customerId) + pointsToAdd));
                stmt.setInt(5, pointsToAdd);
                stmt.executeUpdate();
            }

            conn.commit();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    // -------------------- CANCEL ORDER & REFUND POINTS --------------------
    public static boolean cancelOrder(int orderId) {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            // Get customer_id
            int customerId;
            String sqlSelect = "SELECT customer_id FROM customer_order WHERE order_id=? AND status_of='pending'";
            try (PreparedStatement stmt = conn.prepareStatement(sqlSelect)) {
                stmt.setInt(1, orderId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) customerId = rs.getInt("customer_id");
                    else return false;
                }
            }

            // Cancel order
            String sqlCancel = "UPDATE customer_order SET status_of='cancelled' WHERE order_id=?";
            try (PreparedStatement stmt = conn.prepareStatement(sqlCancel)) {
                stmt.setInt(1, orderId);
                stmt.executeUpdate();
            }

            // Refund any claimed points
            String sqlRefund = """
                UPDATE customer_loyalty
                SET loyalty_points = loyalty_points + points_used,
                    points_status='added',
                    points_used=0
                WHERE order_id=? AND points_status='claimed'
            """;
            try (PreparedStatement stmt = conn.prepareStatement(sqlRefund)) {
                stmt.setInt(1, orderId);
                stmt.executeUpdate();
            }

            conn.commit();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }



    // -------------------- GET ALL ORDERS (for admin) --------------------
    public static List<OrderRow> getAllOrderRows() {
        List<OrderRow> list = new ArrayList<>();
        String sql = "SELECT order_id, customer_id, order_date_time, order_completed_time, total_amount, status_of FROM customer_order ORDER BY order_date_time DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                OrderRow row = new OrderRow();
                row.orderId = rs.getInt("order_id");
                row.customerId = rs.getInt("customer_id");
                row.orderDateTime = rs.getTimestamp("order_date_time");
                row.fulfilledTime = rs.getTimestamp("order_completed_time");
                row.totalAmount = rs.getDouble("total_amount");
                row.status = rs.getString("status_of");
                list.add(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // -------------------- SEARCH ORDERS --------------------
    public static List<OrderRow> searchOrders(String query) {
        List<OrderRow> list = new ArrayList<>();
        String sql = "SELECT order_id, customer_id, order_date_time, order_completed_time, total_amount, status_of " +
                     "FROM customer_order " +
                     "WHERE order_id LIKE ? OR status_of LIKE ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "%" + query + "%");
            stmt.setString(2, "%" + query + "%");

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    OrderRow row = new OrderRow();
                    row.orderId = rs.getInt("order_id");
                    row.customerId = rs.getInt("customer_id");
                    row.orderDateTime = rs.getTimestamp("order_date_time");
                    row.fulfilledTime = rs.getTimestamp("order_completed_time");
                    row.totalAmount = rs.getDouble("total_amount");
                    row.status = rs.getString("status_of");
                    list.add(row);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // -------------------- GET CUSTOMER ORDERS --------------------
    public static List<Order> getCustomerOrders(String email) {
        List<Order> orders = new ArrayList<>();
        String sql = "SELECT o.order_id, o.customer_id, o.order_date_time, o.order_completed_time, o.total_amount, o.status_of "
                +
                "FROM customer_order o " +
                "JOIN customer_profile c ON o.customer_id = c.customer_id " +
                "WHERE c.email = ? " +
                "ORDER BY o.order_date_time DESC";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Order o = new Order();
                    o.setOrderId(rs.getInt("order_id"));
                    o.setCustomerId(rs.getInt("customer_id"));
                    Timestamp ts = rs.getTimestamp("order_date_time");
                    if (ts != null)
                        o.setOrderDateTime(ts.toLocalDateTime());
                    o.setOrderCompletedTime(rs.getTimestamp("order_completed_time"));
                    o.setTotalAmount(rs.getDouble("total_amount"));
                    o.setStatus(rs.getString("status_of"));
                    orders.add(o);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return orders;
    }
    
    // -------------------- GET CUSTOMER FEEDBACK IF THERE'S NONE FOR ORDER --------------------
    public static List<Order> getCustomerOrdersWithoutFeedback(int customerId) {
        List<Order> orders = new ArrayList<>();
        String sql = """
            SELECT o.order_id, o.order_date_time, o.total_amount
            FROM customer_order o
            LEFT JOIN customer_feedback f
            ON o.order_id = f.order_id AND o.customer_id = f.customer_id
            WHERE o.customer_id = ? AND f.feedback_id IS NULL AND o.status_of='fulfilled'
            ORDER BY o.order_date_time DESC
            """;

        try (Connection conn = DBConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Order order = new Order();
                    order.setOrderId(rs.getInt("order_id"));
                    Timestamp ts = rs.getTimestamp("order_date_time");
                    if (ts != null) order.setOrderDateTime(ts.toLocalDateTime());
                    order.setTotalAmount(rs.getDouble("total_amount"));
                    orders.add(order);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return orders;
    }


    // -------------------- INNER CLASSES --------------------
    public static class OrderRow {
        public int orderId;
        public int customerId;
        public Timestamp orderDateTime;
        public Timestamp fulfilledTime;
        public double totalAmount;
        public String status;
    }

    public static class Order {
        private int orderId;
        private int customerId;
        private LocalDateTime orderDateTime;
        private Timestamp orderCompletedTime;
        private double totalAmount;
        private String status;

        public int getOrderId() { return orderId; }
        public void setOrderId(int orderId) { this.orderId = orderId; }

        public int getCustomerId() { return customerId; }
        public void setCustomerId(int customerId) { this.customerId = customerId; }

        public LocalDateTime getOrderDateTime() { return orderDateTime; }
        public void setOrderDateTime(LocalDateTime orderDateTime) { this.orderDateTime = orderDateTime; }

        public Timestamp getOrderCompletedTime() { return orderCompletedTime; }
        public void setOrderCompletedTime(Timestamp orderCompletedTime) { this.orderCompletedTime = orderCompletedTime; }

        public double getTotalAmount() { return totalAmount; }
        public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
