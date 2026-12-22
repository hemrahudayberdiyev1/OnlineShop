package com.hudayberdiyev.onlineshop.ui.screens;

import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.data.repository.AiLensService;
import com.hudayberdiyev.onlineshop.ui.adapter.ProductAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.util.List;

public class AiLensFragment extends Fragment {
    private final AiLensService aiService = new AiLensService();
    private ShopViewModel viewModel;
    private ImageView ivPreview;
    private ProgressBar progressBar;
    private TextView tvResult;
    private TextView tvRecTitle;
    private RecyclerView rvRecommendations;
    private ProductAdapter productAdapter;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::processSelectedUri);

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    runAnalysis(bitmap);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_ai_lens, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        ivPreview = view.findViewById(R.id.ivPreview);
        progressBar = view.findViewById(R.id.progressAi);
        tvResult = view.findViewById(R.id.tvAiResult);
        tvRecTitle = view.findViewById(R.id.tvAiRecTitle);
        rvRecommendations = view.findViewById(R.id.rvAiRecommendations);
        MaterialButton btnCamera = view.findViewById(R.id.btnTakePhoto);
        MaterialButton btnPick = view.findViewById(R.id.btnPickPhoto);

        rvRecommendations.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        productAdapter = new ProductAdapter(
                this::openProductDetail,
                this::handleAddToCart,
                this::handleToggleFavorite
        );
        rvRecommendations.setAdapter(productAdapter);

        viewModel.getFavorites().observe(getViewLifecycleOwner(), productAdapter::setFavoriteIds);

        btnCamera.setOnClickListener(v -> takePhotoLauncher.launch(null));
        btnPick.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
    }

    private void processSelectedUri(Uri uri) {
        if (uri == null) return;
        try {
            Bitmap bitmap;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.Source source = ImageDecoder.createSource(requireContext().getContentResolver(), uri);
                bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, src) ->
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE));
            } else {
                bitmap = MediaStore.Images.Media.getBitmap(requireContext().getContentResolver(), uri);
            }
            runAnalysis(bitmap);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Не удалось открыть фото: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void runAnalysis(Bitmap bitmap) {
        ivPreview.setImageBitmap(bitmap);
        progressBar.setVisibility(View.VISIBLE);
        tvResult.setText("Ищу похожие товары по фото...");
        tvRecTitle.setVisibility(View.GONE);
        rvRecommendations.setVisibility(View.GONE);

        List<Product> catalog = viewModel.getAllCatalogProducts();
        aiService.analyzeProductImage(requireContext(), bitmap, catalog,
                result -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    tvResult.setText(result.message);

                    if (result.recognized && !result.recommendations.isEmpty()) {
                        tvRecTitle.setVisibility(View.VISIBLE);
                        rvRecommendations.setVisibility(View.VISIBLE);
                        productAdapter.submitList(result.recommendations);
                    } else {
                        tvRecTitle.setVisibility(View.GONE);
                        rvRecommendations.setVisibility(View.GONE);
                    }
                },
                err -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    tvResult.setText(err);
                });
    }

    private void openProductDetail(Product p) {
        if (p == null || p.getId() == null) return;
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ProductDetailFragment.newInstance(p))
                .addToBackStack(null)
                .commit();
    }

    private void handleToggleFavorite(Product p) {
        if (viewModel.getCurrentUser().getValue() == null) {
            Toast.makeText(requireContext(), "Войдите в аккаунт", Toast.LENGTH_SHORT).show();
            viewModel.exitGuestMode();
            return;
        }
        viewModel.toggleFavorite(p.getId(),
                err -> Toast.makeText(requireContext(), "Ошибка избранного: " + err, Toast.LENGTH_LONG).show());
    }

    private void handleAddToCart(Product p) {
        if (Boolean.TRUE.equals(viewModel.getIsAdmin().getValue())) {
            openProductDetail(p);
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