package com.hudayberdiyev.onlineshop.ui.screens;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseUser;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.BankCard;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.ui.adapter.CartAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CartFragment extends Fragment {
    private ShopViewModel viewModel;
    private List<CartItem> currentItems = new ArrayList<>();
    private String appliedPromo = "";
    private TextView tvPromoStatus;
    private TextView tvTotal;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_cart, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvCart);
        TextInputEditText etPromo = view.findViewById(R.id.etPromoCode);
        MaterialButton btnApplyPromo = view.findViewById(R.id.btnApplyPromo);
        tvPromoStatus = view.findViewById(R.id.tvPromoStatus);
        tvTotal = view.findViewById(R.id.tvCartTotal);
        MaterialButton btnCheckout = view.findViewById(R.id.btnCheckout);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        CartAdapter adapter = new CartAdapter((item, newQty) -> {
            FirebaseUser user = viewModel.getCurrentUser().getValue();
            if (user != null) {
                viewModel.getShopRepo().updateCartQuantity(user.getUid(), item.getProductId(), newQty);
            }
        });
        rv.setAdapter(adapter);

        viewModel.getCart().observe(getViewLifecycleOwner(), items -> {
            currentItems = items != null ? items : new ArrayList<>();
            adapter.submitList(currentItems);
            recalculateTotal();
        });

        btnApplyPromo.setOnClickListener(v -> {
            String code = etPromo.getText() != null ? etPromo.getText().toString().trim().toUpperCase(Locale.ROOT) : "";
            if (code.equals("SALE10") || code.equals("NEW20") || code.equals("BSU2026")) {
                appliedPromo = code;
                Toast.makeText(requireContext(), "Промокод " + code + " применён!", Toast.LENGTH_SHORT).show();
            } else {
                appliedPromo = "";
                Toast.makeText(requireContext(), "Неверный промокод (попробуйте SALE10 или NEW20)", Toast.LENGTH_SHORT).show();
            }
            recalculateTotal();
        });

        btnCheckout.setOnClickListener(v -> {
            if (currentItems.isEmpty()) {
                Toast.makeText(requireContext(), "Корзина пуста", Toast.LENGTH_SHORT).show();
                return;
            }
            showCheckoutDialog();
        });
    }

    private double getSubtotal() {
        double sum = 0;
        for (CartItem item : currentItems) {
            sum += item.getPrice() * item.getQuantity();
        }
        return sum;
    }

    private double getFinalTotal() {
        double subtotal = getSubtotal();
        if (subtotal <= 0) return 0;
        if ("SALE10".equals(appliedPromo)) return subtotal * 0.90;
        if ("BSU2026".equals(appliedPromo)) return subtotal * 0.85;
        if ("NEW20".equals(appliedPromo)) return Math.max(0, subtotal - 20.0);
        return subtotal;
    }

    private void recalculateTotal() {
        double subtotal = getSubtotal();
        double finalTotal = getFinalTotal();
        double discount = subtotal - finalTotal;

        if (discount > 0 && subtotal > 0) {
            tvPromoStatus.setVisibility(View.VISIBLE);
            tvPromoStatus.setText(String.format(Locale.US, "Промокод %s: скидка -%.2f BYN", appliedPromo, discount));
        } else {
            tvPromoStatus.setVisibility(View.GONE);
        }

        tvTotal.setText(String.format(Locale.US, "Итого: %.2f BYN", finalTotal));
    }

    private void showCheckoutDialog() {
        FirebaseUser user = viewModel.getCurrentUser().getValue();
        if (user == null) return;

        List<BankCard> userCards = viewModel.getCards().getValue();
        boolean hasCard = userCards != null && !userCards.isEmpty();

        String payNowLabel = hasCard
                ? "Оплатить картой сразу (" + userCards.get(0).getMaskedNumber() + ")"
                : "Оплатить картой сразу (привязать карту)";
        String payOnDeliveryLabel = "Оплата картой при получении";

        String[] methods = {payNowLabel, payOnDeliveryLabel};
        final int[] selectedIndex = {0};

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 12);

        EditText etAddress = new EditText(requireContext());
        etAddress.setHint("Адрес доставки (например, г. Минск, пр. Независимости 4)");
        layout.addView(etAddress);

        new AlertDialog.Builder(requireContext())
                .setTitle(String.format(Locale.US, "Оплата картой (%.2f BYN)", getFinalTotal()))
                .setSingleChoiceItems(methods, 0, (d, which) -> selectedIndex[0] = which)
                .setView(layout)
                .setPositiveButton("Подтвердить", (d, w) -> {
                    String address = etAddress.getText().toString().trim();
                    if (address.isEmpty()) {
                        Toast.makeText(requireContext(), "Укажите адрес доставки", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (selectedIndex[0] == 0 && !hasCard) {
                        // Если выбрана оплата сразу, но карта не привязана — сразу предлагаем привязать
                        showQuickAddCardDialog(user, address);
                        return;
                    }

                    String paymentMethod = (selectedIndex[0] == 0)
                            ? "Оплачено картой онлайн (" + userCards.get(0).getMaskedNumber() + ")"
                            : "Оплата картой при получении";

                    submitOrder(user, paymentMethod, address);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void showQuickAddCardDialog(FirebaseUser user, String address) {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 12);

        EditText etPan = new EditText(requireContext());
        etPan.setHint("Номер карты (16 цифр)");
        etPan.setInputType(InputType.TYPE_CLASS_NUMBER);

        EditText etHolder = new EditText(requireContext());
        etHolder.setHint("Имя держателя");

        EditText etExpiry = new EditText(requireContext());
        etExpiry.setHint("Срок действия (MM/YY)");

        layout.addView(etPan);
        layout.addView(etHolder);
        layout.addView(etExpiry);

        new AlertDialog.Builder(requireContext())
                .setTitle("Привязка карты для оплаты")
                .setMessage("Для онлайн-оплаты привяжите банковскую карту (сохраняются только последние 4 цифры).")
                .setView(layout)
                .setPositiveButton("Привязать и оплатить", (d, w) -> {
                    String pan = etPan.getText().toString();
                    String digits = pan.replaceAll("\\D", "");
                    String last4 = digits.length() >= 4 ? digits.substring(digits.length() - 4) : "****";

                    viewModel.getShopRepo().saveMaskedCard(
                            user.getUid(),
                            pan,
                            etHolder.getText().toString(),
                            etExpiry.getText().toString(),
                            () -> submitOrder(user, "Оплачено картой онлайн (•••• " + last4 + ")", address),
                            err -> Toast.makeText(requireContext(), err, Toast.LENGTH_SHORT).show()
                    );
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void submitOrder(FirebaseUser user, String paymentMethod, String address) {
        viewModel.getShopRepo().placeOrder(
                user.getUid(),
                user.getEmail(),
                currentItems,
                getFinalTotal(),
                paymentMethod,
                address,
                () -> {
                    appliedPromo = "";
                    Toast.makeText(requireContext(), "Заказ успешно оформлен!", Toast.LENGTH_SHORT).show();
                },
                err -> Toast.makeText(requireContext(), "Ошибка заказа: " + err, Toast.LENGTH_SHORT).show()
        );
    }
}