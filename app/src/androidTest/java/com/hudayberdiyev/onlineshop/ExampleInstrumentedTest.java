package com.hudayberdiyev.onlineshop;

import android.content.Context;

import androidx.lifecycle.ViewModelProvider;
import androidx.test.core.app.ActivityScenario;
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
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void useAppContext() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.hudayberdiyev.onlineshop", appContext.getPackageName());
    }

    @Test
    public void catalogScreen_displaysSearchBarAndBottomNav() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.main)).check(matches(isDisplayed()));
            onView(withId(R.id.bottomNavigation)).check(matches(isDisplayed()));
            onView(withId(R.id.etSearch)).check(matches(isDisplayed()));
            onView(withId(R.id.btnSortPrice)).check(matches(isDisplayed()));
            onView(withId(R.id.rvProducts)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void searchBar_typesQueryAndClearsWithButton() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch))
                    .perform(replaceText("куртка"), closeSoftKeyboard());

            onView(withId(R.id.btnClearSearch)).check(matches(isDisplayed()));
            onView(withId(R.id.btnClearSearch)).perform(click());

            onView(withId(R.id.etSearch)).check(matches(withText("")));
            onView(withId(R.id.btnClearSearch)).check(matches(not(isDisplayed())));
        }
    }

    @Test
    public void switchingTabs_resetsSearchQueryOnReturnToHome() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch))
                    .perform(replaceText("куртка"), closeSoftKeyboard());

            onView(withId(R.id.nav_categories)).perform(click());
            onView(withId(R.id.nav_catalog)).perform(click());

            onView(withId(R.id.etSearch)).check(matches(withText("")));
        }
    }

    @Test
    public void sortDialog_selectsPriceAscending() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.btnSortPrice)).perform(click());
            onView(withText("Сначала дешевле (↑)")).perform(click());
            onView(withId(R.id.btnSortPrice)).check(matches(withText("↑ Цена")));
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