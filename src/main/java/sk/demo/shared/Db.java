package sk.demo.shared;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Tiny JDBC helper. The desktop app and the web modules use the SAME database as OFBiz (Derby network server),
 * like Oracle Forms and custom Java modules share the EBS database. Custom tables are prefixed XXD_ (like XXENG_ in EBS).
 */
public final class Db {
    public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }
    public interface TxBody { void run(Connection c) throws SQLException; }

    private final String url, user, password;

    public Db(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Db fromSettings() {
        return new Db(setting("desktop.jdbc.url", "jdbc:derby://localhost:1527/ofbiz"),
                setting("desktop.jdbc.user", "ofbiz"), setting("desktop.jdbc.password", "ofbiz"));
    }

    /** System property, then env variable (dots to underscores, upper case), then default. */
    public static String setting(String key, String def) {
        String v = System.getProperty(key);
        if (v == null) v = System.getenv(key.toUpperCase().replace('.', '_'));
        return v == null || v.isBlank() ? def : v;
    }

    public Connection open() throws SQLException {
        Connection c = DriverManager.getConnection(url, user, password);
        c.setSchema("OFBIZ");
        return c;
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) out.add(mapper.map(rs));
                return out;
            }
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public int update(String sql, Object... params) {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public void tx(TxBody body) {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                body.run(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public static int exec(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p == null) ps.setObject(i + 1, null);
            else if (p instanceof LocalDate d) ps.setDate(i + 1, Date.valueOf(d));
            else if (p instanceof LocalDateTime t) ps.setTimestamp(i + 1, Timestamp.valueOf(t));
            else ps.setObject(i + 1, p);
        }
    }

    public static LocalDate date(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }

    public static LocalDate dateOfTimestamp(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime().toLocalDate();
    }

    /** Creates the custom XXD_ tables when they do not exist yet (the demo has no installer for them). */
    public void ensureSchema() {
        String[][] tables = {
                {"XXD_LINE_EXT", """
                CREATE TABLE XXD_LINE_EXT (ORDER_ID VARCHAR(20) NOT NULL, ITEM_SEQ VARCHAR(20) NOT NULL,
                  RELEASE_FLAG CHAR(1), PRIORITY VARCHAR(10), WEEK_NO VARCHAR(10), CARRIER VARCHAR(80),
                  TRANSPORT_TYPE VARCHAR(10), LOADING_PLACE VARCHAR(80), REQUIRED_DATE DATE,
                  PRIMARY KEY (ORDER_ID, ITEM_SEQ))"""},
                {"XXD_CERT_REC", """
                CREATE TABLE XXD_CERT_REC (REC_ID VARCHAR(20) NOT NULL PRIMARY KEY, ORDER_ID VARCHAR(20), ITEM_SEQ VARCHAR(20),
                  SCHEME VARCHAR(40), CERT_NO VARCHAR(80), HARVEST_YEAR INT, REGION VARCHAR(80),
                  TRANSPORT_TYPE VARCHAR(10), DISTANCE_KM INT, CREATED TIMESTAMP)"""},
                {"XXD_REQUEST", """
                CREATE TABLE XXD_REQUEST (REQUEST_ID INT NOT NULL PRIMARY KEY, PROGRAM VARCHAR(80), PARAMS VARCHAR(255),
                  PHASE VARCHAR(20), STATUS VARCHAR(20), SUBMITTED TIMESTAMP, FINISHED TIMESTAMP)"""},
                {"XXD_PLANNED", """
                CREATE TABLE XXD_PLANNED (PLAN_ID VARCHAR(20) NOT NULL PRIMARY KEY, ORDER_ID VARCHAR(20), ITEM_SEQ VARCHAR(20),
                  PRODUCT_ID VARCHAR(20), PRODUCT_NAME VARCHAR(100), CUSTOMER VARCHAR(120), DELIVERY_DATE DATE, QTY INT,
                  TRANSPORT_TYPE VARCHAR(10), CARRIER VARCHAR(80), LOADING_PLACE VARCHAR(80), STATE VARCHAR(20),
                  SLOT_DATE DATE, SLOT_TIME VARCHAR(5))"""},
                {"XXD_SLOT", """
                CREATE TABLE XXD_SLOT (SLOT_DATE DATE NOT NULL, SLOT_TIME VARCHAR(5) NOT NULL, PLAN_ID VARCHAR(20),
                  PRIMARY KEY (SLOT_DATE, SLOT_TIME))"""}};
        try (Connection c = open()) {
            for (String[] t : tables) {
                try (ResultSet rs = c.getMetaData().getTables(null, "OFBIZ", t[0], null)) {
                    if (rs.next()) continue;
                }
                try (Statement st = c.createStatement()) {
                    st.execute(t[1]);
                } catch (SQLException e) {
                    if (!"X0Y32".equals(e.getSQLState())) throw e; // already exists (another process was faster)
                }
            }
        } catch (SQLException e) {
            throw new DbException(e);
        }
    }

    public static class DbException extends RuntimeException {
        public DbException(SQLException e) {
            super("DB error: " + e.getMessage(), e);
        }
    }
}
