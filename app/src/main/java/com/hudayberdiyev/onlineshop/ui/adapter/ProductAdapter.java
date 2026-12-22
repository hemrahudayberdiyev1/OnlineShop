package com.hudayberdiyev.onlineshop.ui.adapter;

import android.graphics.Color;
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
import com.hudayberdiyev.onlineshop.data.model.Product;

import java.util.Collections;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

public class ProductAdapter extends ListAdapter<Product, ProductAdapter.VH> {
    private static final Locale RU_LOCALE = new Locale("ru", "RU");

    private final Consumer<Product> onItemClick;
    private final Consumer<Product> onAddToCart;
    private final Consumer<Product> onFavoriteClick;
    private Set<String> favoriteIds = Collections.emptySet();

    public ProductAdapter(Consumer<Product> onItemClick, Consumer<Product> onAddToCart) {
        this(onItemClick, onAddToCart, null);
    }

    public ProductAdapter(Consumer<Product> onItemClick, Consumer<Product> onAddToCart, Consumer<Product> onFavoriteClick) {
        super(DIFF_CALLBACK);
        this.onItemClick = onItemClick;
        this.onAddToCart = onAddToCart;
        this.onFavoriteClick = onFavoriteClick;
    }

    public void setFavoriteIds(Set<String> ids) {
        this.favoriteIds = ids != null ? ids : Collections.emptySet();
        notifyDataSetChanged();
    }

    private static final DiffUtil.ItemCallback<Product> DIFF_CALLBACK = new DiffUtil.ItemCallback<Product>() {
        @Override
        public boolean areItemsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
            return Objects.equals(oldItem.getId(), newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
            return Objects.equals(oldItem.getName(), newItem.getName())
                    && oldItem.getPrice() == newItem.getPrice()
                    && Objects.equals(oldItem.getCategory(), newItem.getCategory())
                    && Objects.equals(oldItem.getImageUrl(), newItem.getImageUrl());
        }
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Product p = getItem(position);
        h.tvCategory.setText(p.getCategory());
        h.tvName.setText(p.getName());
        h.tvPrice.setText(String.format(RU_LOCALE, "%.2f BYN", p.getPrice()));
        h.btnAdd.setText("В корзину");

        Glide.with(h.itemView).load(p.getImageUrl()).centerCrop().into(h.ivImage);

        if (onFavoriteClick == null) {
            h.tvHeart.setVisibility(View.GONE);
        } else {
            h.tvHeart.setVisibility(View.VISIBLE);
            boolean isFav = p.getId() != null && favoriteIds.contains(p.getId());
            h.tvHeart.setText(isFav ? "♥" : "♡");
            h.tvHeart.setTextColor(isFav ? Color.parseColor("#FF4D6D") : Color.WHITE);
            h.tvHeart.setOnClickListener(v -> onFavoriteClick.accept(p));
        }

        h.itemView.setOnClickListener(v -> onItemClick.accept(p));
        h.btnAdd.setOnClickListener(v -> onAddToCart.accept(p));
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivImage;
        TextView tvHeart, tvCategory, tvName, tvPrice;
        MaterialButton btnAdd;

        VH(@NonNull View v) {
            super(v);
            ivImage = v.findViewById(R.id.ivProductImage);
            tvHeart = v.findViewById(R.id.tvFavoriteHeart);
            tvCategory = v.findViewById(R.id.tvProductCategory);
            tvName = v.findViewById(R.id.tvProductName);
            tvPrice = v.findViewById(R.id.tvProductPrice);
            btnAdd = v.findViewById(R.id.btnAddToCart);
        }
    }
}