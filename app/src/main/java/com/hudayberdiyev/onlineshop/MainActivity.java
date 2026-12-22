package com.hudayberdiyev.onlineshop;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseUser;
import com.hudayberdiyev.onlineshop.ui.screens.AdminFragment;
import com.hudayberdiyev.onlineshop.ui.screens.AiLensFragment;
import com.hudayberdiyev.onlineshop.ui.screens.AuthFragment;
import com.hudayberdiyev.onlineshop.ui.screens.CartFragment;
import com.hudayberdiyev.onlineshop.ui.screens.CatalogFragment;
import com.hudayberdiyev.onlineshop.ui.screens.CategoriesFragment;
import com.hudayberdiyev.onlineshop.ui.screens.FavoritesFragment;
import com.hudayberdiyev.onlineshop.ui.screens.ProfileFragment;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

public class MainActivity extends AppCompatActivity {
    private ShopViewModel viewModel;
    private BottomNavigationView bottomNavigation;

    private boolean keepCategoryOnNextHomeSwitch = false;
    private boolean skipResetOnNextRestart = false;
    private boolean pendingResetToMain = false;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        requestNotificationPermissionIfNeeded();

        bottomNavigation = findViewById(R.id.bottomNavigation);
        viewModel = new ViewModelProvider(this).get(ShopViewModel.class);

        bottomNavigation.setOnItemSelectedListener(this::onNavItemSelected);
        bottomNavigation.setOnItemReselectedListener(item -> {
            if (item.getItemId() == R.id.nav_catalog) {
                viewModel.resetFilters();
                openRootFragment(new CatalogFragment());
            }
        });

        viewModel.getCurrentUser().observe(this, user -> updateAuthUi());
        viewModel.getIsGuest().observe(this, guest -> updateAuthUi());
        viewModel.getIsAdmin().observe(this, isAdmin -> updateAdminMenu(Boolean.TRUE.equals(isAdmin)));

        // Бейдж на "Профиль": только непросмотренные уведомления
        viewModel.getUnreadProfileCount().observe(this, count -> {
            if (count != null && count > 0) {
                BadgeDrawable badge = bottomNavigation.getOrCreateBadge(R.id.nav_profile);
                badge.setVisible(true);
                badge.setNumber(count);
            } else {
                bottomNavigation.removeBadge(R.id.nav_profile);
            }
        });

