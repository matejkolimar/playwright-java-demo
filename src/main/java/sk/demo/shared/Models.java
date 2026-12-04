package sk.demo.shared;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Plain data holders shared by the desktop app and the web modules. */
public final class Models {
    private Models() {}

    public record OrderHeader(String orderId, String customer, String statusId, String status, LocalDate orderDate,
                              BigDecimal total, String currency, String facilityId, String facilityName) {}

    public record OrderLine(String seq, String productId, String description, String uom, int qty, BigDecimal price,
                            LocalDate requiredDate, LineExt ext) {}

    public record LineExt(String release, String priority, String week, String carrier, String transport, String loading) {
        public static LineExt empty() { return new LineExt("", "", "", "", "", ""); }
    }

    public record CertRec(String recId, String scheme, String certNo, int harvestYear, String region, String transport, int distance) {}

    public record Request(int id, String program, String params, String phase, String status) {}

    public record Planned(String planId, String orderId, String itemSeq, String productName, String customer,
                          LocalDate deliveryDate, int qty, String transport, String carrier, String loading,
                          String state, LocalDate slotDate, String slotTime) {}
}
