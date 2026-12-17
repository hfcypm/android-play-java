package com.playhm.android.core.common.url;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.net.InetAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class UrlPolicy {
    public static final int MAX_URL_LENGTH = 2048;

    public static final List<String> DEFAULT_READER_ALLOWED_HOSTS = Collections.unmodifiableList(Arrays.asList(
        "wanandroid.com",
        "weixin.qq.com", "jianshu.com", "csdn.net", "zhihu.com", "juejin.cn", "juejin.im",
        "cnblogs.com", "segmentfault.com", "51cto.com", "imooc.com", "jb51.net", "oschina.net",
        "infoq.cn", "ithome.com", "sspai.com", "36kr.com", "qq.com", "163.com", "sina.com.cn",
        "sohu.com", "baidu.com", "aliyun.com", "tencent.com", "huawei.com", "xiaomi.com",
        "oppo.com", "vivo.com.cn", "meizu.com", "hencoder.com", "gityuan.com", "v2ex.com",
        "coolshell.cn", "ruanyifeng.com", "zhangxinxu.com", "yuque.com",
        "android.com", "googleblog.com", "google.cn", "google.dev", "google.com",
        "kotlinlang.org", "jetbrains.com", "github.com", "github.io", "gitlab.com", "gitee.com",
        "apache.org", "microsoft.com", "mozilla.org", "web.dev", "react.dev", "nextjs.org",
        "nodejs.org", "nodejs.cn", "reactnative.cn", "flutter.cn", "dart.cn", "go.dev",
        "rust-lang.org", "python.org",
        "medium.com", "dev.to", "hackernoon.com", "substack.com", "hashnode.com",
        "stackoverflow.com", "freecodecamp.org", "smashingmagazine.com", "css-tricks.com",
        "overreacted.io", "proandroiddev.com", "androidauthority.com", "xda-developers.com",
        "9to5google.com", "infoq.com", "dzone.com", "baeldung.com", "towardsdatascience.com",
        "aws.amazon.com", "cloud.google.com", "azure.microsoft.com", "cloudflare.com",
        "vercel.com", "netlify.com", "techcrunch.com", "arstechnica.com", "theverge.com", "wired.com"
    ));

    private static final Set<String> BLOCKED_HOSTS = Set.of(
        "localhost", "metadata", "instance-data", "broadcasthost"
    );

    private static final List<String> BLOCKED_HOST_SUFFIXES = List.of(
        ".localhost", ".local", ".localdomain", ".internal", ".intranet",
        ".corp", ".private", ".lan", ".home.arpa"
    );

    private static final Pattern IPV4_REGEX = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");
    private static final Pattern MAPPED_IPV4_REGEX = Pattern.compile("(\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3})$");
    private static final Pattern FE80_REGEX = Pattern.compile("^fe[89ab]");

    private UrlPolicy() { }

    public static boolean isIpv4(@NonNull String host) {
        Matcher m = IPV4_REGEX.matcher(host);
        if (!m.matches()) return false;
        for (int i = 1; i <= 4; i++) {
            if (Integer.parseInt(m.group(i)) > 255) return false;
        }
        return true;
    }

    public static boolean isIpv6(@NonNull String host) { return host.indexOf(':') >= 0; }

    public static boolean isPrivateIpv4(@NonNull String ip) {
        Matcher m = IPV4_REGEX.matcher(ip);
        if (!m.matches()) return true;
        int a = Integer.parseInt(m.group(1));
        int b = Integer.parseInt(m.group(2));
        int c = Integer.parseInt(m.group(3));
        int d = Integer.parseInt(m.group(4));
        if (a > 255 || b > 255 || c > 255 || d > 255) return true;
        if (a == 0 || a == 10 || a == 127) return true;
        if (a == 169 && b == 254) return true;
        if (a == 172 && b >= 16 && b <= 31) return true;
        if (a == 192 && b == 168) return true;
        if (a == 192 && b == 0 && (c == 0 || c == 2)) return true;
        if (a == 198 && (b == 18 || b == 19)) return true;
        if (a == 198 && b == 51 && c == 100) return true;
        if (a == 203 && b == 0 && c == 113) return true;
        if (a == 100 && b >= 64 && b <= 127) return true;
        return a >= 224;
    }

    public static boolean isPrivateIpv6(@NonNull String ip) {
        String host = stripBrackets(ip.toLowerCase(Locale.ROOT));
        int pct = host.indexOf('%');
        if (pct >= 0) host = host.substring(0, pct);
        if (host.equals("::1") || host.equals("::")
            || host.equals("0:0:0:0:0:0:0:1") || host.equals("0:0:0:0:0:0:0:0")) return true;
        Matcher mapped = MAPPED_IPV4_REGEX.matcher(host);
        if (mapped.find()) return isPrivateIpv4(mapped.group(1));
        int colon = host.indexOf(':');
        String first = colon >= 0 ? host.substring(0, colon) : host;
        if (first.startsWith("fc") || first.startsWith("fd")) return true;
        if (FE80_REGEX.matcher(first).find()) return true;
        if (first.startsWith("ff")) return true;
        if (host.startsWith("2001:db8:") || host.startsWith("2001:0db8:")) return true;
        return host.startsWith("64:ff9b:");
    }

    public static boolean isPrivateAddress(@NonNull String ip) {
        return isIpv6(ip) ? isPrivateIpv6(ip) : isPrivateIpv4(ip);
    }

    public static boolean isPrivateInetAddress(@NonNull InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress()
            || address.isLinkLocalAddress() || address.isSiteLocalAddress()
            || address.isMulticastAddress()) return true;
        String hostAddress = address.getHostAddress();
        return hostAddress == null || isPrivateAddress(hostAddress);
    }

    public static boolean isBlockedHostname(@NonNull String hostname) {
        String host = trimEndDot(stripBrackets(hostname.toLowerCase(Locale.ROOT)));
        if (host.isEmpty() || BLOCKED_HOSTS.contains(host)) return true;
        for (String suffix : BLOCKED_HOST_SUFFIXES) {
            if (host.endsWith(suffix)) return true;
        }
        return (isIpv4(host) || isIpv6(host)) && isPrivateAddress(host);
    }

    @Nullable
    public static URI parseExternalUrl(@NonNull String raw) {
        if (raw.isEmpty() || raw.length() > MAX_URL_LENGTH) return null;
        try {
            URI uri = new URI(raw.trim());
            String scheme = uri.getScheme();
            if (scheme == null) return null;
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!scheme.equals("http") && !scheme.equals("https")) return null;
            String userInfo = uri.getRawUserInfo();
            if (userInfo != null && !userInfo.isEmpty()) return null;
            String host = uri.getHost();
            if (host == null || isBlockedHostname(host)) return null;
            return uri;
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    public static String normalizeHttpLink(@Nullable String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_URL_LENGTH) return null;
        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null) return null;
            scheme = scheme.toLowerCase(Locale.ROOT);
            String host = uri.getHost();
            return ((scheme.equals("http") || scheme.equals("https")) && host != null && !host.isBlank())
                ? uri.toASCIIString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    @NonNull
    public static String linkHostname(@NonNull String link) {
        try {
            String host = new URI(link.trim()).getHost();
            return host == null ? "" : stripBrackets(host);
        } catch (Exception e) {
            return "";
        }
    }

    @NonNull
    public static List<String> parseHostAllowlist(@NonNull String csv) {
        List<String> out = new ArrayList<>();
        for (String part : csv.split(",")) {
            String cleaned = part.trim().toLowerCase(Locale.ROOT);
            while (cleaned.startsWith(".")) cleaned = cleaned.substring(1);
            cleaned = trimEndDot(cleaned);
            if (!cleaned.isEmpty()) out.add(cleaned);
        }
        return out;
    }

    public static boolean isReaderHostAllowed(@NonNull String hostname) {
        return isReaderHostAllowed(hostname, DEFAULT_READER_ALLOWED_HOSTS);
    }

    public static boolean isReaderHostAllowed(@NonNull String hostname, @NonNull List<String> allowlist) {
        String host = trimEndDot(hostname.toLowerCase(Locale.ROOT));
        for (String entry : allowlist) {
            if (host.equals(entry) || host.endsWith("." + entry)) return true;
        }
        return false;
    }

    private static String stripBrackets(String s) {
        if (s.startsWith("[")) s = s.substring(1);
        if (s.endsWith("]")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private static String trimEndDot(String s) {
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == '.') end--;
        return s.substring(0, end);
    }
}
