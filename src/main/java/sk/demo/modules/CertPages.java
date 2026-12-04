package sk.demo.modules;

import com.sun.net.httpserver.HttpExchange;
import sk.demo.modules.Html.Tab;
import sk.demo.shared.Models.*;
import sk.demo.shared.OrderDao;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static sk.demo.modules.Html.esc;

/** Web module "Certifikácie": certification records for order lines (a stand-in for a custom sustainability module). */
class CertPages {
    private static final String TITLE = "Certifikácie dodávok";
    private final OrderDao orders;

    CertPages(OrderDao orders) { this.orders = orders; }

    private static List<Tab> tabs(String active) {
        return List.of(new Tab("Aktuálne transakcie", "/cert/stub", "stub".equals(active)),
                new Tab("Doklady", "/cert/doklady", "doklady".equals(active)),
                new Tab("Aktuálne zostatky", "/cert/stub", false),
                new Tab("Nastavenia", "/cert/stub", false));
    }

    void stub(HttpExchange ex) throws IOException {
        Html.send(ex, 200, Html.page(TITLE, tabs("stub"), "<h2>Nie je k dispozícii</h2><p>Táto záložka nie je súčasťou ukážky.</p>"));
    }

    void documents(HttpExchange ex) throws IOException {
        Map<String, String> p = Html.params(ex);
        String order = p.getOrDefault("order", "").trim();
        StringBuilder b = new StringBuilder("<h2>Doklady</h2>");
        if ("saved".equals(p.get("msg")))
            b.append("<div class=\"ok\" data-testid=\"message\">Všetky zmeny v dokladoch boli úspešne uložené</div>");
        b.append("""
                <form method="get" action="/cert/doklady" data-testid="search-form">
                <div class="row"><label for="order">Číslo objednávky</label><input id="order" name="order" value="%s">
                <button id="search" type="submit">Vykonať</button></div></form>""".formatted(esc(order)));
        if (!order.isEmpty()) {
            Optional<OrderHeader> h = orders.findOrder(order);
            if (h.isEmpty()) {
                b.append("<div class=\"err\" data-testid=\"not-found\">Doklad ").append(esc(order)).append(" sa nenašiel.</div>");
            } else {
                List<OrderLine> lines = orders.lines(order);
                String line = p.getOrDefault("line", lines.isEmpty() ? "" : lines.get(0).seq());
                OrderHeader o = h.get();
                b.append("<table data-testid=\"doc-header\"><tr><th>Odberateľ</th><th>Číslo objednávky</th><th>Stav</th><th>Dátum</th><th>Celkom</th></tr><tr>")
                        .append("<td>").append(esc(o.customer())).append("</td><td id=\"doc-order\">").append(esc(o.orderId()))
                        .append("</td><td id=\"doc-status\">").append(esc(o.status())).append("</td><td>").append(Html.date(o.orderDate()))
                        .append("</td><td>").append(o.total()).append(" ").append(esc(o.currency())).append("</td></tr></table>");
                b.append("<form method=\"get\" action=\"/cert/doklady\"><input type=\"hidden\" name=\"order\" value=\"").append(esc(order))
                        .append("\"><div class=\"row\"><label for=\"line\">Riadok položky</label><select id=\"line\" name=\"line\">");
                for (OrderLine l : lines) {
                    b.append("<option value=\"").append(esc(l.seq())).append("\"").append(l.seq().equals(line) ? " selected" : "").append(">")
                            .append(esc(l.seq() + " - " + l.description() + " (" + l.productId() + ")")).append("</option>");
                }
                b.append("</select> <button id=\"show-line\" type=\"submit\">Vykonať</button></div></form>");
                b.append("<h2>Záznamy o certifikácii</h2><a class=\"btn\" id=\"new-record\" href=\"/cert/novy?order=").append(Html.url(order))
                        .append("&line=").append(Html.url(line)).append("\">Nový záznam</a>");
                b.append("<table id=\"records\"><thead><tr><th>ID záznamu</th><th>Certifikačná línia</th><th>Číslo certifikátu</th><th>Rok zberu</th><th>Región</th><th>Typ prepravy</th><th>Vzdialenosť [km]</th></tr></thead><tbody>");
                List<CertRec> recs = orders.certs(order, line);
                if (recs.isEmpty()) b.append("<tr><td colspan=\"7\">Nenašli sa žiadne výsledky.</td></tr>");
                for (CertRec r : recs) {
                    b.append("<tr><td>").append(esc(r.recId())).append("</td><td>").append(esc(r.scheme())).append("</td><td>")
                            .append(esc(r.certNo())).append("</td><td>").append(r.harvestYear()).append("</td><td>").append(esc(r.region()))
                            .append("</td><td>").append(esc(r.transport())).append("</td><td>").append(r.distance()).append("</td></tr>");
                }
                b.append("</tbody></table>");
            }
        }
        Html.send(ex, 200, Html.page(TITLE, tabs("doklady"), b.toString()));
    }

