package com.hudayberdiyev.onlineshop.ui.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.Order;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class OrderAdapter extends ListAdapter<Order, OrderAdapter.VH> {
    private static final Locale RU_LOCALE = new Locale("ru", "RU");

    private final boolean isAdminMode;
    private final BiConsumer<Order, String> onStatusChange;
    private final Consumer<Order> onSecondaryAction;

    public OrderAdapter(boolean isAdminMode, BiConsumer<Order, String> onStatusChange, Consumer<Order> onSecondaryAction) {
        super(DIFF_CALLBACK);
        this.isAdminMode = isAdminMode;
        this.onStatusChange = onStatusChange;
        this.onSecondaryAction = onSecondaryAction;
    }

    private static final DiffUtil.ItemCallback<Order> DIFF_CALLBACK = new DiffUtil.ItemCallback<Order>() {
        @Override
        public boolean areItemsTheSame(@NonNull Order oldItem, @NonNull Order newItem) {
            return Objects.equals(oldItem.getId(), newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Order oldItem, @NonNull Order newItem) {
            return Objects.equals(oldItem.getStatus(), newItem.getStatus())
                    && Objects.equals(oldItem.getReturnReason(), newItem.getReturnReason())
                    && Objects.equals(oldItem.getReturnCode(), newItem.getReturnCode())
                    && Objects.equals(oldItem.getRefundCard(), newItem.getRefundCard())
                    && oldItem.getTotal() == newItem.getTotal()
                    && Objects.equals(oldItem.getAddress(), newItem.getAddress())
                    && Objects.equals(oldItem.getPaymentMethod(), newItem.getPaymentMethod());
        }
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Order o = getItem(position);

        String shortId = (o.getId() != null && o.getId().length() > 6)
                ? o.getId().substring(0, 6).toUpperCase(Locale.ROOT)
                : (o.getId() != null ? o.getId() : "—");
        String dateStr = "";
        if (o.getCreatedAt() != null) {
            dateStr = " • " + new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(o.getCreatedAt().toDate());
        }
        h.tvHeader.setText("Заказ #" + shortId + dateStr);

        String status = o.getStatus() != null ? o.getStatus().trim() : "Принят на заказ";
        h.tvStatus.setText(status);

        if ("Получен".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#2E7D32"));
        } else if ("Доставлен в пункт выдачи".equalsIgnoreCase(status) || "Доставлен".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#7B1FA2"));
        } else if ("В пути".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#EF6C00"));
        } else if ("Одобрен".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#0288D1"));
        } else if ("Запрос на возврат".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#D84315"));
        } else if ("Возврат выполнен".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#00897B"));
        } else if ("Возврат отклонён".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(Color.parseColor("#C62828"));
        } else {
            h.tvStatus.setTextColor(Color.parseColor("#1565C0"));
        }

        StringBuilder details = new StringBuilder();
        if (isAdminMode && o.getUserEmail() != null) {
            details.append("Клиент: ").append(o.getUserEmail()).append("\n");
        }
        details.append("Адрес: ").append(o.getAddress() != null ? o.getAddress() : "—");
        if (o.getPaymentMethod() != null) {
            details.append("\nОплата: ").append(o.getPaymentMethod());
        }
        if (o.getReturnCode() != null && !o.getReturnCode().isEmpty()) {
            details.append("\nЗаявка на возврат: ").append(o.getReturnCode());
        }
        if (o.getRefundCard() != null && !o.getRefundCard().isEmpty()) {
            details.append("\nКарта возврата: ").append(o.getRefundCard());
        }
        if (o.getReturnReason() != null && !o.getReturnReason().trim().isEmpty()) {
            details.append("\nПричина возврата: ").append(o.getReturnReason());
        }
        if ("Возврат выполнен".equalsIgnoreCase(status)) {
            details.append("\nСредства возвращены на карту по заказу #").append(shortId);
        }
        h.tvDetails.setText(details.toString());

        StringBuilder itemsText = new StringBuilder();
        if (o.getItems() != null) {
            for (CartItem item : o.getItems()) {
                itemsText.append("• ").append(item.getName())
                        .append(" × ").append(item.getQuantity()).append("\n");
            }
        }
        h.tvItems.setText(itemsText.toString().trim());
        h.tvTotal.setText(String.format(RU_LOCALE, "Итого: %.2f BYN", o.getTotal()));

        boolean isReturnRequested = "Запрос на возврат".equalsIgnoreCase(status);
        boolean isReturnFinished = "Возврат выполнен".equalsIgnoreCase(status) || "Возврат отклонён".equalsIgnoreCase(status);

        if (isAdminMode && onStatusChange != null) {
            h.btnBuyerReceive.setVisibility(View.GONE);
            h.btnBuyerReturn.setVisibility(View.GONE);

            if (isReturnRequested) {
                h.layoutActions.setVisibility(View.GONE);
                h.layoutReturnActions.setVisibility(View.VISIBLE);
                h.btnAdminApproveReturn.setOnClickListener(v -> onStatusChange.accept(o, "Возврат выполнен"));
                h.btnAdminRejectReturn.setOnClickListener(v -> onStatusChange.accept(o, "Возврат отклонён"));
            } else {
                h.layoutReturnActions.setVisibility(View.GONE);
                h.layoutActions.setVisibility(isReturnFinished ? View.GONE : View.VISIBLE);

                boolean isApproved = "Одобрен".equalsIgnoreCase(status);
                boolean isInTransit = "В пути".equalsIgnoreCase(status);
                boolean isAtPickup = "Доставлен в пункт выдачи".equalsIgnoreCase(status) || "Доставлен".equalsIgnoreCase(status);
                boolean isReceived = "Получен".equalsIgnoreCase(status);

                h.btnApprove.setEnabled(!isApproved && !isInTransit && !isAtPickup && !isReceived);
                h.btnInTransit.setEnabled(!isInTransit && !isAtPickup && !isReceived);
                h.btnDelivered.setEnabled(!isAtPickup && !isReceived);

                h.btnApprove.setOnClickListener(v -> onStatusChange.accept(o, "Одобрен"));
                h.btnInTransit.setOnClickListener(v -> onStatusChange.accept(o, "В пути"));
                h.btnDelivered.setOnClickListener(v -> onStatusChange.accept(o, "Доставлен в пункт выдачи"));
            }

            h.itemView.setOnClickListener(v -> {
                if (onSecondaryAction != null) onSecondaryAction.accept(o);
            });
        } else {
            h.layoutActions.setVisibility(View.GONE);
            h.layoutReturnActions.setVisibility(View.GONE);
            h.itemView.setOnClickListener(null);

            boolean readyForPickup = "Доставлен в пункт выдачи".equalsIgnoreCase(status)
                    || "Доставлен".equalsIgnoreCase(status);
            boolean canReturn = "Получен".equalsIgnoreCase(status);

            h.btnBuyerReceive.setVisibility(readyForPickup ? View.VISIBLE : View.GONE);
            h.btnBuyerReceive.setOnClickListener(v -> {
                if (onSecondaryAction != null) onSecondaryAction.accept(o);
            });

            h.btnBuyerReturn.setVisibility(canReturn ? View.VISIBLE : View.GONE);
            h.btnBuyerReturn.setOnClickListener(v -> {
                if (onSecondaryAction != null) onSecondaryAction.accept(o);
            });
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvHeader, tvStatus, tvDetails, tvItems, tvTotal;
        LinearLayout layoutActions, layoutReturnActions;
        MaterialButton btnApprove, btnInTransit, btnDelivered;
        MaterialButton btnAdminApproveReturn, btnAdminRejectReturn;
        MaterialButton btnBuyerReceive, btnBuyerReturn;

        VH(@NonNull View v) {
            super(v);
            tvHeader = v.findViewById(R.id.tvOrderHeader);
            tvStatus = v.findViewById(R.id.tvOrderStatus);
            tvDetails = v.findViewById(R.id.tvOrderDetails);
            tvItems = v.findViewById(R.id.tvOrderItems);
            tvTotal = v.findViewById(R.id.tvOrderTotal);
            layoutActions = v.findViewById(R.id.layoutOrderStaffActions);
            layoutReturnActions = v.findViewById(R.id.layoutOrderReturnActions);
            btnApprove = v.findViewById(R.id.btnOrderApprove);
            btnInTransit = v.findViewById(R.id.btnOrderInTransit);
            btnDelivered = v.findViewById(R.id.btnOrderDelivered);
            btnAdminApproveReturn = v.findViewById(R.id.btnAdminApproveReturn);
            btnAdminRejectReturn = v.findViewById(R.id.btnAdminRejectReturn);
            btnBuyerReceive = v.findViewById(R.id.btnBuyerReceiveOrder);
            btnBuyerReturn = v.findViewById(R.id.btnBuyerReturnOrder);
        }
    }
}