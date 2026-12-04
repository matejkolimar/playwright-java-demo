package sk.demo.ui.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-test bag for data that one step produces and a later step (often in another app) needs,
 * e.g. the order number created in the e-shop and verified in the back-office.
 */
public class ScenarioContext {
    public enum Key { ORDER_ID, CUSTOMER, OWNER, PLAN_ID, SLOT_DATE, SLOT_TIME, REQUIRED_DATE, CARRIER }

    private final Map<Key, Object> values = new HashMap<>();

    public void put(Key key, Object value) { values.put(key, value); }

    public <T> T get(Key key, Class<T> type) {
        Object v = values.get(key);
        if (v == null) throw new IllegalStateException("ScenarioContext has no value for " + key + " (did the previous step run?)");
        return type.cast(v);
    }
}