    void newRecord(HttpExchange ex) throws IOException {
        Map<String, String> p = Html.params(ex);
        form(ex, p, null);
    }

    private void form(HttpExchange ex, Map<String, String> p, String error) throws IOException {
        String order = p.getOrDefault("order", ""), line = p.getOrDefault("line", "1");
        StringBuilder b = new StringBuilder("<h2>Nový záznam o certifikácii</h2>");
        if (error != null) b.append("<div class=\"err\" data-testid=\"error\">").append(esc(error)).append("</div>");
        b.append("<form method=\"post\" action=\"/cert/uloz\" data-testid=\"cert-form\"><input type=\"hidden\" name=\"order\" value=\"").append(esc(order))
                .append("\"><input type=\"hidden\" name=\"line\" value=\"").append(esc(line)).append("\">")
                .append("<div class=\"row\"><label for=\"scheme\">Certifikačná línia</label><select id=\"scheme\" name=\"scheme\"><option value=\"\"></option><option>ISCC EU</option><option>REDcert</option><option>Bez certifikátu</option></select></div>")
                .append("<div class=\"row\"><label for=\"cert_no\">Číslo certifikátu</label><input id=\"cert_no\" name=\"cert_no\" value=\"").append(esc(p.getOrDefault("cert_no", ""))).append("\"></div>")
                .append("<div class=\"row\"><label for=\"year\">Rok zberu</label><input id=\"year\" name=\"year\" value=\"").append(LocalDate.now().getYear() - 1).append("\"></div>")
                .append("<div class=\"row\"><label for=\"region\">Krajina a región</label><input id=\"region\" name=\"region\" value=\"").append(esc(p.getOrDefault("region", ""))).append("\"></div>")
                .append("<div class=\"row\"><label for=\"transport\">Typ prepravy</label><select id=\"transport\" name=\"transport\"><option value=\"GND\">GND – cestná</option><option value=\"RAIL\">RAIL – železničná</option></select></div>")
                .append("<div class=\"row\"><label for=\"distance\">Vzdialenosť [km]</label><input id=\"distance\" name=\"distance\" value=\"").append(esc(p.getOrDefault("distance", "200"))).append("\"></div>")
                .append("<div class=\"row\"><label></label><button id=\"save\" type=\"submit\">Uložiť</button> <a class=\"btn\" id=\"cancel\" href=\"/cert/doklady?order=")
                .append(Html.url(order)).append("&line=").append(Html.url(line)).append("\">Zrušiť</a></div></form>");
        Html.send(ex, error == null ? 200 : 422, Html.page(TITLE, tabs("doklady"), b.toString()));
    }

    void save(HttpExchange ex) throws IOException {
        Map<String, String> p = Html.params(ex);
        try {
            orders.addCert(p.get("order"), p.get("line"), p.get("scheme"), p.get("cert_no"), Integer.parseInt(p.getOrDefault("year", "0").trim()),
                    p.get("region"), p.get("transport"), Integer.parseInt(p.getOrDefault("distance", "0").trim()));
        } catch (OrderDao.BusinessException | NumberFormatException e) {
            form(ex, p, e instanceof NumberFormatException ? "Rok zberu a vzdialenosť musia byť čísla." : e.getMessage());
            return;
        }
        Html.redirect(ex, "/cert/doklady?order=" + Html.url(p.get("order")) + "&line=" + Html.url(p.get("line")) + "&msg=saved");
    }
}
