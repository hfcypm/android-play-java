package com.playhm.android.core.common.url;

import static org.junit.Assert.*;
import java.net.InetAddress;
import org.junit.Test;

public class UrlPolicyTest {
    @Test
    public void parseExternalUrlAllowsHttpAndHttpsAndRejectsDangerousSchemes() {
        assertNotNull(UrlPolicy.parseExternalUrl("https://www.wanandroid.com/blog/show/2"));
        assertNotNull(UrlPolicy.parseExternalUrl("http://juejin.cn/post/123"));
        assertNull(UrlPolicy.parseExternalUrl(""));
        assertNull(UrlPolicy.parseExternalUrl("javascript:alert(1)"));
        assertNull(UrlPolicy.parseExternalUrl("file:///etc/passwd"));
        assertNull(UrlPolicy.parseExternalUrl("data:text/html,<h1>x</h1>"));
        assertNull(UrlPolicy.parseExternalUrl("https://user:pass@wanandroid.com/"));
    }

    @Test
    public void isReaderHostAllowedMatchesExactDomainAndSubdomainsOnly() {
        assertTrue(UrlPolicy.isReaderHostAllowed("wanandroid.com"));
        assertTrue(UrlPolicy.isReaderHostAllowed("www.wanandroid.com"));
        assertTrue(UrlPolicy.isReaderHostAllowed("mp.weixin.qq.com"));
        assertTrue(UrlPolicy.isReaderHostAllowed("blog.csdn.net"));
        assertFalse(UrlPolicy.isReaderHostAllowed("evil-wanandroid.com"));
        assertFalse(UrlPolicy.isReaderHostAllowed("localhost"));
        assertFalse(UrlPolicy.isReaderHostAllowed("127.0.0.1"));
    }

    @Test
    public void isPrivateInetAddressBlocksLoopbackPrivateLinkLocalCgnatAndIpv6Ula() throws Exception {
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("127.0.0.1")));
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("10.0.0.8")));
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("172.16.5.4")));
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("192.168.1.1")));
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("169.254.169.254")));
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("100.64.0.1")));
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("::1")));
        assertTrue(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("fc00::1")));
        assertFalse(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("8.8.8.8")));
        assertFalse(UrlPolicy.isPrivateInetAddress(InetAddress.getByName("1.1.1.1")));
    }

    @Test
    public void linkHostnameReturnsNormalizedHost() {
        assertEquals("www.wanandroid.com", UrlPolicy.linkHostname("https://www.wanandroid.com/index"));
    }
}
