package com.hudayberdiyev.onlineshop;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.firebase.auth.FirebaseAuth;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class NavigationAndLifecycleTest {

    @Test
    public void screenRotation_recreatePreservesMainUiWithoutCrash() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch))
                    .perform(replaceText("куртка"), closeSoftKeyboard());

            // Имитация поворота экрана / смены конфигурации
            scenario.recreate();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            onView(withId(R.id.main)).check(matches(isDisplayed()));
            onView(withId(R.id.bottomNavigation)).check(matches(isDisplayed()));
            onView(withId(R.id.etSearch)).check(matches(withText("куртка")));
        }
    }

    @Test
    public void aiLensScreen_opensFromCameraButtonAndReturnsBack() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.btnAiCamera)).perform(click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            onView(withId(R.id.etSearch)).check(matches(isDisplayed()));
            onView(withId(R.id.rvProducts)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void rapidTabSwitching_remainsStableWithoutCrash() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            for (int i = 0; i < 3; i++) {
                onView(withId(R.id.nav_categories)).perform(click());
                onView(withId(R.id.nav_catalog)).perform(click());
            }
            onView(withId(R.id.etSearch)).check(matches(isDisplayed()));
            onView(withId(R.id.rvProducts)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void activityPauseAndResume_keepsAppResponsive() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            scenario.moveToState(Lifecycle.State.STARTED);
            scenario.moveToState(Lifecycle.State.RESUMED);
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            onView(withId(R.id.bottomNavigation)).check(matches(isDisplayed()));
            onView(withId(R.id.etSearch)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void viewModel_survivesActivityRecreation() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            scenario.onActivity(activity -> {
                ShopViewModel vm = new ViewModelProvider(activity).get(ShopViewModel.class);
                vm.setCategoryFilter("Одежда");
                vm.setSortOrder(1);
            });

            scenario.recreate();

            scenario.onActivity(activity -> {
                ShopViewModel vm = new ViewModelProvider(activity).get(ShopViewModel.class);
                assertEquals("Одежда", vm.getCategoryFilter());
                assertEquals(1, vm.getSortOrder());
            });
        }
    }

    private ActivityScenario<MainActivity> launchOnCatalog() {
        ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class);
        scenario.onActivity(activity -> {
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                new ViewModelProvider(activity).get(ShopViewModel.class).enterGuestMode();
            }
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        return scenario;
    }
}