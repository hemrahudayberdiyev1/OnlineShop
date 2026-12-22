package com.hudayberdiyev.onlineshop.ui.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseUser;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.ui.adapter.ProductAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class FavoritesFragment extends Fragment {
    private ShopViewModel viewModel;
    private ProductAdapter adapter;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 16);

        TextView title = new TextView(requireContext());
        title.setText("Избранное");
        title.setTextSize(24f);
        title.setPadding(8, 0, 0, 16);
        root.addView(title);

        tvEmpty = new TextView(requireContext());
        tvEmpty.setText("В избранном пока нет товаров.\nНажмите ♡ на карточке товара, чтобы добавить.");
        tvEmpty.setTextSize(15f);
        tvEmpty.setPadding(8, 24, 8, 24);
        root.addView(tvEmpty);

        RecyclerView rv = new RecyclerView(requireContext());
        rv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rv.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rv.setItemAnimator(null);

        adapter = new ProductAdapter(
                p -> requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(p))
                        .addToBackStack(null)
                        .commit(),
                p -> {
                    FirebaseUser user = viewModel.getCurrentUser().getValue();
                    if (user != null) {
                        viewModel.getShopRepo().addToCart(user.getUid(), p,
                                () -> Toast.makeText(requireContext(), "Добавлено в корзину", Toast.LENGTH_SHORT).show());
                    }
                },
                p -> viewModel.toggleFavorite(p.getId(),
                        err -> Toast.makeText(requireContext(), "Ошибка: " + err, Toast.LENGTH_LONG).show())
        );
        rv.setAdapter(adapter);
        root.addView(rv);

        viewModel.getFavorites().observe(getViewLifecycleOwner(), ids -> refreshList(ids));
        viewModel.getProducts().observe(getViewLifecycleOwner(), ignored -> refreshList(viewModel.getFavorites().getValue()));

        return root;
    }

    private void refreshList(Set<String> favIds) {
        adapter.setFavoriteIds(favIds);
        List<Product> favProducts = new ArrayList<>();
        if (favIds != null && !favIds.isEmpty()) {
            for (Product p : viewModel.getAllCatalogProducts()) {
                if (p.getId() != null && favIds.contains(p.getId())) {
                    favProducts.add(p);
                }
            }
        }
        adapter.submitList(favProducts);
        tvEmpty.setVisibility(favProducts.isEmpty() ? View.VISIBLE : View.GONE);
    }
}