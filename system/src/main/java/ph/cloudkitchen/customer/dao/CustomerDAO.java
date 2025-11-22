package ph.cloudkitchen.customer.dao;

import ph.cloudkitchen.customer.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    // -------------------- LOGIN --------------------
    public static Customer loginCustomer(String email, String password) {
        String sql = """
            SELECT cp.customer_id, cp.first_name, cp.last_name, cp.email, cp.contact_number, 
                   cp.status_of, cp.password_of,
                   ca.house_no_and_street, ca.barangay, ca.city, ca.province, ca.zipcode,
                   COALESCE(SUM(cl.points_added - cl.points_used), 0) AS total_points,
                   COALESCE(MAX(cl.loyalty_tier), 'Bronze') AS loyalty_tier,
                   COALESCE(SUM(cl.points_used), 0) AS rewards_claimed
            FROM customer_profile cp
            LEFT JOIN customer_address ca ON cp.customer_id = ca.customer_id
            LEFT JOIN customer_loyalty cl ON cp.customer_id = cl.customer_id
            WHERE cp.email = ?
            GROUP BY cp.customer_id
        """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) return null;

            String dbPassword = rs.getString("password_of");
            if (!password.equals(dbPassword)) return null;

            return new Customer(
                rs.getInt("customer_id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("email"),
                rs.getString("contact_number"),
                rs.getString("status_of"),
                rs.getString("house_no_and_street"),
                rs.getString("barangay"),
                rs.getString("city"),
                rs.getString("province"),
                rs.getString("zipcode"),
                rs.getInt("total_points"),
                rs.getString("loyalty_tier"),
                rs.getInt("rewards_claimed")
            );

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // -------------------- LOGIN & STATUS --------------------
    public static boolean isValidCustomer(String email) {
        String sql = "SELECT status_of FROM customer_profile WHERE email = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            return rs.next() && "active".equals(rs.getString("status_of"));
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public static String getCustomerStatus(String email) {
        String sql = "SELECT status_of FROM customer_profile WHERE email = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("status_of");
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public static boolean updateCustomerStatus(String email, String newStatus) {
        String sql = "UPDATE customer_profile SET status_of = ? WHERE email = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newStatus);
            stmt.setString(2, email);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public static boolean deactivateCustomer(String email) { return updateCustomerStatus(email, "deactivated"); }
    public static boolean deleteCustomer(String email) { return updateCustomerStatus(email, "deleted"); }

    // -------------------- CREATE CUSTOMER --------------------
    public static boolean createCustomer(String firstName, String lastName, String email, String contact,
                                         String houseNoStreet, String barangay, String city, String province, String zipcode) {
        String insertProfileSQL =
            "INSERT INTO customer_profile (first_name, last_name, email, contact_number, status_of) VALUES (?, ?, ?, ?, 'active')";
        String insertAddressSQL =
            "INSERT INTO customer_address (customer_id, house_no_and_street, barangay, city, province, zipcode) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            int customerId;
            try (PreparedStatement profileStmt = conn.prepareStatement(insertProfileSQL, Statement.RETURN_GENERATED_KEYS)) {
                profileStmt.setString(1, firstName);
                profileStmt.setString(2, lastName);
                profileStmt.setString(3, email);
                profileStmt.setString(4, contact);
                if (profileStmt.executeUpdate() == 0) { conn.rollback(); return false; }
                try (ResultSet rs = profileStmt.getGeneratedKeys()) {
                    if (!rs.next()) { conn.rollback(); return false; }
                    customerId = rs.getInt(1);
                }
            }

            try (PreparedStatement addressStmt = conn.prepareStatement(insertAddressSQL)) {
                addressStmt.setInt(1, customerId);
                addressStmt.setString(2, houseNoStreet);
                addressStmt.setString(3, barangay);
                addressStmt.setString(4, city);
                addressStmt.setString(5, province);
                addressStmt.setString(6, zipcode);
                addressStmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            try { if (conn != null) conn.rollback(); } catch (SQLException ignore) {}
            return false;
        } finally {
            try { if (conn != null) { conn.setAutoCommit(true); conn.close(); } } catch (SQLException ignore) {}
        }
    }

    public static boolean createCustomer(String firstName, String lastName, String email, String contactNumber) {
        return createCustomer(firstName, lastName, email, contactNumber, "", "", "", "", "");
    }

    public static boolean reactivateCustomerIfDeactivated(String email) {
        String sql = "UPDATE customer_profile SET status_of='active' WHERE email=? AND status_of='deactivated'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // -------------------- GET CUSTOMER BY EMAIL --------------------
    public static Customer getCustomerByEmail(String email) {
        String sql = """
            SELECT cp.customer_id, cp.first_name, cp.last_name, cp.email, cp.contact_number, cp.status_of,
                   ca.house_no_and_street, ca.barangay, ca.city, ca.province, ca.zipcode,
                   COALESCE(SUM(cl.points_added - cl.points_used),0) AS total_points,
                   COALESCE(MAX(cl.loyalty_tier),'Bronze') AS loyalty_tier,
                   COALESCE(SUM(cl.points_used),0) AS rewards_claimed
            FROM customer_profile cp
            LEFT JOIN customer_address ca ON cp.customer_id = ca.customer_id
            LEFT JOIN customer_loyalty cl ON cp.customer_id = cl.customer_id
            WHERE cp.email = ?
            GROUP BY cp.customer_id
        """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Customer(
                    rs.getInt("customer_id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getString("email"),
                    rs.getString("contact_number"),
                    rs.getString("status_of"),
                    rs.getString("house_no_and_street"),
                    rs.getString("barangay"),
                    rs.getString("city"),
                    rs.getString("province"),
                    rs.getString("zipcode"),
                    rs.getInt("total_points"),
                    rs.getString("loyalty_tier"),
                    rs.getInt("rewards_claimed")
                );
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // -------------------- CUSTOMER ADDRESS --------------------
    public static boolean updateCustomerAddress(int customerId, String houseNoStreet, String barangay,
                                                String city, String province, String zipcode) {
        String sql = "UPDATE customer_address SET house_no_and_street=?, barangay=?, city=?, province=?, zipcode=? WHERE customer_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, houseNoStreet);
            stmt.setString(2, barangay);
            stmt.setString(3, city);
            stmt.setString(4, province);
            stmt.setString(5, zipcode);
            stmt.setInt(6, customerId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public static CustomerAddress getAddressByCustomerId(int customerId) {
        String sql = "SELECT * FROM customer_address WHERE customer_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new CustomerAddress(
                        rs.getInt("address_id"),
                        rs.getInt("customer_id"),
                        rs.getString("house_no_and_street"),
                        rs.getString("barangay"),
                        rs.getString("city"),
                        rs.getString("province"),
                        rs.getString("zipcode")
                    );
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // -------------------- LOYALTY HELPERS --------------------
    public static int getTotalLoyaltyPoints(int customerId) {
        String sql = "SELECT COALESCE(SUM(points_added - points_used),0) AS total_points FROM customer_loyalty WHERE customer_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt("total_points");
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public static String calculateLoyaltyTier(int points) {
        if (points >= 500) return "Platinum";
        if (points >= 200) return "Gold";
        if (points >= 100) return "Silver";
        return "Bronze";
    }

    // -------------------- ADD LOYALTY POINTS --------------------
    public static boolean addLoyaltyPoints(int customerId, int points, int orderId, Connection conn) throws SQLException {
        String tier = calculateLoyaltyTier(getTotalLoyaltyPoints(customerId) + points);
        String sql = """
            INSERT INTO customer_loyalty (customer_id, order_id, points_added, loyalty_tier, points_status)
            VALUES (?, ?, ?, ?, 'added')
        """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            stmt.setInt(2, orderId);
            stmt.setInt(3, points);
            stmt.setString(4, tier);
            stmt.executeUpdate();
        }
        return true;
    }

    // -------------------- DEDUCT LOYALTY POINTS --------------------
    public static boolean deductLoyaltyPoints(int customerId, int points, int orderId, Connection conn) throws SQLException {
        int currentPoints = getTotalLoyaltyPoints(customerId);
        if (currentPoints < points) return false;

        String sql = """
            INSERT INTO customer_loyalty (customer_id, order_id, points_used, loyalty_tier, points_status)
            VALUES (?, ?, ?, ?, 'claimed')
        """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            stmt.setInt(2, orderId);
            stmt.setInt(3, points);
            stmt.setString(4, calculateLoyaltyTier(currentPoints - points));
            stmt.executeUpdate();
        }
        return true;
    }

    // -------------------- REFUND LOYALTY POINTS --------------------
    public static boolean refundLoyaltyPoints(int customerId, int points, int orderId, Connection conn) throws SQLException {
        return addLoyaltyPoints(customerId, points, orderId, conn);
    }

    // -------------------- GET EMAIL BY ID --------------------
    public static String getCustomerEmailById(int customerId) {
        String sql = "SELECT email FROM customer_profile WHERE customer_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("email");
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // -------------------- ADMIN METHODS --------------------
    public static int getTotalCustomers() {
        String sql = "SELECT COUNT(*) FROM customer_profile";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    public static class CustomerRow {
        public int id;
        public String name;
        public String email;
        public String contact;
        public String status;
        public Timestamp createdAt;
        public Timestamp updatedAt;
    }

    public static List<CustomerRow> getAllCustomersDetailed() {
        List<CustomerRow> list = new ArrayList<>();
        String sql = "SELECT * FROM customer_profile";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                CustomerRow c = new CustomerRow();
                c.id = rs.getInt("customer_id");
                c.name = rs.getString("first_name") + " " + rs.getString("last_name");
                c.email = rs.getString("email");
                c.contact = rs.getString("contact_number");
                c.status = rs.getString("status_of");
                c.createdAt = rs.getTimestamp("created_at");
                c.updatedAt = rs.getTimestamp("updated_at");
                list.add(c);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static List<CustomerRow> searchCustomers(String q) {
        List<CustomerRow> list = new ArrayList<>();
        String sql = """
            SELECT * FROM customer_profile
            WHERE first_name LIKE ? OR last_name LIKE ? OR email LIKE ? OR contact_number LIKE ?
        """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            String param = "%" + q + "%";
            stmt.setString(1, param);
            stmt.setString(2, param);
            stmt.setString(3, param);
            stmt.setString(4, param);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    CustomerRow c = new CustomerRow();
                    c.id = rs.getInt("customer_id");
                    c.name = rs.getString("first_name") + " " + rs.getString("last_name");
                    c.email = rs.getString("email");
                    c.contact = rs.getString("contact_number");
                    c.status = rs.getString("status_of");
                    c.createdAt = rs.getTimestamp("created_at");
                    c.updatedAt = rs.getTimestamp("updated_at");
                    list.add(c);
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public static boolean updateCustomerStatusById(int id, String status) {
        String sql = "UPDATE customer_profile SET status_of=? WHERE customer_id=?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // -------------------- SUBMIT FEEDBACK --------------------
    public static boolean submitFeedback(int customerId, int orderId, int rating, String category, String comments) {
        String checkSql = "SELECT COUNT(*) FROM customer_feedback WHERE customer_id = ? AND order_id = ?";
        String insertSql = "INSERT INTO customer_feedback (customer_id, order_id, feedback_rating, feedback_category, feedback_comments) "
                        + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            // Check if feedback already exists
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setInt(1, customerId);
                checkStmt.setInt(2, orderId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        // Feedback already exists
                        return false;
                    }
                }
            }

            // Insert new feedback
            try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                stmt.setInt(1, customerId);
                stmt.setInt(2, orderId);
                stmt.setInt(3, rating);
                stmt.setString(4, category);
                stmt.setString(5, comments);

                int inserted = stmt.executeUpdate();
                return inserted > 0;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    // -------------------- GET FEEDBACK BY CUSTOMER --------------------
    public static List<Feedback> getFeedbackByCustomer(int customerId) {
        List<Feedback> feedbackList = new ArrayList<>();
        String sql = "SELECT feedback_id, order_id, feedback_rating, feedback_category, feedback_comments, date_submitted "
                + "FROM customer_feedback WHERE customer_id = ? ORDER BY date_submitted DESC";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Feedback f = new Feedback();
                    f.setFeedbackId(rs.getInt("feedback_id"));
                    f.setOrderId(rs.getInt("order_id"));
                    f.setRating(rs.getInt("feedback_rating"));
                    f.setCategory(rs.getString("feedback_category"));
                    f.setComments(rs.getString("feedback_comments"));
                    f.setDateSubmitted(rs.getTimestamp("date_submitted"));
                    feedbackList.add(f);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return feedbackList;
    }

    // -------------------- GET ALL FEEDBACK OF ALL CUSTOMERS --------------------
    public static List<Feedback> getAllFeedback() {
        List<Feedback> feedbackList = new ArrayList<>();
        String sql = "SELECT feedback_id, customer_id, order_id, feedback_rating, feedback_category, feedback_comments, date_submitted " +
                    "FROM customer_feedback ORDER BY date_submitted DESC";

        try (Connection conn = DBConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery()) {

            // Iterate through the result set and map to Feedback objects
            while (rs.next()) {
                Feedback feedback = new Feedback();
                feedback.setFeedbackId(rs.getInt("feedback_id"));
                feedback.setCustomerId(rs.getInt("customer_id"));
                feedback.setOrderId(rs.getInt("order_id"));
                feedback.setRating(rs.getInt("feedback_rating"));
                feedback.setCategory(rs.getString("feedback_category"));
                feedback.setComments(rs.getString("feedback_comments"));
                feedback.setDateSubmitted(rs.getTimestamp("date_submitted"));
                feedbackList.add(feedback);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return feedbackList;
    }


    // -------------------- FETCH ALL LOYALTY ENTRIES FOR CUSTOMER--------------------
    public static List<Loyalty> getLoyaltyEntriesForCustomer(int customerId) {
        List<Loyalty> loyaltyList = new ArrayList<>();
        String sql = """
            SELECT cl.loyalty_id, cl.customer_id, CONCAT(c.first_name, ' ', c.last_name) AS customer_name,
                cl.order_id, cl.loyalty_points, cl.loyalty_tier, cl.points_status, cl.points_added, 
                cl.points_used, cl.loyalty_date_time
            FROM customer_loyalty cl
            JOIN customer_profile c ON cl.customer_id = c.customer_id
            WHERE cl.customer_id = ?
            ORDER BY cl.loyalty_date_time DESC
        """;

        try (Connection conn = DBConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, customerId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Loyalty loyalty = new Loyalty();
                    loyalty.setLoyaltyId(rs.getInt("loyalty_id"));
                    loyalty.setCustomerId(rs.getInt("customer_id"));
                    loyalty.setCustomerName(rs.getString("customer_name"));
                    loyalty.setOrderId(rs.getInt("order_id"));
                    loyalty.setLoyaltyPoints(rs.getInt("loyalty_points"));
                    loyalty.setLoyaltyTier(rs.getString("loyalty_tier"));
                    loyalty.setPointsStatus(rs.getString("points_status"));
                    loyalty.setPointsAdded(rs.getInt("points_added"));
                    loyalty.setPointsUsed(rs.getInt("points_used"));
                    loyalty.setLoyaltyDateTime(rs.getTimestamp("loyalty_date_time"));
                    loyaltyList.add(loyalty);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return loyaltyList;
    }

    // -------------------- FETCH ALL LOYALTY ENTRIES OF ALL CUSTOMERS --------------------
    public static List<Loyalty> getAllLoyaltyEntries() {
        List<Loyalty> loyaltyList = new ArrayList<>();
        String sql = """
                    SELECT cl.loyalty_id, cl.customer_id, CONCAT(c.first_name, ' ', c.last_name) AS customer_name,
                        cl.order_id, cl.loyalty_points, cl.loyalty_tier, cl.points_status, cl.points_added,
                        cl.points_used, cl.loyalty_date_time
                    FROM customer_loyalty cl
                    JOIN customer_profile c ON cl.customer_id = c.customer_id
                    ORDER BY cl.loyalty_date_time DESC
                """;

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Loyalty loyalty = new Loyalty();
                loyalty.setLoyaltyId(rs.getInt("loyalty_id"));
                loyalty.setCustomerId(rs.getInt("customer_id"));
                loyalty.setCustomerName(rs.getString("customer_name"));
                loyalty.setOrderId(rs.getInt("order_id"));
                loyalty.setLoyaltyPoints(rs.getInt("loyalty_points"));
                loyalty.setLoyaltyTier(rs.getString("loyalty_tier"));
                loyalty.setPointsStatus(rs.getString("points_status"));
                loyalty.setPointsAdded(rs.getInt("points_added"));
                loyalty.setPointsUsed(rs.getInt("points_used"));
                loyalty.setLoyaltyDateTime(rs.getTimestamp("loyalty_date_time"));
                loyaltyList.add(loyalty);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return loyaltyList;
    }

    public static class Feedback {
        private int feedbackId;
        private int customerId;  // Make sure this field is declared
        private int orderId;
        private int rating;
        private String category;
        private String comments;
        private Timestamp dateSubmitted;

        // Getters and Setters
        public int getFeedbackId() { return feedbackId; }
        public void setFeedbackId(int feedbackId) { this.feedbackId = feedbackId; }

        public int getCustomerId() { return customerId; }  // Getter for customerId
        public void setCustomerId(int customerId) { this.customerId = customerId; }  // Setter for customerId

        public int getOrderId() { return orderId; }
        public void setOrderId(int orderId) { this.orderId = orderId; }

        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }

        public Timestamp getDateSubmitted() { return dateSubmitted; }
        public void setDateSubmitted(Timestamp dateSubmitted) { this.dateSubmitted = dateSubmitted; }
    }


    // -------------------- LOYALTY ENTRY CLASS --------------------
    public static class Loyalty {
        private int loyaltyId;
        private int customerId;
        private String customerName;
        private int orderId;
        private int loyaltyPoints;
        private String loyaltyTier;
        private String pointsStatus;
        private int pointsAdded;
        private int pointsUsed;
        private Timestamp loyaltyDateTime;

        // Getters and setters
        public int getLoyaltyId() {
            return loyaltyId;
        }

        public void setLoyaltyId(int loyaltyId) {
            this.loyaltyId = loyaltyId;
        }

        public int getCustomerId() {
            return customerId;
        }

        public void setCustomerId(int customerId) {
            this.customerId = customerId;
        }

        public String getCustomerName() {
            return customerName;
        }

        public void setCustomerName(String customerName) {
            this.customerName = customerName;
        }

        public int getOrderId() {
            return orderId;
        }

        public void setOrderId(int orderId) {
            this.orderId = orderId;
        }

        public int getLoyaltyPoints() {
            return loyaltyPoints;
        }

        public void setLoyaltyPoints(int loyaltyPoints) {
            this.loyaltyPoints = loyaltyPoints;
        }

        public String getLoyaltyTier() {
            return loyaltyTier;
        }

        public void setLoyaltyTier(String loyaltyTier) {
            this.loyaltyTier = loyaltyTier;
        }

        public String getPointsStatus() {
            return pointsStatus;
        }

        public void setPointsStatus(String pointsStatus) {
            this.pointsStatus = pointsStatus;
        }

        public int getPointsAdded() {
            return pointsAdded;
        }

        public void setPointsAdded(int pointsAdded) {
            this.pointsAdded = pointsAdded;
        }

        public int getPointsUsed() {
            return pointsUsed;
        }

        public void setPointsUsed(int pointsUsed) {
            this.pointsUsed = pointsUsed;
        }

        public Timestamp getLoyaltyDateTime() {
            return loyaltyDateTime;
        }

        public void setLoyaltyDateTime(Timestamp loyaltyDateTime) {
            this.loyaltyDateTime = loyaltyDateTime;
        }
    }
}
