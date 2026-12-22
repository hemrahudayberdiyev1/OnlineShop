package com.hudayberdiyev.onlineshop.ui.screens;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseUser;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.BankCard;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProfileFragment extends Fragment {
    private static final Locale RU_LOCALE = new Locale("ru", "RU");

    private ShopViewModel viewModel;
    private String currentPickupCode = "219647";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);
        viewModel.clearProfileBadge();

        TextView tvName = view.findViewById(R.id.tvProfileName);
        TextView tvEmail = view.findViewById(R.id.tvProfileEmail);
        TextView tvRole = view.findViewById(R.id.tvProfileRole);
        MaterialCardView cardOrders = view.findViewById(R.id.cardProfileOrders);
        TextView tvOrdersCardTitle = view.findViewById(R.id.tvOrdersCardTitle);
        LinearLayout layoutPickupQrRow = view.findViewById(R.id.layoutPickupQrRow);
        MaterialCardView cardPurchases = view.findViewById(R.id.cardProfilePurchases);
        TextView tvPickupCode = view.findViewById(R.id.tvPickupCodeInfo);
        ImageView ivQr = view.findViewById(R.id.ivPickupQr);
        LinearLayout layoutCardsSection = view.findViewById(R.id.layoutCardsSection);
        TextView tvCards = view.findViewById(R.id.tvProfileCardsList);
        MaterialButton btnAddCard = view.findViewById(R.id.btnProfileAddCard);
        MaterialButton btnDeleteCard = view.findViewById(R.id.btnProfileDeleteCard);
        MaterialButton btnLogout = view.findViewById(R.id.btnProfileLogout);

        FirebaseUser user = viewModel.getCurrentUser().getValue();
        if (user != null) {
            String name = user.getDisplayName() != null && !user.getDisplayName().isEmpty()
                    ? user.getDisplayName() : "Покупатель";
            tvName.setText(name);
            tvEmail.setText(user.getEmail());
            currentPickupCode = generateSixDigitCode(user.getUid());
        }

        tvPickupCode.setText("Получите товары по QR-коду или коду\n" + currentPickupCode);
        ivQr.setImageBitmap(createQrBitmap(currentPickupCode, 260));
        ivQr.setOnClickListener(v -> showLargeQrDialog(currentPickupCode));

        cardOrders.setOnClickListener(v -> {
            Fragment target = Boolean.TRUE.equals(viewModel.getIsAdmin().getValue())
                    ? new AdminFragment() : new OrdersFragment();
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, target)
                    .addToBackStack(null)
                    .commit();
        });

        cardPurchases.setOnClickListener(v -> showRepeatPurchasesDialog());

        viewModel.getOrders().observe(getViewLifecycleOwner(), orders -> {
            if (!Boolean.TRUE.equals(viewModel.getIsAdmin().getValue())
                    && orders != null && !orders.isEmpty() && orders.get(0).getId() != null) {
                currentPickupCode = generateSixDigitCode(orders.get(0).getId());
                tvPickupCode.setText("Получите товары по QR-коду или коду\n" + currentPickupCode);
                ivQr.setImageBitmap(createQrBitmap(currentPickupCode, 260));
            }
        });

        viewModel.getIsAdmin().observe(getViewLifecycleOwner(), isAdmin -> {
            boolean admin = Boolean.TRUE.equals(isAdmin);
            tvRole.setText(admin ? "Роль: Администратор" : "Роль: Покупатель");
            tvOrdersCardTitle.setText(admin ? "Заказы и возвраты" : "Заказы");
            layoutPickupQrRow.setVisibility(admin ? View.GONE : View.VISIBLE);
            layoutCardsSection.setVisibility(admin ? View.GONE : View.VISIBLE);
            cardPurchases.setVisibility(admin ? View.GONE : View.VISIBLE);
        });

        viewModel.getCards().observe(getViewLifecycleOwner(), cards -> {
            if (cards == null || cards.isEmpty()) {
                tvCards.setText("Нет привязанных карт");
                btnAddCard.setVisibility(View.VISIBLE);
                btnDeleteCard.setVisibility(View.GONE);
            } else {
                BankCard firstCard = cards.get(0);
                tvCards.setText("• " + firstCard.getMaskedNumber() + " (" + firstCard.getHolder() + ", " + firstCard.getExpiry() + ")");
                btnAddCard.setVisibility(View.GONE);
                btnDeleteCard.setVisibility(View.VISIBLE);
                btnDeleteCard.setOnClickListener(v -> showDeleteCardConfirmDialog(user, firstCard));
            }
        });

        btnAddCard.setOnClickListener(v -> showAddCardDialog());
        btnLogout.setOnClickListener(v -> showLogoutConfirmDialog());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.clearProfileBadge();
        }
    }

    private void showDeleteCardConfirmDialog(FirebaseUser user, BankCard card) {
        if (user == null || card == null) return;
        new AlertDialog.Builder(requireContext())
                .setTitle("Удаление карты")
                .setMessage("Вы точно хотите удалить карту " + card.getMaskedNumber() + "?")
                .setPositiveButton("Да, удалить", (d, w) ->
                        viewModel.getShopRepo().deleteCard(user.getUid(), card.getId(), () -> {
                            if (isAdded()) {
                                Toast.makeText(requireContext(), "Карта удалена", Toast.LENGTH_SHORT).show();
                            }
                        }))
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void showLogoutConfirmDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Выход из аккаунта")
                .setMessage("Вы точно хотите выйти из аккаунта?")
                .setPositiveButton("Выйти", (d, w) -> {
                    viewModel.getAuthRepo().signOut();
                    viewModel.refreshAuthState();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void showLargeQrDialog(String code) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 36, 48, 24);
        box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);

        ImageView bigQr = new ImageView(requireContext());
        bigQr.setImageBitmap(createQrBitmap(code, 540));
        bigQr.setBackgroundColor(Color.WHITE);
        bigQr.setPadding(24, 24, 24, 24);

        TextView tvCode = new TextView(requireContext());
        tvCode.setText("Код получения: " + code);
        tvCode.setTextSize(20f);
        tvCode.setPadding(0, 20, 0, 0);

        box.addView(bigQr);
        box.addView(tvCode);

        new AlertDialog.Builder(requireContext())
                .setTitle("QR-код для пункта выдачи")
                .setView(box)
                .setPositiveButton("Закрыть", null)
                .show();
    }

    private void showRepeatPurchasesDialog() {
        List<Order> orders = viewModel.getOrders().getValue();
        Map<String, CartItem> uniqueItems = new LinkedHashMap<>();
        if (orders != null) {
            for (Order o : orders) {
                if (o.getItems() != null) {
                    for (CartItem item : o.getItems()) {
                        if (item.getProductId() != null) {
                            uniqueItems.putIfAbsent(item.getProductId(), item);
                        }
                    }
                }
            }
        }

        if (uniqueItems.isEmpty()) {
            Toast.makeText(requireContext(), "У вас пока нет прошлых покупок", Toast.LENGTH_SHORT).show();
            return;
        }

        List<CartItem> itemsList = new ArrayList<>(uniqueItems.values());
        String[] titles = new String[itemsList.size()];
        for (int i = 0; i < itemsList.size(); i++) {
            CartItem it = itemsList.get(i);
            titles[i] = it.getName() + " — " + String.format(RU_LOCALE, "%.2f BYN", it.getPrice());
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Покупки (нажмите, чтобы открыть или купить заново)")
                .setItems(titles, (d, which) -> {
                    CartItem chosen = itemsList.get(which);
                    Product prod = viewModel.findProductById(chosen.getProductId());
                    if (prod != null) {
                        requireActivity().getSupportFragmentManager()
                                .beginTransaction()
                                .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(prod))
                                .addToBackStack(null)
                                .commit();
                    } else {
                        FirebaseUser user = viewModel.getCurrentUser().getValue();
                        if (user != null) {
                            Product fallback = new Product(chosen.getProductId(), chosen.getName(), "",
                                    chosen.getPrice(), "", chosen.getImageUrl(), true);
                            viewModel.getShopRepo().addToCart(user.getUid(), fallback,
                                    () -> Toast.makeText(requireContext(), "Добавлено в корзину", Toast.LENGTH_SHORT).show());
                        }
                    }
                })
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private String generateSixDigitCode(String seed) {
        int hash = Math.abs(seed.hashCode());
        int num = 100000 + (hash % 900000);
        return String.valueOf(num);
    }

    private Bitmap createQrBitmap(String code, int sizePx) {
        int grid = 21;
        Bitmap raw = Bitmap.createBitmap(grid, grid, Bitmap.Config.ARGB_8888);
        raw.eraseColor(Color.WHITE);

        drawFinder(raw, 0, 0);
        drawFinder(raw, grid - 7, 0);
        drawFinder(raw, 0, grid - 7);

        long state = code.hashCode() * 31L + 7919L;
        for (int y = 0; y < grid; y++) {
            for (int x = 0; x < grid; x++) {
                boolean inFinder = (x < 8 && y < 8) || (x >= grid - 8 && y < 8) || (x < 8 && y >= grid - 8);
                if (!inFinder) {
                    state = (state * 1103515245L + 12345L) & 0x7fffffffL;
                    if ((state & 1L) == 1L) {
                        raw.setPixel(x, y, Color.BLACK);
                    }
                }
            }
        }
        return Bitmap.createScaledBitmap(raw, sizePx, sizePx, false);
    }

    private void drawFinder(Bitmap bmp, int ox, int oy) {
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 7; x++) {
                boolean border = (x == 0 || x == 6 || y == 0 || y == 6);
                boolean center = (x >= 2 && x <= 4 && y >= 2 && y <= 4);
                bmp.setPixel(ox + x, oy + y, (border || center) ? Color.BLACK : Color.WHITE);
            }
        }
    }

    private void showAddCardDialog() {
        FirebaseUser user = viewModel.getCurrentUser().getValue();
        if (user == null) return;

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 12);

        EditText etPan = new EditText(requireContext());
        etPan.setHint("Номер карты (16 цифр)");
        etPan.setInputType(InputType.TYPE_CLASS_NUMBER);

        EditText etHolder = new EditText(requireContext());
        etHolder.setHint("Имя держателя (например, HEMRA)");

        EditText etExpiry = new EditText(requireContext());
        etExpiry.setHint("Срок действия (MM/YY)");

        layout.addView(etPan);
        layout.addView(etHolder);
        layout.addView(etExpiry);

        new AlertDialog.Builder(requireContext())
                .setTitle("Привязка карты (PCI DSS)")
                .setMessage("Сохраняются только последние 4 цифры (last4).")
                .setView(layout)
                .setPositiveButton("Сохранить", (d, w) -> viewModel.getShopRepo().saveMaskedCard(
                        user.getUid(),
                        etPan.getText().toString(),
                        etHolder.getText().toString(),
                        etExpiry.getText().toString(),
                        () -> Toast.makeText(requireContext(), "Карта успешно привязана!", Toast.LENGTH_SHORT).show(),
                        err -> Toast.makeText(requireContext(), err, Toast.LENGTH_SHORT).show()
                ))
                .setNegativeButton("Отмена", null)
                .show();
    }
}