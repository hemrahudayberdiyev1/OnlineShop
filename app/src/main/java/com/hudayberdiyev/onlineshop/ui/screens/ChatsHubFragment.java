package com.hudayberdiyev.onlineshop.ui.screens;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.SupportChat;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.List;

public class ChatsHubFragment extends Fragment {
    private ShopViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 24, 32, 24);

        MaterialButton btnBack = new MaterialButton(requireContext());
        btnBack.setText("Назад");
        btnBack.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        btnBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());
        root.addView(btnBack);

        TextView title = new TextView(requireContext());
        title.setText("Чаты");
        title.setTextSize(26f);
        title.setPadding(4, 16, 0, 24);
        root.addView(title);

        TextView tvSupportSub = new TextView(requireContext());
        tvSupportSub.setText("Напишите нам — ответим быстро");
        tvSupportSub.setTextSize(14f);
        tvSupportSub.setAlpha(0.75f);

        MaterialCardView supportCard = createHubCard("💬  Поддержка OnlineShop ✓", tvSupportSub, () -> {
            if (Boolean.TRUE.equals(viewModel.getIsAdmin().getValue())) {
                showAdminChatsPicker();
            } else {
                openChat(null, null);
            }
        });
        root.addView(supportCard);

        TextView tvOrdersSub = new TextView(requireContext());
        tvOrdersSub.setText("Заказов пока нет");
        tvOrdersSub.setTextSize(14f);
        tvOrdersSub.setAlpha(0.75f);

        MaterialCardView ordersCard = createHubCard("📦  Заказы ✓", tvOrdersSub, () -> {
            Fragment target = Boolean.TRUE.equals(viewModel.getIsAdmin().getValue())
                    ? new AdminFragment() : new OrdersFragment();
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, target)
                    .addToBackStack(null)
                    .commit();
        });
        root.addView(ordersCard);

        viewModel.getAllChats().observe(getViewLifecycleOwner(), chats -> {
            if (Boolean.TRUE.equals(viewModel.getIsAdmin().getValue())) {
                int count = chats != null ? chats.size() : 0;
                tvSupportSub.setText("Диалогов с покупателями: " + count);
            }
        });

        viewModel.getOrders().observe(getViewLifecycleOwner(), orders -> {
            if (orders == null || orders.isEmpty()) {
                tvOrdersSub.setText("Заказов пока нет");
            } else {
                Order latest = orders.get(0);
                String st = latest.getStatus() != null ? latest.getStatus() : "Принят на заказ";
                tvOrdersSub.setText("Последний статус: " + st + " (" + orders.size() + ")");
            }
        });

        return root;
    }

    private MaterialCardView createHubCard(String heading, TextView subtitleView, Runnable onClick) {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 20);
        card.setLayoutParams(lp);
        card.setRadius(32f);
        card.setCardElevation(3f);

        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(36, 28, 36, 28);

        TextView tvHead = new TextView(requireContext());
        tvHead.setText(heading);
        tvHead.setTextSize(17f);
        tvHead.setTextColor(Color.parseColor("#005BFF"));

        subtitleView.setPadding(0, 8, 0, 0);

        box.addView(tvHead);
        box.addView(subtitleView);
        card.addView(box);
        card.setOnClickListener(v -> onClick.run());
        return card;
    }

    private void showAdminChatsPicker() {
        List<SupportChat> chats = viewModel.getAllChats().getValue();
        if (chats == null || chats.isEmpty()) {
            Toast.makeText(requireContext(), "Пока нет обращений от клиентов", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] titles = new String[chats.size()];
        for (int i = 0; i < chats.size(); i++) {
            SupportChat c = chats.get(i);
            String name = c.getClientName() != null ? c.getClientName() : c.getClientEmail();
            titles[i] = name + "\n" + (c.getLastMessage() != null ? c.getLastMessage() : "");
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Чаты с клиентами")
                .setItems(titles, (d, which) -> {
                    SupportChat selected = chats.get(which);
                    openChat(selected.getClientUid(), selected.getClientName());
                })
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private void openChat(@Nullable String targetClientUid, @Nullable String clientName) {
        ChatFragment fragment = targetClientUid != null
                ? ChatFragment.newInstance(targetClientUid, clientName)
                : new ChatFragment();
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }
}