package com.hudayberdiyev.onlineshop.ui.screens;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseUser;
import com.hudayberdiyev.onlineshop.MainActivity;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.ui.adapter.ProductAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.ArrayList;

public class CatalogFragment extends Fragment {
    private ShopViewModel viewModel;
    private EditText etSearch;
    private boolean isUpdatingChips = false;

    private final ActivityResultLauncher<Intent> voiceSearchLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    ArrayList<String> matches = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (matches != null && !matches.isEmpty() && etSearch != null) {
                        etSearch.setText(matches.get(0));
                        etSearch.setSelection(matches.get(0).length());
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_catalog, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        ImageButton btnChat = view.findViewById(R.id.btnOpenChat);
        etSearch = view.findViewById(R.id.etSearch);
        ImageButton btnClear = view.findViewById(R.id.btnClearSearch);
        ImageButton btnVoice = view.findViewById(R.id.btnVoiceSearch);
        ImageButton btnAiCamera = view.findViewById(R.id.btnAiCamera);
        MaterialButton btnSort = view.findViewById(R.id.btnSortPrice);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupCategories);
        TextView tvEmpty = view.findViewById(R.id.tvEmptyCatalog);
        chipGroup.setSingleLine(true);

        RecyclerView rv = view.findViewById(R.id.rvProducts);
        rv.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rv.setHasFixedSize(true);
        rv.setItemAnimator(null);

        ProductAdapter adapter = new ProductAdapter(
                this::openProductDetailScreen,
                this::handleAddToCart,
                this::handleToggleFavorite
        );
        rv.setAdapter(adapter);

        viewModel.getProducts().observe(getViewLifecycleOwner(), list -> {
            ArrayList<Product> safeList = list != null ? new ArrayList<>(list) : new ArrayList<>();
            adapter.submitList(safeList);
            boolean empty = safeList.isEmpty() && !viewModel.getAllCatalogProducts().isEmpty();
            tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        });
        viewModel.getFavorites().observe(getViewLifecycleOwner(), adapter::setFavoriteIds);

        String savedQuery = viewModel.getSearchQuery();
        if (savedQuery != null && !savedQuery.isEmpty()) {
            etSearch.setText(savedQuery);
            etSearch.setSelection(savedQuery.length());
            btnClear.setVisibility(View.VISIBLE);
        }

        btnClear.setOnClickListener(v -> {
            etSearch.setText("");
            viewModel.setSearchQuery("");
            hideKeyboard();
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                viewModel.setSearchQuery(etSearch.getText().toString());
                hideKeyboard();
                return true;
            }
            return false;
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String text = s != null ? s.toString() : "";
                btnClear.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
                viewModel.setSearchQuery(text);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnChat.setOnClickListener(v -> {
            if (viewModel.getCurrentUser().getValue() == null) {
                Toast.makeText(requireContext(), "Войдите в аккаунт для доступа к чатам", Toast.LENGTH_SHORT).show();
                viewModel.exitGuestMode();
                return;
            }
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new ChatsHubFragment())
                    .addToBackStack(null)
                    .commit();
        });

        btnVoice.setOnClickListener(v -> startVoiceSearch());

        btnAiCamera.setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragmentContainer, new AiLensFragment())
                        .addToBackStack(null)
                        .commit()
        );

        btnSort.setOnClickListener(v -> showSortDialog(btnSort));

        viewModel.getCategories().observe(getViewLifecycleOwner(), cats -> {
            if (cats == null || cats.isEmpty()) return;

            isUpdatingChips = true;
            chipGroup.removeAllViews();

            String current = viewModel.getCategoryFilter();
            for (String cat : cats) {
                Chip chip = new Chip(requireContext());
                chip.setText(cat);
                chip.setCheckable(true);
                chip.setId(View.generateViewId());
                if (cat.equalsIgnoreCase(current)) {
                    chip.setChecked(true);
                }
                chipGroup.addView(chip);
            }
            isUpdatingChips = false;
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (isUpdatingChips) return;
            if (etSearch.getText().length() > 0) {
                etSearch.setText("");
            }
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                if (chip != null) viewModel.setCategoryFilter(chip.getText().toString());
            } else {
                viewModel.setCategoryFilter("Все");
            }
        });
    }

    private void hideKeyboard() {
        if (etSearch == null || getContext() == null) return;
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
        }
        etSearch.clearFocus();
    }

    private void startVoiceSearch() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Назовите товар для поиска...");
        try {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).ignoreNextRestartReset();
            }
            voiceSearchLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), "Голосовой ввод не поддерживается", Toast.LENGTH_SHORT).show();
        }
    }

    private void showSortDialog(MaterialButton btnSort) {
        String[] options = {"По умолчанию", "Сначала дешевле (↑)", "Сначала дороже (↓)"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Сортировка по цене")
                .setSingleChoiceItems(options, viewModel.getSortOrder(), (d, which) -> {
                    viewModel.setSortOrder(which);
                    btnSort.setText(which == 1 ? "↑ Цена" : (which == 2 ? "↓ Цена" : "⇅ Цена"));
                    d.dismiss();
                })
                .show();
    }

    private void handleToggleFavorite(Product p) {
        if (viewModel.getCurrentUser().getValue() == null) {
            Toast.makeText(requireContext(), "Войдите в аккаунт, чтобы добавлять в избранное", Toast.LENGTH_SHORT).show();
            viewModel.exitGuestMode();
            return;
        }
        viewModel.toggleFavorite(p.getId(),
                err -> Toast.makeText(requireContext(), "Ошибка избранного: " + err, Toast.LENGTH_LONG).show());
    }

    private void openProductDetailScreen(Product p) {
        if (p == null || p.getId() == null) return;
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(p))
                .addToBackStack(null)
                .commit();
    }

    private void handleAddToCart(Product p) {
        if (Boolean.TRUE.equals(viewModel.getIsAdmin().getValue())) {
            openProductDetailScreen(p);
            return;
        }
        FirebaseUser user = viewModel.getCurrentUser().getValue();
        if (user == null) {
            Toast.makeText(requireContext(), "Войдите в аккаунт, чтобы добавить товар в корзину", Toast.LENGTH_SHORT).show();
            viewModel.exitGuestMode();
            return;
        }
        viewModel.getShopRepo().addToCart(user.getUid(), p,
                () -> Toast.makeText(requireContext(), "Добавлено в корзину", Toast.LENGTH_SHORT).show());
    }
}