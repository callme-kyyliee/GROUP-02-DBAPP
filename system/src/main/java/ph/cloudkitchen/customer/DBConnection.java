package ph.cloudkitchen.customer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DBConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/cloudkitchen_customer"
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Manila&characterEncoding=UTF-8";
    private static final String USER = "root";
    private static final String PASSWORD = "C@m3r0n0622";

    /**
     * Get a new connection. No singleton, avoids timeout issues.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void closeQuietly(Connection conn) {
        if (conn != null) try { conn.close(); } catch (SQLException ignored) {}
    }

    public static void closeQuietly(Statement stmt) {
        if (stmt != null) try { stmt.close(); } catch (SQLException ignored) {}
    }

    public static void closeQuietly(ResultSet rs) {
        if (rs != null) try { rs.close(); } catch (SQLException ignored) {}
    }
}