        // Бейдж на "Корзину" (только для покупателя)
        viewModel.getCart().observe(this, items -> {
            boolean admin = Boolean.TRUE.equals(viewModel.getIsAdmin().getValue());
            if (admin || items == null || items.isEmpty()) {
                bottomNavigation.removeBadge(R.id.nav_cart);
                return;
            }
            int totalQty = 0;
            for (int i = 0; i < items.size(); i++) {
                totalQty += items.get(i).getQuantity();
            }
            if (totalQty > 0) {
                BadgeDrawable badge = bottomNavigation.getOrCreateBadge(R.id.nav_cart);
                badge.setVisible(true);
                badge.setNumber(totalQty);
            } else {
                bottomNavigation.removeBadge(R.id.nav_cart);
            }
        });
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (skipResetOnNextRestart) {
            skipResetOnNextRestart = false;
            return;
        }
        pendingResetToMain = true;
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        if (pendingResetToMain) {
            pendingResetToMain = false;
            FirebaseUser user = viewModel.getCurrentUser().getValue();
            boolean guest = Boolean.TRUE.equals(viewModel.getIsGuest().getValue());
            if (user == null && !guest) return;

            Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
            if (current instanceof AiLensFragment) return;

            resetToMainCatalog();
        }
    }

    public void ignoreNextRestartReset() {
        skipResetOnNextRestart = true;
    }

    private void resetToMainCatalog() {
        keepCategoryOnNextHomeSwitch = false;
        viewModel.resetFilters();
        if (bottomNavigation != null) {
            if (bottomNavigation.getSelectedItemId() != R.id.nav_catalog) {
                bottomNavigation.setSelectedItemId(R.id.nav_catalog);
            } else {
                openRootFragment(new CatalogFragment());
            }
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ignoreNextRestartReset();
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void updateAuthUi() {
        FirebaseUser user = viewModel.getCurrentUser().getValue();
        boolean guest = Boolean.TRUE.equals(viewModel.getIsGuest().getValue());
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);

        if (user == null && !guest) {
            bottomNavigation.setVisibility(View.GONE);
            if (!(current instanceof AuthFragment)) {
                openRootFragment(new AuthFragment());
            }
        } else {
            bottomNavigation.setVisibility(View.VISIBLE);
            updateAdminMenu(Boolean.TRUE.equals(viewModel.getIsAdmin().getValue()));
            if (current == null || current instanceof AuthFragment) {
                resetToMainCatalog();
            }
        }
    }

    private void updateAdminMenu(boolean isAdmin) {
        MenuItem cartItem = bottomNavigation.getMenu().findItem(R.id.nav_cart);
        if (cartItem != null) {
            cartItem.setTitle(isAdmin ? "Админ" : "Корзина");
        }
        MenuItem favItem = bottomNavigation.getMenu().findItem(R.id.nav_favorites);
        if (favItem != null) {
            favItem.setVisible(!isAdmin);
        }
        if (isAdmin) {
            bottomNavigation.removeBadge(R.id.nav_cart);
        }
    }

    private boolean onNavItemSelected(MenuItem item) {
        int id = item.getItemId();
        FirebaseUser user = viewModel.getCurrentUser().getValue();
        boolean isAdmin = Boolean.TRUE.equals(viewModel.getIsAdmin().getValue());

        if (id == R.id.nav_catalog) {
            if (keepCategoryOnNextHomeSwitch) {
                keepCategoryOnNextHomeSwitch = false;
                viewModel.setSearchQuery("");
            } else {
                viewModel.resetFilters();
            }
            openRootFragment(new CatalogFragment());
            return true;
        } else if (id == R.id.nav_categories) {
            openRootFragment(new CategoriesFragment());
            return true;
        } else if (id == R.id.nav_favorites) {
            if (user == null) {
                Toast.makeText(this, "Войдите в аккаунт для доступа к избранному", Toast.LENGTH_SHORT).show();
                viewModel.exitGuestMode();
                return false;
            }
            openRootFragment(new FavoritesFragment());
            return true;
        } else if (id == R.id.nav_cart) {
            if (user == null) {
                Toast.makeText(this, "Войдите в аккаунт для доступа к корзине", Toast.LENGTH_SHORT).show();
                viewModel.exitGuestMode();
                return false;
            }
            openRootFragment(isAdmin ? new AdminFragment() : new CartFragment());
            return true;
        } else if (id == R.id.nav_profile) {
            viewModel.clearProfileBadge();
            if (user == null) {
                Toast.makeText(this, "Войдите в аккаунт для доступа к профилю", Toast.LENGTH_SHORT).show();
                viewModel.exitGuestMode();
                return false;
            }
            openRootFragment(new ProfileFragment());
            return true;
        }
        return false;
    }

    private void openRootFragment(Fragment fragment) {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    public void openCartTab() {
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_cart);
        }
    }

    public void openCatalogTab() {
        resetToMainCatalog();
    }

    public void switchToHomeTab() {
        keepCategoryOnNextHomeSwitch = true;
        if (bottomNavigation != null) {
            if (bottomNavigation.getSelectedItemId() != R.id.nav_catalog) {
                bottomNavigation.setSelectedItemId(R.id.nav_catalog);
            } else {
                keepCategoryOnNextHomeSwitch = false;
                viewModel.setSearchQuery("");
                openRootFragment(new CatalogFragment());
            }
        }
    }
}