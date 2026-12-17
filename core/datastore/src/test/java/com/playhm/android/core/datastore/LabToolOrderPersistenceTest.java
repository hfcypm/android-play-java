package com.playhm.android.core.datastore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.UserSettings;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class LabToolOrderPersistenceTest {
    @Rule
    public final TemporaryFolder tempFolder = new TemporaryFolder();

    private File storeFile;
    private DefaultPlayHmPreferencesDataSource dataSource;

    @Before
    public void setUp() throws IOException {
        storeFile = new File(tempFolder.newFolder("prefs"), "playhm_preferences.properties");
        reopen();
    }

    private void reopen() {
        dataSource = new DefaultPlayHmPreferencesDataSource(new PropertiesFileSharedPreferences(storeFile));
    }

    @Test
    public void draggedLabOrderSurvivesReopen() {
        List<String> dragged = List.of("NET_TEST", "TODO", "CALCULATOR", "GOALS");
        dataSource.setLabToolOrder(dragged);
        assertEquals(dragged, dataSource.getUserSettings().getValue().labToolOrder);

        reopen();
        assertEquals(dragged, dataSource.getUserSettings().getValue().labToolOrder);
    }

    @Test
    public void defaultOrderIsEmptyAndClearingRestoresDeclarationOrder() {
        assertEquals(Collections.emptyList(), dataSource.getUserSettings().getValue().labToolOrder);
        dataSource.setLabToolOrder(List.of("TODO", "GOALS"));
        assertEquals(List.of("TODO", "GOALS"), dataSource.getUserSettings().getValue().labToolOrder);

        dataSource.setLabToolOrder(Collections.emptyList());
        UserSettings settings = dataSource.getUserSettings().getValue();
        assertTrue(settings.labToolOrder.isEmpty());
    }

    @Test
    public void dirtyOrderEntriesAreNormalizedBeforePersisting() {
        dataSource.setLabToolOrder(List.of("TODO", " ", "TODO", "NET_TEST"));
        assertEquals(List.of("TODO", "NET_TEST"), dataSource.getUserSettings().getValue().labToolOrder);
    }

    private static final class PropertiesFileSharedPreferences implements SharedPreferences {
        private final File file;
        private final Properties props = new Properties();
        private final CopyOnWriteArrayList<OnSharedPreferenceChangeListener> listeners = new CopyOnWriteArrayList<>();

        PropertiesFileSharedPreferences(File file) {
            this.file = file;
            if (file.exists()) {
                try (FileInputStream in = new FileInputStream(file)) {
                    props.load(in);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }

        @Override public Map<String, ?> getAll() {
            Map<String, String> out = new HashMap<>();
            for (String name : props.stringPropertyNames()) out.put(name, props.getProperty(name));
            return out;
        }
        @Nullable @Override public String getString(String key, @Nullable String defValue) { return props.getProperty(key, defValue); }
        @Nullable @Override public Set<String> getStringSet(String key, @Nullable Set<String> defValues) { return defValues; }
        @Override public int getInt(String key, int defValue) {
            String v = props.getProperty(key); return v == null ? defValue : Integer.parseInt(v);
        }
        @Override public long getLong(String key, long defValue) {
            String v = props.getProperty(key); return v == null ? defValue : Long.parseLong(v);
        }
        @Override public float getFloat(String key, float defValue) {
            String v = props.getProperty(key); return v == null ? defValue : Float.parseFloat(v);
        }
        @Override public boolean getBoolean(String key, boolean defValue) {
            String v = props.getProperty(key); return v == null ? defValue : Boolean.parseBoolean(v);
        }
        @Override public boolean contains(String key) { return props.containsKey(key); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { listeners.add(l); }
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { listeners.remove(l); }

        @Override
        public Editor edit() {
            Map<String, Object> staged = new HashMap<>();
            boolean[] clearFlag = new boolean[1];
            return new Editor() {
                @Override public Editor putString(String k, @Nullable String v) { staged.put(k, v); return this; }
                @Override public Editor putStringSet(String k, @Nullable Set<String> v) { return this; }
                @Override public Editor putInt(String k, int v) { staged.put(k, Integer.toString(v)); return this; }
                @Override public Editor putLong(String k, long v) { staged.put(k, Long.toString(v)); return this; }
                @Override public Editor putFloat(String k, float v) { staged.put(k, Float.toString(v)); return this; }
                @Override public Editor putBoolean(String k, boolean v) { staged.put(k, Boolean.toString(v)); return this; }
                @Override public Editor remove(String k) { staged.put(k, null); return this; }
                @Override public Editor clear() { clearFlag[0] = true; return this; }
                @Override public boolean commit() {
                    if (clearFlag[0]) props.clear();
                    for (Map.Entry<String, Object> e : staged.entrySet()) {
                        if (e.getValue() == null) props.remove(e.getKey());
                        else props.setProperty(e.getKey(), e.getValue().toString());
                    }
                    try (FileOutputStream out = new FileOutputStream(file)) {
                        props.store(out, null);
                    } catch (IOException ex) {
                        return false;
                    }
                    for (String k : staged.keySet()) {
                        for (OnSharedPreferenceChangeListener l : listeners) l.onSharedPreferenceChanged(PropertiesFileSharedPreferences.this, k);
                    }
                    return true;
                }
                @Override public void apply() { commit(); }
            };
        }
    }
}
