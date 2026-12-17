package com.playhm.android.feature.lab;

import androidx.annotation.NonNull;
import java.util.*;

public final class LabToolOrdering {
    private LabToolOrdering() { }
    @NonNull public static List<LabTool> normalize(@NonNull List<String> stored, @NonNull List<LabTool> all) {
        if (stored.isEmpty()) return all;
        Map<String, LabTool> byName = new HashMap<>();
        for (LabTool t : all) byName.put(t.name(), t);
        LinkedHashSet<LabTool> seen = new LinkedHashSet<>(all.size());
        for (String name : stored) { LabTool t = byName.get(name.trim()); if (t != null) seen.add(t); }
        seen.addAll(all);
        return new ArrayList<>(seen);
    }
    @NonNull public static List<String> encode(@NonNull List<LabTool> order) {
        List<String> out = new ArrayList<>(order.size());
        for (LabTool t : order) out.add(t.name());
        return out;
    }
}
