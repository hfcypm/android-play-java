package com.playhm.android.core.network.cookie;

import static org.junit.Assert.*;
import com.playhm.android.core.network.mapper.WanHtmlTextCleaner;
import java.util.List;
import org.junit.Test;

public class WanCookieAndMapperTest {
    @Test
    public void mergeCookiesPreservesUpdatesAndDeletesEmptyValues() {
        String initial = WanCookieMerger.mergeCookies(null, List.of(
            "loginUserName=playhm; Path=/; HttpOnly",
            "token_pass=secret123; Path=/; Secure"
        ));
        assertNotNull(initial);
        assertTrue(initial.contains("loginUserName=playhm"));
        assertTrue(initial.contains("token_pass=secret123"));

        String updated = WanCookieMerger.mergeCookies(initial, List.of("token_pass=rotated456; Path=/"));
        assertNotNull(updated);
        assertTrue(updated.contains("loginUserName=playhm"));
        assertTrue(updated.contains("token_pass=rotated456"));

        String afterDelete = WanCookieMerger.mergeCookies(updated, List.of("token_pass=; Path=/"));
        assertEquals("loginUserName=playhm", afterDelete);

        WanCookieMerger.SessionUpdate finalUpdate = WanCookieMerger.resolveSessionUpdate(
            afterDelete, List.of("loginUserName=\"\"; Path=/")
        );
        assertEquals(WanCookieMerger.SessionUpdate.Clear.INSTANCE, finalUpdate);
        assertNull(WanCookieMerger.mergeCookies(afterDelete, List.of("loginUserName=; Path=/")));
    }

    @Test
    public void wanHtmlTextCleanerStripsHighlightTagsAndDecodesEntities() {
        assertEquals("Java & Android — 实战!",
            WanHtmlTextCleaner.clean("<em class='highlight'>Java</em> &amp; Android &mdash; 实战&#33;"));
    }
}
