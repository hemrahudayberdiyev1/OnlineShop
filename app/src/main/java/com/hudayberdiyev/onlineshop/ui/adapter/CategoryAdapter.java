package com.hudayberdiyev.onlineshop.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.hudayberdiyev.onlineshop.R;

import java.util.List;
import java.util.function.Consumer;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {

    public static class CategoryItem {
        public final String name;
        public final String imageUrl;

        public CategoryItem(String name, String imageUrl) {
            this.name = name;
            this.imageUrl = imageUrl;
        }
    }

    private final List<CategoryItem> items;
    private final Consumer<CategoryItem> onClick;

    public CategoryAdapter(List<CategoryItem> items, Consumer<CategoryItem> onClick) {
        this.items = items;
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        CategoryItem item = items.get(position);
        h.tvTitle.setText(item.name);
        Glide.with(h.itemView).load(item.imageUrl).centerCrop().into(h.ivImage);
        h.itemView.setOnClickListener(v -> onClick.accept(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle;
        ImageView ivImage;

        VH(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvCatTitle);
            ivImage = v.findViewById(R.id.ivCatImage);
        }
    }
}