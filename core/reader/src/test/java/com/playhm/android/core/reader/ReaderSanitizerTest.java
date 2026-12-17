package com.playhm.android.core.reader;

import static org.junit.Assert.*;
import java.util.List;
import org.junit.Test;

public class ReaderSanitizerTest {
    @Test
    public void extractFromHtmlStripsScriptsAndJavascriptLinks() {
        String body = "Structured concurrency and clean architecture keep large-scale Android apps reliable. ".repeat(5);
        String html = "<html><body><nav>noise</nav><article><h1>Structured Concurrency</h1>"
            + "<script>window.stealCookies()</script><p onclick=\"evil()\">" + body + "</p>"
            + "<p><a href=\"javascript:alert(1)\">Bad</a> and <a href=\"/blog/show/99\">Rel</a></p>"
            + "<pre><code>void fetch() {}</code></pre></article></body></html>";
        List<ReaderNode> nodes = ReaderSanitizer.extractFromHtml(html, "https://www.wanandroid.com/index");
        assertNotNull(nodes);
        String s = nodes.toString();
        assertTrue(s.contains("Structured Concurrency"));
        assertFalse(s.contains("stealCookies"));
        assertFalse(s.contains("javascript:"));
        assertTrue(s.contains("https://www.wanandroid.com/blog/show/99"));
    }

    @Test
    public void extractFromHtmlReturnsNullWhenTooShort() {
        assertNull(ReaderSanitizer.extractFromHtml("<html><body><article><p>Too short.</p></article></body></html>",
            "https://www.wanandroid.com"));
    }
}
