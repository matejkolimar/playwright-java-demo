package sk.demo.modules;

import com.sun.net.httpserver.HttpExchange;
import sk.demo.modules.Html.Tab;
import sk.demo.shared.LogisticsDao;
import sk.demo.shared.Models.Planned;
import sk.demo.shared.OrderDao;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static sk.demo.modules.Html.esc;

/** Web module "Plánovanie dodávok": planned deliveries and the slot schedule (stand-in for a time-slot management module). */
class PlanPages {
    private static final String TITLE = "Plánovanie dodávok";
    private final LogisticsDao logistics;

    PlanPages(LogisticsDao logistics) { this.logistics = logistics; }

    private static List<Tab> tabs(String active) {
        return List.of(new Tab("Plánované dodávky", "/plan/dodavky", "dodavky".equals(active)),
                new Tab("Harmonogram dodávok", "/plan/harmonogram", "harmonogram".equals(active)),
                new Tab("Prehľad vozidiel", "/plan/stub", false));
    }

    void stub(HttpExchange ex) throws IOException {
        Html.send(ex, 200, Html.page(TITLE, tabs(""), "<h2>Nie je k dispozícii</h2><p>Táto záložka nie je súčasťou ukážky.</p>"));
    }

    private static LocalDate parse(String s, LocalDate def) {
        try {
            return s == null || s.isBlank() ? def : LocalDate.parse(s.trim());
        } catch (RuntimeException e) {
            return def;
        }
    }

    void planned(HttpExchange ex) throws IOException {
        Map<String, String> p = Html.params(ex);
        LocalDate from = parse(p.get("from"), LocalDate.now()), to = parse(p.get("to"), LocalDate.now().plusDays(30));
        String order = p.getOrDefault("order", "").trim();
        StringBuilder b = new StringBuilder("<h2>Prehľad požiadaviek</h2>");
        b.append("""
                <form method="get" action="/plan/dodavky" data-testid="filter">
                <div class="row"><label for="from">Dátum dodávky od *</label><input id="from" name="from" value="%s"> <span>(RRRR-MM-DD)</span></div>
                <div class="row"><label for="to">Dátum dodávky do *</label><input id="to" name="to" value="%s"></div>
                <div class="row"><label for="direction">Smer *</label><select id="direction" name="direction"><option>vykládka</option></select></div>
                <div class="row"><label for="order">Číslo dokladu</label><input id="order" name="order" value="%s"></div>
                <div class="row"><label></label><button id="run" type="submit">Vykonať</button></div></form>""".formatted(from, to, esc(order)));
        List<Planned> rows = logistics.plannedBetween(from, to).stream().filter(r -> order.isEmpty() || r.orderId().contains(order)).toList();
        b.append("<table id=\"planned\"><thead><tr><th>TSM ID</th><th>Zákazník</th><th>Doklad | riadok</th><th>Produkt</th><th>Dátum dodávky</th><th>Typ dopravy</th><th>Množstvo</th><th>Stav</th></tr></thead><tbody>");
        for (Planned r : rows) {
            b.append("<tr data-plan-id=\"").append(esc(r.planId())).append("\"><td><a href=\"/plan/detail?id=").append(esc(r.planId())).append("\">").append(esc(r.planId()))
                    .append("</a></td><td>").append(esc(r.customer())).append("</td><td class=\"doc\">").append(esc(r.orderId())).append(" | ").append(esc(r.itemSeq()))
                    .append("</td><td>").append(esc(r.productName())).append("</td><td>").append(Html.date(r.deliveryDate())).append("</td><td>")
                    .append(esc(r.transport())).append("</td><td>").append(r.qty()).append("</td><td class=\"state\">").append(esc(r.state())).append("</td></tr>");
        }
        b.append("</tbody></table><div data-testid=\"count\">Počet nájdených záznamov: <b>").append(rows.size()).append("</b></div>");
        Html.send(ex, 200, Html.page(TITLE, tabs("dodavky"), b.toString()));
    }

