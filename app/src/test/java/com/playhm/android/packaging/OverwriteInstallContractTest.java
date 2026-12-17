package com.playhm.android.packaging;

import static com.google.common.truth.Truth.assertThat;
import com.playhm.android.BuildConfig;
import java.io.*;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import org.junit.Test;

public class OverwriteInstallContractTest {
    @Test public void applicationIdStable() {
        assertThat(BuildConfig.APPLICATION_ID).isEqualTo("com.playhm.android");
        assertThat(BuildConfig.APPLICATION_ID.endsWith(".debug")).isFalse();
        assertThat(BuildConfig.VERSION_CODE).isAtLeast(2);
    }
    @Test public void sharedKeystorePresent() throws Exception {
        File f = new File("keystore/playhm-shared-debug.p12");
        if (!f.exists()) f = new File("app/keystore/playhm-shared-debug.p12");
        assertThat(f.exists()).isTrue();
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream is = new FileInputStream(f)) { ks.load(is, "android".toCharArray()); }
        assertThat(ks.containsAlias("androiddebugkey")).isTrue();
        X509Certificate cert = (X509Certificate) ks.getCertificate("androiddebugkey");
        assertThat(cert.getNotAfter().getTime()).isGreaterThan(System.currentTimeMillis() + 10L * 365 * 24 * 3600 * 1000);
    }
}
