package sk.demo.shared;

import sk.demo.shared.Models.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Orders, lines, line extension ("DFF"), certification records. Reads and writes the OFBiz tables directly. */
public class OrderDao {
    /** Business error with a Forms-style code, shown in the status bar / web message. */
    public static class BusinessException extends RuntimeException {
        public BusinessException(String message) { super(message); }
    }

    private final Db db;

    public OrderDao(Db db) { this.db = db; }

    public Optional<OrderHeader> findOrder(String orderId) {
        String sql = """
                SELECT oh.ORDER_ID, oh.STATUS_ID, si.DESCRIPTION, oh.ORDER_DATE, oh.GRAND_TOTAL, oh.CURRENCY_UOM,
                       p.FIRST_NAME, p.LAST_NAME, orl.PARTY_ID, sg.FACILITY_ID, f.FACILITY_NAME
                  FROM ORDER_HEADER oh
                  LEFT JOIN STATUS_ITEM si ON si.STATUS_ID = oh.STATUS_ID
                  LEFT JOIN ORDER_ROLE orl ON orl.ORDER_ID = oh.ORDER_ID AND orl.ROLE_TYPE_ID = 'PLACING_CUSTOMER'
                  LEFT JOIN PERSON p ON p.PARTY_ID = orl.PARTY_ID
                  LEFT JOIN ORDER_ITEM_SHIP_GROUP sg ON sg.ORDER_ID = oh.ORDER_ID AND sg.SHIP_GROUP_SEQ_ID = '00001'
                  LEFT JOIN FACILITY f ON f.FACILITY_ID = sg.FACILITY_ID
                 WHERE oh.ORDER_ID = ?""";
        return db.query(sql, rs -> {
            String name = rs.getString("FIRST_NAME") == null ? rs.getString("PARTY_ID")
                    : rs.getString("FIRST_NAME") + " " + rs.getString("LAST_NAME");
            Timestamp d = rs.getTimestamp("ORDER_DATE");
            return new OrderHeader(rs.getString("ORDER_ID"), name, rs.getString("STATUS_ID"), statusSk(rs.getString("STATUS_ID"), rs.getString("DESCRIPTION")),
                    d == null ? null : d.toLocalDateTime().toLocalDate(), rs.getBigDecimal("GRAND_TOTAL"),
                    rs.getString("CURRENCY_UOM"), rs.getString("FACILITY_ID"), rs.getString("FACILITY_NAME"));
        }, orderId.trim()).stream().findFirst();
    }

    static String statusSk(String id, String fallback) {
        return switch (id == null ? "" : id) {
            case "ORDER_CREATED" -> "Vytvorená";
            case "ORDER_APPROVED" -> "Schválená";
            case "ORDER_COMPLETED" -> "Dokončená";
            case "ORDER_CANCELLED" -> "Zrušená";
            default -> fallback;
        };
    }

    public List<OrderLine> lines(String orderId) {
        String sql = """
                SELECT i.ORDER_ITEM_SEQ_ID, i.PRODUCT_ID, i.ITEM_DESCRIPTION, i.QUANTITY, i.UNIT_PRICE,
                       e.RELEASE_FLAG, e.PRIORITY, e.WEEK_NO, e.CARRIER, e.TRANSPORT_TYPE, e.LOADING_PLACE, e.REQUIRED_DATE
                  FROM ORDER_ITEM i
                  LEFT JOIN XXD_LINE_EXT e ON e.ORDER_ID = i.ORDER_ID AND e.ITEM_SEQ = i.ORDER_ITEM_SEQ_ID
                 WHERE i.ORDER_ID = ? AND i.PRODUCT_ID IS NOT NULL
                 ORDER BY i.ORDER_ITEM_SEQ_ID""";
        return db.query(sql, rs -> {
            BigDecimal q = rs.getBigDecimal("QUANTITY");
            LineExt ext = new LineExt(releaseText(rs.getString("RELEASE_FLAG")), nz(rs.getString("PRIORITY")), nz(rs.getString("WEEK_NO")),
                    nz(rs.getString("CARRIER")), nz(rs.getString("TRANSPORT_TYPE")), nz(rs.getString("LOADING_PLACE")));
            return new OrderLine(rs.getString("ORDER_ITEM_SEQ_ID"), rs.getString("PRODUCT_ID"), rs.getString("ITEM_DESCRIPTION"),
                    "ks", q == null ? 0 : q.intValue(), rs.getBigDecimal("UNIT_PRICE"), Db.date(rs, "REQUIRED_DATE"), ext);
        }, orderId.trim());
    }

