package com.hudayberdiyev.onlineshop.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.CartItem;

import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;

public class CartAdapter extends ListAdapter<CartItem, CartAdapter.VH> {
    private final BiConsumer<CartItem, Integer> onQtyChange;

    public CartAdapter(BiConsumer<CartItem, Integer> onQtyChange) {
        super(DIFF_CALLBACK);
        this.onQtyChange = onQtyChange;
    }

    private static final DiffUtil.ItemCallback<CartItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<CartItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull CartItem o, @NonNull CartItem n) {
            return Objects.equals(o.getProductId(), n.getProductId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull CartItem o, @NonNull CartItem n) {
            return o.getQuantity() == n.getQuantity() && o.getPrice() == n.getPrice();
        }
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        CartItem item = getItem(position);
        h.tvName.setText(item.getName());
        h.tvPrice.setText(String.format(Locale.US, "%.2f BYN", item.getPrice() * item.getQuantity()));
        h.tvQty.setText(String.valueOf(item.getQuantity()));
        Glide.with(h.itemView).load(item.getImageUrl()).centerCrop().into(h.ivImage);

        h.btnMinus.setOnClickListener(v -> onQtyChange.accept(item, item.getQuantity() - 1));
        h.btnPlus.setOnClickListener(v -> onQtyChange.accept(item, item.getQuantity() + 1));
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvName, tvPrice, tvQty;
        MaterialButton btnMinus, btnPlus;

        VH(@NonNull View v) {
            super(v);
            ivImage = v.findViewById(R.id.ivCartImage);
            tvName = v.findViewById(R.id.tvCartName);
            tvPrice = v.findViewById(R.id.tvCartPrice);
            tvQty = v.findViewById(R.id.tvCartQty);
            btnMinus = v.findViewById(R.id.btnMinus);
            btnPlus = v.findViewById(R.id.btnPlus);
        }
    }
}