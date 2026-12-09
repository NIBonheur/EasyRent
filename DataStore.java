import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JOptionPane;

public class DataStore {
    private static User currentUser = null;

    public static User getCurrentUser() { return currentUser; }
    public static void logout() { currentUser = null; }

    public static User login(String email, String password) {
        String sql = "SELECT * FROM users WHERE email = ? AND password = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email.trim());
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                User u = new User(
                    rs.getInt("id"),
                    rs.getString("full_name"),
                    rs.getString("email"),
                    rs.getString("phone"),
                    rs.getString("password")
                );
                u.setSubscribed(rs.getBoolean("subscribed"));
                currentUser = u;
                return u;
            }
        } catch (SQLException e) {
            showDbError(e);
        }
        return null;
    }

    public static User register(String fullName, String email, String phone, String password) {
        String sql = "INSERT INTO users (full_name, email, phone, password, subscribed) VALUES (?, ?, ?, ?, FALSE)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, fullName.trim());
            stmt.setString(2, email.trim());
            stmt.setString(3, phone.trim());
            stmt.setString(4, password);
            stmt.executeUpdate();

            ResultSet keys = stmt.getGeneratedKeys();
            if (keys.next()) {
                int newId = keys.getInt(1);
                currentUser = new User(newId, fullName.trim(), email.trim(), phone.trim(), password);
                return currentUser;
            }
        } catch (SQLIntegrityConstraintViolationException dup) {
            return null;
        } catch (SQLException e) {
            showDbError(e);
        }
        return null;
    }

    public static List<Listing> searchListings(String locationKeyword, String categoryFilter, String statusFilter) {
        List<Listing> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM listings WHERE 1=1");

        boolean hasLocation = (locationKeyword != null && !locationKeyword.trim().isEmpty());
        boolean hasCategory = (categoryFilter != null && !categoryFilter.equals("All Categories"));
        boolean onlyAvailable = "Only Available (Need Client)".equals(statusFilter);

        if (hasLocation) {
            sql.append(" AND (general_location LIKE ? OR title LIKE ?)");
        }
        if (hasCategory) {
            sql.append(" AND category = ?");
        }
        if (onlyAvailable) {
            sql.append(" AND availability_status = 'AVAILABLE'");
        }
        sql.append(" ORDER BY id DESC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            if (hasLocation) {
                String pattern = "%" + locationKeyword.trim() + "%";
                stmt.setString(idx++, pattern);
                stmt.setString(idx++, pattern);
            }
            if (hasCategory) {
                stmt.setString(idx, categoryFilter);
            }

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapListing(rs));
            }
        } catch (SQLException e) {
            showDbError(e);
        }
        return list;
    }

    public static List<Listing> getMyListings() {
        List<Listing> list = new ArrayList<>();
        if (currentUser == null) return list;

        String sql = "SELECT * FROM listings WHERE owner_id = ? ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, currentUser.getId());
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapListing(rs));
            }
        } catch (SQLException e) {
            showDbError(e);
        }
        return list;
    }

    public static void addListing(String title, String category, double price,
                                  String generalLocation, String description, String imagePath,
                                  String ownerName, String ownerPhone, String exactAddress) {
        if (currentUser == null) return;
        String sql = "INSERT INTO listings (owner_id, title, category, monthly_price_rwf, general_location, description, image_path, owner_name, owner_phone, exact_address, availability_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'AVAILABLE')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, currentUser.getId());
            stmt.setString(2, title);
            stmt.setString(3, category);
            stmt.setDouble(4, price);
            stmt.setString(5, generalLocation);
            stmt.setString(6, description);
            stmt.setString(7, imagePath);
            stmt.setString(8, ownerName);
            stmt.setString(9, ownerPhone);
            stmt.setString(10, exactAddress);
            stmt.executeUpdate();
        } catch (SQLException e) {
            showDbError(e);
        }
    }

    public static boolean toggleListingStatus(int listingId, String newStatus) {
        if (currentUser == null) return false;
        String sql = "UPDATE listings SET availability_status = ? WHERE id = ? AND owner_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, newStatus);
            stmt.setInt(2, listingId);
            stmt.setInt(3, currentUser.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            showDbError(e);
            return false;
        }
    }

    public static boolean deleteListing(int listingId) {
        if (currentUser == null) return false;
        String sql = "DELETE FROM listings WHERE id = ? AND owner_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, listingId);
            stmt.setInt(2, currentUser.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            showDbError(e);
            return false;
        }
    }

    public static boolean processSubscription(String payerPhone, String paymentChannel, String transactionRef) {
        if (currentUser == null || transactionRef == null || transactionRef.trim().length() < 4) {
            return false;
        }
        String insertPaySql = "INSERT INTO subscription_payments (user_id, payer_phone, payment_channel, transaction_ref, amount, bank_account, status) VALUES (?, ?, ?, ?, ?, ?, 'SETTLED_TO_NCBA')";
        String updateUserSql = "UPDATE users SET subscribed = TRUE WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement payStmt = conn.prepareStatement(insertPaySql);
                 PreparedStatement userStmt = conn.prepareStatement(updateUserSql)) {

                payStmt.setInt(1, currentUser.getId());
                payStmt.setString(2, payerPhone.trim());
                payStmt.setString(3, paymentChannel);
                payStmt.setString(4, transactionRef.trim());
                payStmt.setDouble(5, PaymentGatewayService.FEE_RWF);
                payStmt.setString(6, PaymentGatewayService.NCBA_ACCOUNT);
                payStmt.executeUpdate();

                userStmt.setInt(1, currentUser.getId());
                userStmt.executeUpdate();

                conn.commit();
                currentUser.setSubscribed(true);
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            showDbError(e);
            return false;
        }
    }

    private static Listing mapListing(ResultSet rs) throws SQLException {
        return new Listing(
            rs.getInt("id"),
            rs.getInt("owner_id"),
            rs.getString("title"),
            rs.getString("category"),
            rs.getDouble("monthly_price_rwf"),
            rs.getString("general_location"),
            rs.getString("description"),
            rs.getString("image_path"),
            rs.getString("owner_name"),
            rs.getString("owner_phone"),
            rs.getString("exact_address"),
            rs.getString("availability_status")
        );
    }

    private static void showDbError(SQLException e) {
        JOptionPane.showMessageDialog(null,
            "Database Error: Make sure XAMPP MySQL (port 3307) is running and 'easyrent_db' exists.\nDetails: " + e.getMessage(),
            "MySQL Connection Error", JOptionPane.ERROR_MESSAGE);
    }
}