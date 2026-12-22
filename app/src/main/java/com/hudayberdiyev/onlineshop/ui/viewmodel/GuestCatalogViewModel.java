package com.hudayberdiyev.onlineshop.ui.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.data.repository.ShopRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GuestCatalogViewModel extends ViewModel {
    private final ShopRepository repository = new ShopRepository();
    private ListenerRegistration productsListener;

    private final List<Product> allProducts = new ArrayList<>();
    private final MutableLiveData<List<Product>> filteredProducts = new MutableLiveData<>(new ArrayList<>());

    private String currentCategory = "Все";
    private String currentQuery = "";

    public GuestCatalogViewModel() {
        productsListener = repository.listenProducts(false, list -> {
            allProducts.clear();
            allProducts.addAll(list);
            applyFilters();
        });
    }

    public LiveData<List<Product>> getProducts() {
        return filteredProducts;
    }

    public void setCategory(String category) {
        this.currentCategory = category;
        applyFilters();
    }

    public void setSearchQuery(String query) {
        this.currentQuery = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        applyFilters();
    }

    private void applyFilters() {
        List<Product> result = new ArrayList<>();
        for (Product p : allProducts) {
            boolean matchesCategory = "Все".equalsIgnoreCase(currentCategory)
                    || (p.getCategory() != null && p.getCategory().equalsIgnoreCase(currentCategory));
            boolean matchesQuery = currentQuery.isEmpty()
                    || (p.getName() != null && p.getName().toLowerCase(Locale.ROOT).contains(currentQuery))
                    || (p.getDescription() != null && p.getDescription().toLowerCase(Locale.ROOT).contains(currentQuery));
            if (matchesCategory && matchesQuery) {
                result.add(p);
            }
        }
        filteredProducts.setValue(result);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (productsListener != null) {
            productsListener.remove();
        }
    }
}