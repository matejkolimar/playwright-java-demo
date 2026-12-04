package sk.demo.desktop;

import java.time.LocalDate;

/** One row of the ORDER block: what the screen shows after a query. */
public record OrderRecord(String orderId, String customer, String statusId, String statusDescription,
                          LocalDate estimatedDeliveryDate, String facilityId) {
}
