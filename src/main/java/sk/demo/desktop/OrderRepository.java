package sk.demo.desktop;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Data access of the desktop screen. Real Oracle Forms talk straight to the DB, so does this stand-in. */
public interface OrderRepository {
    Optional<OrderRecord> findOrder(String orderId);

    /** List of values for the warehouse field: [id, name]. */
    List<String[]> warehouses();

    /** Saves delivery date + warehouse to the ship group and adds an internal order note. Returns the new note id. */
    String saveDispatch(String orderId, LocalDate deliveryDate, String facilityId, String note, String user);
}
