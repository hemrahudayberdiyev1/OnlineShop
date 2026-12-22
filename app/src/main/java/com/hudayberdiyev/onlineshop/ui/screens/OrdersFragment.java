package com.hudayberdiyev.onlineshop.ui.screens;

import android.os.Bundle;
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

import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.BankCard;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.ui.adapter.OrderAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrdersFragment extends Fragment {
    private static final Locale RU_LOCALE = new Locale("ru", "RU");
    private ShopViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_orders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);
        viewModel.clearProfileBadge();

        RecyclerView rv = view.findViewById(R.id.rvOrders);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setItemAnimator(null);

        OrderAdapter adapter = new OrderAdapter(false, null, this::handleBuyerOrderAction);
        rv.setAdapter(adapter);

        viewModel.getOrders().observe(getViewLifecycleOwner(), list ->
                adapter.submitList(list != null ? new ArrayList<>(list) : new ArrayList<>()));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.clearProfileBadge();
        }
    }

    private void handleBuyerOrderAction(Order order) {
        if (order == null) return;
        String status = order.getStatus() != null ? order.getStatus().trim() : "";
        if ("Получен".equalsIgnoreCase(status)) {
            showReturnOrderDialog(order);
        } else {
            confirmOrderReceived(order);
        }
    }

    private String resolveRefundCard(Order order) {
        String pm = order.getPaymentMethod() != null ? order.getPaymentMethod() : "";
        int open = pm.indexOf('(');
        int close = pm.indexOf(')');
        if (open != -1 && close > open) {
            return pm.substring(open + 1, close);
        }
        List<BankCard> cards = viewModel.getCards().getValue();
        if (cards != null && !cards.isEmpty()) {
            return cards.get(0).getMaskedNumber();
        }
        return "Карта оплаты заказа";
    }

    private void showReturnOrderDialog(Order order) {
        String shortId = (order.getId() != null && order.getId().length() > 6)
                ? order.getId().substring(0, 6).toUpperCase(Locale.ROOT)
                : (order.getId() != null ? order.getId() : "000000");
        String returnCode = "RET-" + shortId;
        String sumStr = String.format(RU_LOCALE, "%.2f BYN", order.getTotal());
        String cardTarget = resolveRefundCard(order);

        String[] reasons = {
                "Не подошёл размер / цвет",
                "Обнаружен брак или повреждение",
                "Товар не соответствует описанию",
                "Передумал(а)"
        };
        final int[] selected = {0};

        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 12, 48, 8);

        TextView tvInfo = new TextView(requireContext());
        tvInfo.setText("Заявка: " + returnCode + "\nВозврат средств: " + sumStr + " → " + cardTarget);
        tvInfo.setTextSize(13.5f);
        tvInfo.setPadding(0, 0, 0, 12);
        box.addView(tvInfo);

        EditText etComment = new EditText(requireContext());
        etComment.setHint("Комментарий (необязательно)");
        box.addView(etComment);

        new AlertDialog.Builder(requireContext())
                .setTitle("Возврат заказа #" + shortId)
                .setSingleChoiceItems(reasons, 0, (d, which) -> selected[0] = which)
                .setView(box)
                .setPositiveButton("Оформить возврат", (d, w) -> {
                    String extra = etComment.getText().toString().trim();
                    String fullReason = reasons[selected[0]] + (extra.isEmpty() ? "" : " — " + extra);

                    viewModel.getShopRepo().requestOrderReturn(
                            order.getId(),
                            returnCode,
                            cardTarget,
                            fullReason,
                            () -> {
                                if (!isAdded()) return;
                                new AlertDialog.Builder(requireContext())
                                        .setTitle("Заявка " + returnCode + " принята")
                                        .setMessage("Номер заказа: #" + shortId
                                                + "\nСумма к возврату: " + sumStr
                                                + "\nКарта возврата: " + cardTarget
                                                + "\n\nПосле подтверждения администратором средства автоматически вернутся на карту.")
                                        .setPositiveButton("Понятно", null)
                                        .show();
                            },
                            err -> {
                                if (isAdded()) {
                                    Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
                                }
                            }
                    );
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void confirmOrderReceived(Order order) {
        viewModel.getShopRepo().updateOrderStatus(
                order.getId(),
                "Получен",
                () -> {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(), "Товар получен! Теперь можно поставить оценку 1–5 ★", Toast.LENGTH_LONG).show();
                    promptRateOrderProduct(order);
                },
                err -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void promptRateOrderProduct(Order order) {
        if (order.getItems() == null || order.getItems().isEmpty()) return;
        CartItem firstItem = order.getItems().get(0);

        new AlertDialog.Builder(requireContext())
                .setTitle("Товар получен!")
                .setMessage("Хотите прямо сейчас поставить оценку (1–5 ★) и оставить отзыв на «" + firstItem.getName() + "»?")
                .setPositiveButton("Оценить", (d, w) -> {
                    Product p = viewModel.findProductById(firstItem.getProductId());
                    if (p == null) {
                        p = new Product(firstItem.getProductId(), firstItem.getName(), "",
                                firstItem.getPrice(), "", firstItem.getImageUrl(), true);
                    }
                    requireActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(p))
                            .addToBackStack(null)
                            .commit();
                })
                .setNegativeButton("Позже", null)
                .show();
    }
}