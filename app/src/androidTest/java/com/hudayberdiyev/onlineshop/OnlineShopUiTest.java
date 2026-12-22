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
import static androidx.test.espresso.action.ViewActions.pressImeActionButton;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class OnlineShopUiTest {

    @Test
    public void appPackage_matchesExpectedId() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.hudayberdiyev.onlineshop", appContext.getPackageName());
    }

    @Test
    public void catalogHeader_displaysSearchVoiceAiAndChatButtons() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch)).check(matches(isDisplayed()));
            onView(withId(R.id.btnVoiceSearch)).check(matches(isDisplayed()));
            onView(withId(R.id.btnAiCamera)).check(matches(isDisplayed()));
            onView(withId(R.id.btnOpenChat)).check(matches(isDisplayed()));
            onView(withId(R.id.btnSortPrice)).check(matches(isDisplayed()));
            onView(withId(R.id.rvProducts)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void searchBar_submitsViaImeActionWithoutCrash() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch))
                    .perform(replaceText("телефон"), pressImeActionButton());

            onView(withId(R.id.etSearch)).check(matches(withText("телефон")));
            onView(withId(R.id.btnClearSearch)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void searchBar_clearButtonResetsQueryAndHidesItself() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch))
                    .perform(replaceText("носки"), closeSoftKeyboard());

            onView(withId(R.id.btnClearSearch)).perform(click());

            onView(withId(R.id.etSearch)).check(matches(withText("")));
            onView(withId(R.id.btnClearSearch)).check(matches(not(isDisplayed())));
        }
    }

    @Test
    public void sortDialog_switchesAscendingDescendingAndBackToDefault() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.btnSortPrice)).perform(click());
            onView(withText("Сначала дешевле (↑)")).perform(click());
            onView(withId(R.id.btnSortPrice)).check(matches(withText("↑ Цена")));

            onView(withId(R.id.btnSortPrice)).perform(click());
            onView(withText("Сначала дороже (↓)")).perform(click());
            onView(withId(R.id.btnSortPrice)).check(matches(withText("↓ Цена")));

            onView(withId(R.id.btnSortPrice)).perform(click());
            onView(withText("По умолчанию")).perform(click());
            onView(withId(R.id.btnSortPrice)).check(matches(withText("⇅ Цена")));
        }
    }

    @Test
    public void bottomNav_returningFromCategoriesClearsSearch() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch))
                    .perform(replaceText("куртка"), closeSoftKeyboard());

            onView(withId(R.id.nav_categories)).perform(click());
            onView(withId(R.id.nav_catalog)).perform(click());

            onView(withId(R.id.etSearch)).check(matches(withText("")));
        }
    }

    @Test
    public void bottomNav_reselectingHomeTabClearsSearch() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            onView(withId(R.id.etSearch))
                    .perform(replaceText("кроссовки"), closeSoftKeyboard());

            onView(withId(R.id.nav_catalog)).perform(click());

            onView(withId(R.id.etSearch)).check(matches(withText("")));
        }
    }

    @Test
    public void viewModel_resetFiltersRestoresDefaults() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            scenario.onActivity(activity -> {
                ShopViewModel vm = new ViewModelProvider(activity).get(ShopViewModel.class);
                vm.setSearchQuery("куртка");
                vm.setCategoryFilter("Одежда");
                vm.setSortOrder(2);

                vm.resetFilters();

                assertEquals("", vm.getSearchQuery());
                assertEquals("Все", vm.getCategoryFilter());
                assertEquals(0, vm.getSortOrder());
            });
        }
    }

    @Test
    public void viewModel_clearProfileBadgeSetsZero() {
        try (ActivityScenario<MainActivity> scenario = launchOnCatalog()) {
            scenario.onActivity(activity -> {
                ShopViewModel vm = new ViewModelProvider(activity).get(ShopViewModel.class);
                vm.clearProfileBadge();
                assertEquals(Integer.valueOf(0), vm.getUnreadProfileCount().getValue());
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