    void schedule(HttpExchange ex) throws IOException {
        Map<String, String> p = Html.params(ex);
        LocalDate day = parse(p.get("date"), LocalDate.now());
        StringBuilder b = new StringBuilder("<h2>Priradenie požiadaviek do časových slotov</h2>");
        if (p.get("msg") != null) b.append("<div class=\"ok\" data-testid=\"message\">").append(esc(p.get("msg"))).append("</div>");
        if (p.get("err") != null) b.append("<div class=\"err\" data-testid=\"error\">").append(esc(p.get("err"))).append("</div>");
        b.append("""
                <form method="get" action="/plan/harmonogram"><div class="row"><label for="date">Dátum</label>
                <input id="date" name="date" value="%s"> <button id="show" type="submit">Vykonať</button></div></form>""".formatted(day));
        List<String[]> slots = logistics.slots(day);
        if (slots.isEmpty()) {
            b.append("<div class=\"err\" data-testid=\"no-slots\">Sloty pre tento deň ešte nie sú vygenerované. Spustite požiadavku „Generuj sloty“ v aplikácii.</div>");
        } else {
            b.append("<form method=\"post\" action=\"/plan/priradit\"><input type=\"hidden\" name=\"date\" value=\"").append(day).append("\">");
            b.append("<table class=\"slots\" id=\"slots\"><tr>");
            for (String[] s : slots) b.append("<th>").append(s[0]).append("</th>");
            b.append("</tr><tr>");
            for (String[] s : slots) {
                if (s[1] == null) {
                    b.append("<td><button class=\"free\" type=\"submit\" name=\"slot\" value=\"").append(s[0]).append("\" data-slot=\"").append(s[0]).append("\">VOĽNÉ</button></td>");
                } else {
                    b.append("<td class=\"booked\" data-slot=\"").append(s[0]).append("\"><a href=\"/plan/detail?id=").append(esc(s[1])).append("\">").append(esc(s[1])).append("</a></td>");
                }
            }
            b.append("</tr></table>");
            b.append("<h2>Nenaplánované požiadavky</h2><table id=\"unscheduled\"><thead><tr><th></th><th>TSM ID</th><th>Doklad | riadok</th><th>Produkt</th><th>Dátum dodávky</th><th>Dopravca</th><th>Stav</th></tr></thead><tbody>");
            for (Planned r : logistics.unscheduled()) {
                b.append("<tr data-plan-id=\"").append(esc(r.planId())).append("\"><td><input type=\"radio\" name=\"plan\" value=\"").append(esc(r.planId()))
                        .append("\" aria-label=\"Vybrať ").append(esc(r.planId())).append("\"></td><td>").append(esc(r.planId())).append("</td><td>")
                        .append(esc(r.orderId())).append(" | ").append(esc(r.itemSeq())).append("</td><td>").append(esc(r.productName())).append("</td><td>")
                        .append(Html.date(r.deliveryDate())).append("</td><td>").append(esc(r.carrier())).append("</td><td>").append(esc(r.state())).append("</td></tr>");
            }
            b.append("</tbody></table></form>");
        }
        Html.send(ex, 200, Html.page(TITLE, tabs("harmonogram"), b.toString()));
    }

    void assign(HttpExchange ex) throws IOException {
        Map<String, String> p = Html.params(ex);
        String day = p.getOrDefault("date", LocalDate.now().toString());
        try {
            if (p.get("plan") == null || p.get("plan").isBlank()) throw new OrderDao.BusinessException("Najprv vyberte požiadavku, ktorú chcete naplánovať.");
            logistics.schedule(p.get("plan"), LocalDate.parse(day), p.get("slot"));
            Html.redirect(ex, "/plan/harmonogram?date=" + day + "&msg=" + Html.url("Požiadavka TSM ID " + p.get("plan") + " bola úspešne naplánovaná"));
        } catch (OrderDao.BusinessException e) {
            Html.redirect(ex, "/plan/harmonogram?date=" + day + "&err=" + Html.url(e.getMessage()));
        }
    }

    void detail(HttpExchange ex) throws IOException {
        Map<String, String> p = Html.params(ex);
        var plan = logistics.plannedById(p.getOrDefault("id", ""));
        StringBuilder b = new StringBuilder("<h2>Detail dodávky</h2>");
        if (plan.isEmpty()) {
            b.append("<div class=\"err\">Požiadavka sa nenašla.</div>");
        } else {
            Planned r = plan.get();
            b.append("<table id=\"detail\">");
            row(b, "TSM ID", r.planId());
            row(b, "Stav", r.state());
            row(b, "Doklad | riadok", r.orderId() + " | " + r.itemSeq());
            row(b, "Zákazník", r.customer());
            row(b, "Produkt", r.productName());
            row(b, "Množstvo", String.valueOf(r.qty()));
            row(b, "Požadovaný dátum", Html.date(r.deliveryDate()));
            row(b, "Slot", r.slotDate() == null ? "" : Html.date(r.slotDate()) + " " + r.slotTime());
            row(b, "Dopravca", r.carrier());
            row(b, "Miesto nakládky", r.loading());
            b.append("</table><button type=\"button\" id=\"print\" onclick=\"window.print()\">Tlačiť</button>");
        }
        Html.send(ex, 200, Html.page(TITLE, tabs(""), b.toString()));
    }

    private static void row(StringBuilder b, String k, String v) {
        b.append("<tr><th style=\"width:200px\">").append(esc(k)).append("</th><td data-field=\"").append(esc(k)).append("\">").append(esc(v)).append("</td></tr>");
    }
}
