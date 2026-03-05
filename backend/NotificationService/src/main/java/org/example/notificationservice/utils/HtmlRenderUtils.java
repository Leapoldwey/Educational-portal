package org.example.notificationservice.utils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

public class HtmlRenderUtils {
    public static String toPlainTextPreservingLinks(String html) {
        Document doc = Jsoup.parse(html);
        doc.select("a").forEach(a ->
                a.after(" (" + a.attr("href") + ")")
        );
        return doc.text();
    }
}
