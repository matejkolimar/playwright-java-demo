package sk.demo.modules;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Minimal HTML helpers: layout in the style of a corporate Java/Spring module (dark header, tabs, white card). */
final class Html {
    private Html() {}

    static final DateTimeFormatter SK_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    record Tab(String label, String href, boolean active) {}

    static String esc(Object o) {
        if (o == null) return "";
        return o.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    static String date(LocalDate d) { return d == null ? "" : d.format(SK_DATE); }

    static String page(String appTitle, List<Tab> tabs, String body) {
        StringBuilder t = new StringBuilder();
        for (Tab tab : tabs) {
            t.append("<a class=\"tab").append(tab.active() ? " active" : "").append("\" href=\"").append(tab.href()).append("\">")
                    .append(esc(tab.label())).append("</a>");
        }
        return """
                <!DOCTYPE html><html lang="sk"><head><meta charset="utf-8"><title>%s</title><style>
                body{margin:0;font:13px Arial,Helvetica,sans-serif;background:#1d3f6e;color:#222}
                header{background:#1d3f6e;color:#fff;padding:12px 18px;display:flex;justify-content:space-between;font-size:15px;font-weight:bold}
                header small{font-weight:normal;font-size:12px}
                main{background:#fff;margin:0 12px 12px;padding:10px 22px 18px;min-height:640px}
                .tabs{border-bottom:1px solid #9fb3cc;margin:0 -22px 18px;padding:6px 22px 0}
                .tab{display:inline-block;padding:7px 12px;margin-right:4px;color:#1d3f6e;text-decoration:none;border:1px solid transparent}
                .tab.active{border:1px solid #9fb3cc;border-bottom:1px solid #fff;margin-bottom:-1px;background:#fff;font-weight:bold}
                h2{font-size:16px;margin:6px 0 14px}
                label{display:inline-block;min-width:150px;text-align:right;margin-right:8px;color:#333}
                input,select{font-size:13px;padding:3px 4px;border:1px solid #8aa0bd;background:#fffbe0;min-width:200px}
                input[type=radio],input[type=checkbox]{min-width:0}
                .row{margin:7px 0}
                button,.btn{background:#1d3f6e;color:#fff;border:0;padding:5px 14px;font-size:13px;cursor:pointer;text-decoration:none;display:inline-block}
                button.free{background:#f5a623;color:#fff;min-width:68px;padding:8px 2px;font-size:11px}
                table{border-collapse:collapse;width:100%%;margin:10px 0}
                th{background:#dfe7f2;text-align:left;padding:5px 7px;border:1px solid #b9c7da;font-size:12px}
                td{padding:5px 7px;border:1px solid #d3dbe8}
                tr.sel td{background:#fff8c4}
                .ok{background:#e6f4e0;border:1px solid #7cb86b;padding:8px 12px;margin:8px 0;font-weight:bold}
                .err{background:#fdeaea;border:1px solid #d9534f;padding:8px 12px;margin:8px 0;font-weight:bold}
                .slots td{text-align:center;padding:2px;width:6.6%%}
                .booked{background:#2e7d32;color:#fff;font-weight:bold;font-size:11px;padding:8px 2px}
                .booked a{color:#fff}
                footer{color:#fff;font-size:11px;padding:0 18px 10px;display:flex;justify-content:space-between}
                </style></head><body>
                <header><span>%s</span><small>Prihlásený ako dispečer</small></header>
                <main><div class="tabs">%s</div>%s</main>
                <footer><span>Copyright © demo, otvorený zdrojový kód (MIT)</span><span>Verzia: demo-1.0 (revision 1)</span></footer>
                </body></html>""".formatted(esc(appTitle), esc(appTitle), t, body);
    }

    static Map<String, String> params(HttpExchange ex) throws IOException {
        Map<String, String> m = new HashMap<>();
        String q = ex.getRequestURI().getRawQuery();
        if (q != null) parse(q, m);
        if ("POST".equals(ex.getRequestMethod())) parse(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8), m);
        return m;
    }

    private static void parse(String s, Map<String, String> m) {
        for (String kv : s.split("&")) {
            if (kv.isEmpty()) continue;
            int i = kv.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? kv : kv.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(kv.substring(i + 1), StandardCharsets.UTF_8);
            m.put(k, v);
        }
    }

    static void send(HttpExchange ex, int code, String html) throws IOException {
        byte[] b = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(code, b.length);
        ex.getResponseBody().write(b);
        ex.close();
    }

    static void redirect(HttpExchange ex, String to) throws IOException {
        ex.getResponseHeaders().set("Location", to);
        ex.sendResponseHeaders(303, -1);
        ex.close();
    }

    static String url(String s) { return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8); }
}
