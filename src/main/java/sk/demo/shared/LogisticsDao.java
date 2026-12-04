package sk.demo.shared;

import sk.demo.shared.Models.Planned;
import sk.demo.shared.Models.Request;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** "Concurrent requests", planned deliveries and time slots. The request programs are plain Java here. */
public class LogisticsDao {
    public static final String PROG_PLANNED = "DEMO – Generuj plánované dodávky";
    public static final String PROG_SLOTS = "DEMO – Generuj sloty";
    public static final String PROG_STOCK = "DEMO – Denný stav na sklade";
    public static final String PROG_LATE = "DEMO – Upozornenia na meškajúce dodávky";
    public static final List<String> PROGRAMS = List.of(PROG_LATE, PROG_STOCK, PROG_PLANNED, PROG_SLOTS);

    public static final String[] HOURS = {"06:00", "07:00", "08:00", "09:00", "10:00", "11:00", "12:00", "13:00",
            "14:00", "15:00", "16:00", "17:00", "18:00", "19:00", "20:00"};

    private final Db db;
    private final OrderDao orders;

    public LogisticsDao(Db db) {
        this.db = db;
        this.orders = new OrderDao(db);
    }

    // ---- requests ----------------------------------------------------------------------------------------------

    public synchronized int submit(String program, String params) {
        int id = db.query("SELECT COALESCE(MAX(REQUEST_ID), 12270000) + 1 FROM XXD_REQUEST", rs -> rs.getInt(1)).get(0);
        db.update("INSERT INTO XXD_REQUEST (REQUEST_ID, PROGRAM, PARAMS, PHASE, STATUS, SUBMITTED) VALUES (?,?,?,?,?,?)",
                id, program, params, "Čakajúce", "Normálne", new Timestamp(System.currentTimeMillis()));
        return id;
    }

    public List<Request> requests() {
        return db.query("SELECT * FROM XXD_REQUEST ORDER BY REQUEST_ID DESC FETCH FIRST 30 ROWS ONLY",
                rs -> new Request(rs.getInt("REQUEST_ID"), rs.getString("PROGRAM"), rs.getString("PARAMS"), rs.getString("PHASE"), rs.getString("STATUS")));
    }

    public Optional<Request> request(int id) {
        return db.query("SELECT * FROM XXD_REQUEST WHERE REQUEST_ID = ?",
                rs -> new Request(rs.getInt("REQUEST_ID"), rs.getString("PROGRAM"), rs.getString("PARAMS"), rs.getString("PHASE"), rs.getString("STATUS")), id)
                .stream().findFirst();
    }

    /** What the "concurrent manager" does: Čakajúce -> Beží -> Dokončené (or Chyba). Call from a background thread. */
    public void run(int id, long stepMillis) {
        Request r = request(id).orElseThrow();
        try {
            Thread.sleep(stepMillis);
            setPhase(id, "Beží", "Normálne");
            Thread.sleep(stepMillis);
            String[] p = r.params() == null ? new String[0] : r.params().split(";", -1);
            if (PROG_PLANNED.equals(r.program())) generatePlanned(date(p, 0), date(p, 1), p.length > 2 ? p[2] : "");
            else if (PROG_SLOTS.equals(r.program())) generateSlots(date(p, 0), date(p, 1));
            setPhase(id, "Dokončené", "Normálne");
        } catch (Exception e) {
            setPhase(id, "Dokončené", "Chyba");
        }
    }

    private static LocalDate date(String[] p, int i) {
        return i < p.length && !p[i].isBlank() ? LocalDate.parse(p[i].trim()) : null;
    }

    private void setPhase(int id, String phase, String status) {
        db.update("UPDATE XXD_REQUEST SET PHASE = ?, STATUS = ?, FINISHED = ? WHERE REQUEST_ID = ?", phase, status,
                "Dokončené".equals(phase) ? new Timestamp(System.currentTimeMillis()) : null, id);
    }

    // ---- jobs ----------------------------------------------------------------------------------------------------

