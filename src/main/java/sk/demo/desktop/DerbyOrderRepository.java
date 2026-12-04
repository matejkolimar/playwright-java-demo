package sk.demo.desktop;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC access to the OFBiz Derby database (network server on localhost:1527, started inside the OFBiz JVM).
 * Same idea as Oracle Forms on top of the EBS database: the web app and the desktop screen share one DB.
 */
public class DerbyOrderRepository implements OrderRepository {
    private final String url;
    private final String user;
    private final String password;

    public DerbyOrderRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static DerbyOrderRepository fromEnv() {
        return new DerbyOrderRepository(
                setting("desktop.jdbc.url", "jdbc:derby://localhost:1527/ofbiz"),
                setting("desktop.jdbc.user", "ofbiz"),
                setting("desktop.jdbc.password", "ofbiz"));
    }

    static String setting(String key, String def) {
        String v = System.getProperty(key);
        if (v == null) v = System.getenv(key.toUpperCase().replace('.', '_'));
        return v == null || v.isBlank() ? def : v;
    }

    private Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection(url, user, password);
        c.setSchema("OFBIZ");
        return c;
    }

    @Override
    public Optional<OrderRecord> findOrder(String orderId) {
        String sql = """
                SELECT oh.ORDER_ID, oh.STATUS_ID, si.DESCRIPTION,
                       p.FIRST_NAME, p.LAST_NAME, orl.PARTY_ID,
                       sg.ESTIMATED_DELIVERY_DATE, sg.FACILITY_ID
                  FROM ORDER_HEADER oh
                  LEFT JOIN STATUS_ITEM si ON si.STATUS_ID = oh.STATUS_ID
                  LEFT JOIN ORDER_ROLE orl ON orl.ORDER_ID = oh.ORDER_ID AND orl.ROLE_TYPE_ID = 'PLACING_CUSTOMER'
                  LEFT JOIN PERSON p ON p.PARTY_ID = orl.PARTY_ID
                  LEFT JOIN ORDER_ITEM_SHIP_GROUP sg ON sg.ORDER_ID = oh.ORDER_ID AND sg.SHIP_GROUP_SEQ_ID = '00001'
                 WHERE oh.ORDER_ID = ?""";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, orderId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                String name = rs.getString("FIRST_NAME") == null ? rs.getString("PARTY_ID")
                        : rs.getString("FIRST_NAME") + " " + rs.getString("LAST_NAME") + " (" + rs.getString("PARTY_ID") + ")";
                Timestamp eta = rs.getTimestamp("ESTIMATED_DELIVERY_DATE");
                return Optional.of(new OrderRecord(rs.getString("ORDER_ID"), name, rs.getString("STATUS_ID"),
                        rs.getString("DESCRIPTION"), eta == null ? null : eta.toLocalDateTime().toLocalDate(),
                        rs.getString("FACILITY_ID")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("DB error: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String[]> warehouses() {
        String sql = "SELECT FACILITY_ID, FACILITY_NAME FROM FACILITY WHERE FACILITY_TYPE_ID = 'WAREHOUSE' ORDER BY FACILITY_NAME";
        List<String[]> out = new ArrayList<>();
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(new String[]{rs.getString(1), rs.getString(2)});
        } catch (SQLException e) {
            throw new IllegalStateException("DB error: " + e.getMessage(), e);
        }
        return out;
    }

    @Override
    public String saveDispatch(String orderId, LocalDate deliveryDate, String facilityId, String note, String user) {
        String noteId = "DSK" + System.currentTimeMillis();
        Timestamp now = new Timestamp(System.currentTimeMillis());
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("""
                        UPDATE ORDER_ITEM_SHIP_GROUP
                           SET ESTIMATED_DELIVERY_DATE = ?, FACILITY_ID = ?,
                               LAST_UPDATED_STAMP = ?, LAST_UPDATED_TX_STAMP = ?
                         WHERE ORDER_ID = ?""")) {
                    ps.setTimestamp(1, deliveryDate == null ? null : Timestamp.valueOf(deliveryDate.atStartOfDay()));
                    ps.setString(2, facilityId);
                    ps.setTimestamp(3, now);
                    ps.setTimestamp(4, now);
                    ps.setString(5, orderId);
                    if (ps.executeUpdate() == 0) throw new SQLException("Order " + orderId + " has no ship group");
                }
                if (note != null && !note.isBlank()) {
                    try (PreparedStatement ps = c.prepareStatement("""
                            INSERT INTO NOTE_DATA (NOTE_ID, NOTE_NAME, NOTE_INFO, NOTE_DATE_TIME, NOTE_PARTY,
                                   LAST_UPDATED_STAMP, LAST_UPDATED_TX_STAMP, CREATED_STAMP, CREATED_TX_STAMP)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
                        ps.setString(1, noteId);
                        ps.setString(2, "Dispatch (desktop)");
                        ps.setString(3, note);
                        ps.setTimestamp(4, now);
                        ps.setString(5, user);
                        for (int i = 6; i <= 9; i++) ps.setTimestamp(i, now);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement("""
                            INSERT INTO ORDER_HEADER_NOTE (ORDER_ID, NOTE_ID, INTERNAL_NOTE,
                                   LAST_UPDATED_STAMP, LAST_UPDATED_TX_STAMP, CREATED_STAMP, CREATED_TX_STAMP)
                            VALUES (?, ?, 'Y', ?, ?, ?, ?)""")) {
                        ps.setString(1, orderId);
                        ps.setString(2, noteId);
                        for (int i = 3; i <= 6; i++) ps.setTimestamp(i, now);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return noteId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("DB error: " + e.getMessage(), e);
        }
    }
}
