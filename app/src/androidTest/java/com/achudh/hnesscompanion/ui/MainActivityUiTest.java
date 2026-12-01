package com.achudh.hnesscompanion.ui;

import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.ui.main.MainActivity;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MainActivityUiTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void launch_displaysBottomNavOrOnboardingCleanly() {
        // Verify root layout renders without crash
        Espresso.onView(ViewMatchers.isRoot())
                .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
    }

    @Test
    public void skipOnboarding_andSwitchBottomNavTabs() {
        try {
            Espresso.onView(ViewMatchers.withId(R.id.btn_skip))
                    .perform(ViewActions.click());
        } catch (Exception ignored) {
            // Already past onboarding
        }

        Espresso.onView(ViewMatchers.withId(R.id.musicFragment))
                .perform(ViewActions.click());
        Espresso.onView(ViewMatchers.withId(R.id.ridesFragment))
                .perform(ViewActions.click());
        Espresso.onView(ViewMatchers.withId(R.id.settingsFragment))
                .perform(ViewActions.click());
        Espresso.onView(ViewMatchers.withId(R.id.homeFragment))
                .perform(ViewActions.click());
    }
}