    /** Every approved order line released to logistics and not planned yet becomes a planned delivery. */
    void generatePlanned(LocalDate from, LocalDate to, String transport) {
        String sql = """
                SELECT e.ORDER_ID, e.ITEM_SEQ, e.REQUIRED_DATE, e.TRANSPORT_TYPE, e.CARRIER, e.LOADING_PLACE,
                       i.PRODUCT_ID, i.ITEM_DESCRIPTION, i.QUANTITY, p.FIRST_NAME, p.LAST_NAME
                  FROM XXD_LINE_EXT e
                  JOIN ORDER_HEADER h ON h.ORDER_ID = e.ORDER_ID AND h.STATUS_ID = 'ORDER_APPROVED'
                  JOIN ORDER_ITEM i ON i.ORDER_ID = e.ORDER_ID AND i.ORDER_ITEM_SEQ_ID = e.ITEM_SEQ
                  LEFT JOIN ORDER_ROLE r ON r.ORDER_ID = e.ORDER_ID AND r.ROLE_TYPE_ID = 'PLACING_CUSTOMER'
                  LEFT JOIN PERSON p ON p.PARTY_ID = r.PARTY_ID
                 WHERE e.RELEASE_FLAG = 'Y' AND e.REQUIRED_DATE IS NOT NULL
                   AND NOT EXISTS (SELECT 1 FROM XXD_PLANNED x WHERE x.ORDER_ID = e.ORDER_ID AND x.ITEM_SEQ = e.ITEM_SEQ)""";
        record Src(String order, String seq, LocalDate req, String transport, String carrier, String loading, String product,
                   String name, int qty, String customer) {}
        List<Src> src = db.query(sql, rs -> new Src(rs.getString(1), rs.getString(2), Db.date(rs, "REQUIRED_DATE"), rs.getString(4),
                rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getBigDecimal(9).intValue(),
                rs.getString("FIRST_NAME") == null ? "" : rs.getString("FIRST_NAME") + " " + rs.getString("LAST_NAME")));
        for (Src s : src) {
            if (from != null && s.req().isBefore(from)) continue;
            if (to != null && s.req().isAfter(to)) continue;
            if (transport != null && !transport.isBlank() && !transport.equals(s.transport())) continue;
            int n = db.query("SELECT COUNT(*) FROM XXD_PLANNED", rs -> rs.getInt(1)).get(0);
            String id = "PD" + String.format("%07d", 1000 + n + (System.currentTimeMillis() % 1000));
            db.update("INSERT INTO XXD_PLANNED (PLAN_ID, ORDER_ID, ITEM_SEQ, PRODUCT_ID, PRODUCT_NAME, CUSTOMER, DELIVERY_DATE, QTY, TRANSPORT_TYPE, CARRIER, LOADING_PLACE, STATE) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, s.order(), s.seq(), s.product(), s.name(), s.customer(), s.req(), s.qty(), s.transport(), s.carrier(), s.loading(), "neplánovaná");
        }
    }

    void generateSlots(LocalDate from, LocalDate to) {
        if (from == null) from = LocalDate.now();
        if (to == null) to = from;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            for (String h : HOURS) {
                int n = db.query("SELECT COUNT(*) FROM XXD_SLOT WHERE SLOT_DATE = ? AND SLOT_TIME = ?", rs -> rs.getInt(1), d, h).get(0);
                if (n == 0) db.update("INSERT INTO XXD_SLOT (SLOT_DATE, SLOT_TIME) VALUES (?, ?)", d, h);
            }
        }
    }

    // ---- planned deliveries and slots (used by the web module) -----------------------------------------------------

    private static Planned planned(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Planned(rs.getString("PLAN_ID"), rs.getString("ORDER_ID"), rs.getString("ITEM_SEQ"), rs.getString("PRODUCT_NAME"),
                rs.getString("CUSTOMER"), Db.date(rs, "DELIVERY_DATE"), rs.getInt("QTY"), rs.getString("TRANSPORT_TYPE"),
                rs.getString("CARRIER"), rs.getString("LOADING_PLACE"), rs.getString("STATE"), Db.date(rs, "SLOT_DATE"), rs.getString("SLOT_TIME"));
    }

    public List<Planned> plannedBetween(LocalDate from, LocalDate to) {
        return db.query("SELECT * FROM XXD_PLANNED WHERE DELIVERY_DATE BETWEEN ? AND ? ORDER BY PLAN_ID", LogisticsDao::planned, from, to);
    }

    public List<Planned> plannedByOrder(String orderId) {
        return db.query("SELECT * FROM XXD_PLANNED WHERE ORDER_ID = ? ORDER BY PLAN_ID", LogisticsDao::planned, orderId);
    }

    public List<Planned> unscheduled() {
        return db.query("SELECT * FROM XXD_PLANNED WHERE STATE = 'neplánovaná' ORDER BY PLAN_ID", LogisticsDao::planned);
    }

    public Optional<Planned> plannedById(String id) {
        return db.query("SELECT * FROM XXD_PLANNED WHERE PLAN_ID = ?", LogisticsDao::planned, id).stream().findFirst();
    }

    /** Slot table of a day: [time, planId or null]. Empty list = slots not generated yet. */
    public List<String[]> slots(LocalDate day) {
        return db.query("SELECT SLOT_TIME, PLAN_ID FROM XXD_SLOT WHERE SLOT_DATE = ? ORDER BY SLOT_TIME",
                rs -> new String[]{rs.getString(1), rs.getString(2)}, day);
    }

    /** Puts a planned delivery into a slot and writes the result back into the OFBiz order (delivery date + internal note). */
    public void schedule(String planId, LocalDate day, String time) {
        Planned p = plannedById(planId).orElseThrow(() -> new OrderDao.BusinessException("Požiadavka " + planId + " neexistuje."));
        if (!"neplánovaná".equals(p.state())) throw new OrderDao.BusinessException("Požiadavka " + planId + " je už naplánovaná.");
        Timestamp now = new Timestamp(System.currentTimeMillis());
        db.tx(c -> {
            int n = Db.exec(c, "UPDATE XXD_SLOT SET PLAN_ID = ? WHERE SLOT_DATE = ? AND SLOT_TIME = ? AND PLAN_ID IS NULL", planId, day, time);
            if (n == 0) throw new OrderDao.BusinessException("Slot " + day + " " + time + " nie je voľný.");
            Db.exec(c, "UPDATE XXD_PLANNED SET STATE = 'naplánovaná', SLOT_DATE = ?, SLOT_TIME = ? WHERE PLAN_ID = ?", day, time, planId);
            Db.exec(c, "UPDATE ORDER_ITEM_SHIP_GROUP SET ESTIMATED_DELIVERY_DATE = ?, LAST_UPDATED_STAMP = ?, LAST_UPDATED_TX_STAMP = ? WHERE ORDER_ID = ?",
                    Timestamp.valueOf(day.atTime(LocalTime.parse(time))), now, now, p.orderId());
            OrderDao.addInternalNote(c, p.orderId(), "Plánovanie dodávok",
                    "Dodávka " + planId + " naplánovaná na " + day + " " + time + (p.carrier() == null || p.carrier().isBlank() ? "" : ", dopravca " + p.carrier()),
                    "admin", now);
        });
    }
}
