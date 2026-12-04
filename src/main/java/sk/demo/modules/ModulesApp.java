package sk.demo.modules;

import com.sun.net.httpserver.HttpServer;
import sk.demo.shared.Db;
import sk.demo.shared.LogisticsDao;
import sk.demo.shared.OrderDao;

import java.io.IOException;
import java.net.InetSocketAddress;

/**
 * Two small web modules in one process (JDK built-in HTTP server, no framework), standing in for the custom
 * Java/Spring modules of the real project. They read and write the same database as OFBiz and the desktop app.
 *   /cert/doklady      certification records for order lines
 *   /plan/dodavky      planned deliveries, /plan/harmonogram time-slot schedule
 * Run: ./mvnw -q compile exec:java -Dexec.mainClass=sk.demo.modules.ModulesApp
 */
public class ModulesApp {
    public static final int DEFAULT_PORT = 8090;

    public static HttpServer start(int port, Db db) throws IOException {
        db.ensureSchema();
        OrderDao orders = new OrderDao(db);
        LogisticsDao logistics = new LogisticsDao(db);
        CertPages cert = new CertPages(orders);
        PlanPages plan = new PlanPages(logistics);
        HttpServer s = HttpServer.create(new InetSocketAddress("localhost", port), 0);
        route(s, "/", ex -> Html.redirect(ex, "/cert/doklady"));
        route(s, "/cert/doklady", cert::documents);
        route(s, "/cert/novy", cert::newRecord);
        route(s, "/cert/uloz", cert::save);
        route(s, "/cert/stub", cert::stub);
        route(s, "/plan/dodavky", plan::planned);
        route(s, "/plan/harmonogram", plan::schedule);
        route(s, "/plan/priradit", plan::assign);
        route(s, "/plan/detail", plan::detail);
        route(s, "/plan/stub", plan::stub);
        s.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4));
        s.start();
        return s;
    }

    private interface Handler { void handle(com.sun.net.httpserver.HttpExchange ex) throws IOException; }

    private static void route(HttpServer s, String path, Handler h) {
        s.createContext(path, ex -> {
            try {
                h.handle(ex);
            } catch (RuntimeException e) {
                e.printStackTrace();
                Html.send(ex, 500, Html.page("Chyba", java.util.List.of(), "<div class=\"err\">Chyba: " + Html.esc(e.getMessage()) + "</div>"));
            }
        });
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(Db.setting("modules.port", String.valueOf(DEFAULT_PORT)));
        start(port, Db.fromSettings());
        System.out.println("Moduly bežia na http://localhost:" + port + "/cert/doklady a /plan/dodavky (Ctrl+C na ukončenie)");
    }
}
