package sk.demo.ui.data;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/** Unique values so tests never collide on a shared server or with a previous run. */
public final class TestData {
    private TestData() {}

    /** e.g. 1204183512a7 = MMddHHmmss + 2 random hex chars. Letters + digits only (safe for usernames). */
    public static String unique() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMddHHmmss"));
        return ts + Integer.toHexString(ThreadLocalRandom.current().nextInt(16, 256));
    }
}