    private static String nz(String s) { return s == null ? "" : s; }

    public List<String[]> warehouses() {
        return db.query("SELECT FACILITY_ID, FACILITY_NAME FROM FACILITY WHERE FACILITY_TYPE_ID = 'WAREHOUSE' ORDER BY FACILITY_NAME",
                rs -> new String[]{rs.getString(1), rs.getString(2)});
    }

    /** Saves the screen: warehouse (ship group) and per line the required date + DFF values. One transaction. */
    public void saveOrder(String orderId, String facilityId, Map<String, LineExt> ext, Map<String, LocalDate> required) {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        db.tx(c -> {
            if (facilityId != null && !facilityId.isBlank()) {
                Db.exec(c, "UPDATE ORDER_ITEM_SHIP_GROUP SET FACILITY_ID = ?, LAST_UPDATED_STAMP = ?, LAST_UPDATED_TX_STAMP = ? WHERE ORDER_ID = ?",
                        facilityId, now, now, orderId);
            }
            for (String seq : ext.keySet()) {
                LineExt e = ext.get(seq);
                LocalDate req = required.get(seq);
                int n = Db.exec(c, """
                        UPDATE XXD_LINE_EXT SET RELEASE_FLAG = ?, PRIORITY = ?, WEEK_NO = ?, CARRIER = ?, TRANSPORT_TYPE = ?,
                               LOADING_PLACE = ?, REQUIRED_DATE = ? WHERE ORDER_ID = ? AND ITEM_SEQ = ?""",
                        flag(e.release()), e.priority(), e.week(), e.carrier(), e.transport(), e.loading(), req, orderId, seq);
                if (n == 0) {
                    Db.exec(c, """
                            INSERT INTO XXD_LINE_EXT (ORDER_ID, ITEM_SEQ, RELEASE_FLAG, PRIORITY, WEEK_NO, CARRIER, TRANSPORT_TYPE, LOADING_PLACE, REQUIRED_DATE)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                            orderId, seq, flag(e.release()), e.priority(), e.week(), e.carrier(), e.transport(), e.loading(), req);
                }
            }
        });
    }

    private static String flag(String release) {
        return "Áno".equals(release) ? "Y" : "Nie".equals(release) ? "N" : null;
    }

    public static String releaseText(String flag) {
        return "Y".equals(flag) ? "Áno" : "N".equals(flag) ? "Nie" : "";
    }

    public List<CertRec> certs(String orderId, String seq) {
        return db.query("SELECT * FROM XXD_CERT_REC WHERE ORDER_ID = ? AND ITEM_SEQ = ? ORDER BY CREATED",
                rs -> new CertRec(rs.getString("REC_ID"), rs.getString("SCHEME"), rs.getString("CERT_NO"), rs.getInt("HARVEST_YEAR"),
                        rs.getString("REGION"), rs.getString("TRANSPORT_TYPE"), rs.getInt("DISTANCE_KM")), orderId, seq);
    }

    public String addCert(String orderId, String seq, String scheme, String certNo, int year, String region, String transport, int km) {
        if (scheme == null || scheme.isBlank() || certNo == null || certNo.isBlank())
            throw new BusinessException("Certifikačná línia a číslo certifikátu sú povinné.");
        String id = "C" + System.currentTimeMillis() % 100000000L;
        db.update("INSERT INTO XXD_CERT_REC VALUES (?,?,?,?,?,?,?,?,?,?)", id, orderId, seq, scheme, certNo, year, region, transport, km,
                new Timestamp(System.currentTimeMillis()));
        return id;
    }

    /**
     * "Schváliť". Rule that spans two systems: a line released to logistics needs a certification record
     * from the web module first, otherwise approval is refused (FRM-40735).
     */
    public void approve(String orderId, String user) {
        OrderHeader h = findOrder(orderId).orElseThrow(() -> new BusinessException("FRM-40350: Objednávka neexistuje."));
        if (!"ORDER_CREATED".equals(h.statusId()))
            throw new BusinessException("FRM-40735: Schváliť možno len objednávku v stave Vytvorená.");
        for (OrderLine l : lines(orderId)) {
            if ("Y".equals(flagOf(l.ext().release())) && certs(orderId, l.seq()).isEmpty())
                throw new BusinessException("FRM-40735: Riadok " + l.seq() + " ide do logistiky, ale nemá záznam o certifikácii. Doplňte ho v module Certifikácie.");
        }
        List<OrderLine> all = lines(orderId); // read before the transaction (a second connection would wait for our row locks)
        Timestamp now = new Timestamp(System.currentTimeMillis());
        db.tx(c -> {
            Db.exec(c, "UPDATE ORDER_HEADER SET STATUS_ID = 'ORDER_APPROVED', LAST_UPDATED_STAMP = ?, LAST_UPDATED_TX_STAMP = ? WHERE ORDER_ID = ?", now, now, orderId);
            Db.exec(c, "UPDATE ORDER_ITEM SET STATUS_ID = 'ITEM_APPROVED', LAST_UPDATED_STAMP = ?, LAST_UPDATED_TX_STAMP = ? WHERE ORDER_ID = ?", now, now, orderId);
            insertStatus(c, orderId, null, "ORDER_APPROVED", user, now);
            for (OrderLine l : all) insertStatus(c, orderId, l.seq(), "ITEM_APPROVED", user, now);
        });
    }

    private static String flagOf(String release) { return flag(release); }

    private static int statusSeq = 0;

    private static synchronized void insertStatus(Connection c, String orderId, String seq, String status, String user, Timestamp now) throws SQLException {
        String id = "D" + (System.currentTimeMillis() % 1_000_000_000L) + (statusSeq++ % 100);
        Db.exec(c, """
                INSERT INTO ORDER_STATUS (ORDER_STATUS_ID, STATUS_ID, ORDER_ID, ORDER_ITEM_SEQ_ID, STATUS_DATETIME, STATUS_USER_LOGIN,
                       LAST_UPDATED_STAMP, LAST_UPDATED_TX_STAMP, CREATED_STAMP, CREATED_TX_STAMP)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""", id, status, orderId, seq, now, user, now, now, now, now);
    }

    /** Internal order note, visible in the OFBiz back-office under Notes. */
    public static void addInternalNote(Connection c, String orderId, String name, String text, String user, Timestamp now) throws SQLException {
        String noteId = "DSK" + System.currentTimeMillis() + (statusSeq++ % 100);
        Db.exec(c, """
                INSERT INTO NOTE_DATA (NOTE_ID, NOTE_NAME, NOTE_INFO, NOTE_DATE_TIME, NOTE_PARTY,
                       LAST_UPDATED_STAMP, LAST_UPDATED_TX_STAMP, CREATED_STAMP, CREATED_TX_STAMP) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                noteId, name, text, now, user, now, now, now, now);
        Db.exec(c, """
                INSERT INTO ORDER_HEADER_NOTE (ORDER_ID, NOTE_ID, INTERNAL_NOTE, LAST_UPDATED_STAMP, LAST_UPDATED_TX_STAMP, CREATED_STAMP, CREATED_TX_STAMP)
                VALUES (?, ?, 'Y', ?, ?, ?, ?)""", orderId, noteId, now, now, now, now);
    }
}
