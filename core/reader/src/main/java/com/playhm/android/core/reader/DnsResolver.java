package com.playhm.android.core.reader;

import androidx.annotation.NonNull;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;

@FunctionalInterface
public interface DnsResolver {
    DnsResolver SYSTEM = host -> Arrays.asList(InetAddress.getAllByName(host));

    @NonNull
    List<InetAddress> resolveAll(@NonNull String hostname) throws UnknownHostException;
}
