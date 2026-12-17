package com.playhm.android.smoke;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;

import android.content.Context;
import android.view.View;
import androidx.test.core.app.*;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.playhm.android.*;
import com.playhm.android.R;
import com.playhm.android.core.designsystem.view.SpringBottomNavBar;
import com.playhm.android.core.model.MainTab;
import com.playhm.android.feature.lab.LabActivity;
import dagger.hilt.android.testing.*;
import org.junit.*;
import org.junit.runner.RunWith;

@HiltAndroidTest
@RunWith(AndroidJUnit4.class)
public class MainInstrumentedSmokeTest {
    @Rule public final HiltAndroidRule hiltRule = new HiltAndroidRule(this);

    @Test public void appLaunchesAndNavigates() {
        try (ActivityScenario<MainActivity> sc = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.layoutAppRoot)).check(matches(isDisplayed()));
            sc.onActivity(a -> {
                SpringBottomNavBar nav = a.findViewById(R.id.bottomNavMain);
                if (nav != null && nav.getVisibility() == View.VISIBLE) {
                    for (MainTab t : MainTab.values()) nav.selectTab(t, false, true);
                }
            });
        }
        Context ctx = ApplicationProvider.getApplicationContext();
        try (ActivityScenario<LabActivity> sc = ActivityScenario.launch(LabActivity.createIntent(ctx))) {
            onView(withId(com.playhm.android.feature.lab.R.id.layoutLabRoot)).check(matches(isDisplayed()));
        }
    }
}
