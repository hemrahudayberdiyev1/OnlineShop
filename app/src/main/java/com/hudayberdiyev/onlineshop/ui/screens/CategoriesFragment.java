package com.hudayberdiyev.onlineshop.ui.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.hudayberdiyev.onlineshop.MainActivity;
import com.hudayberdiyev.onlineshop.ui.adapter.CategoryAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.Arrays;
import java.util.List;

public class CategoriesFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        ShopViewModel viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 16);

        TextView title = new TextView(requireContext());
        title.setText("Каталог");
        title.setTextSize(24f);
        title.setPadding(8, 0, 0, 20);
        root.addView(title);

        RecyclerView rv = new RecyclerView(requireContext());
        rv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rv.setLayoutManager(new GridLayoutManager(requireContext(), 3));

        List<CategoryAdapter.CategoryItem> items = Arrays.asList(
                new CategoryAdapter.CategoryItem("Все", "https://images.unsplash.com/photo-1472851294608-062f824d29cc?w=300"),
                new CategoryAdapter.CategoryItem("Футболки", "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=300"),
                new CategoryAdapter.CategoryItem("Рубашки", "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=300"),
                new CategoryAdapter.CategoryItem("Носки", "https://images.unsplash.com/photo-1586350977771-b3b0abd50c82?w=300"),
                new CategoryAdapter.CategoryItem("Телефоны", "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=300"),
                new CategoryAdapter.CategoryItem("Ноутбуки", "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=300"),
                new CategoryAdapter.CategoryItem("Сумки", "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=300"),
                new CategoryAdapter.CategoryItem("Одежда", "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=300"),
                new CategoryAdapter.CategoryItem("Обувь", "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=300"),
                new CategoryAdapter.CategoryItem("Аксессуары", "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=300"),
                new CategoryAdapter.CategoryItem("Дом", "https://images.unsplash.com/photo-1513506003901-1e6a229e2d15?w=300"),
                new CategoryAdapter.CategoryItem("Спорт", "https://images.unsplash.com/photo-1517836357463-d25dfeac3438?w=300")
        );

        rv.setAdapter(new CategoryAdapter(items, cat -> {
            viewModel.setCategoryFilter(cat.name);
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).switchToHomeTab();
            }
        }));

        root.addView(rv);
        return root;
    }
}