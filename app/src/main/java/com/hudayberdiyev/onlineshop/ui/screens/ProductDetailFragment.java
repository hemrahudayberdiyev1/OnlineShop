package com.hudayberdiyev.onlineshop.ui.screens;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.hudayberdiyev.onlineshop.MainActivity;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.data.model.Review;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ProductDetailFragment extends Fragment {
    private static final Locale RU_LOCALE = new Locale("ru", "RU");

    private static final String ARG_ID = "id";
    private static final String ARG_NAME = "name";
    private static final String ARG_DESC = "desc";
    private static final String ARG_PRICE = "price";
    private static final String ARG_CAT = "cat";
    private static final String ARG_IMG = "img";

    private ShopViewModel viewModel;
    private ListenerRegistration reviewsListener;
    private boolean userReviewPrefilled = false;

    public static ProductDetailFragment newInstance(Product p) {
        ProductDetailFragment f = new ProductDetailFragment();
        Bundle b = new Bundle();
        b.putString(ARG_ID, p.getId());
        b.putString(ARG_NAME, p.getName());
        b.putString(ARG_DESC, p.getDescription());
        b.putDouble(ARG_PRICE, p.getPrice());
        b.putString(ARG_CAT, p.getCategory());
        b.putString(ARG_IMG, p.getImageUrl());
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_product_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        Bundle args = getArguments();
        if (args == null || args.getString(ARG_ID) == null) {
            requireActivity().getSupportFragmentManager().popBackStack();
            return;
        }

        Product product = new Product(
                args.getString(ARG_ID),
                args.getString(ARG_NAME, "Товар"),
                args.getString(ARG_DESC, "Описание отсутствует"),
                args.getDouble(ARG_PRICE, 0.0),
                args.getString(ARG_CAT, ""),
                args.getString(ARG_IMG, ""),
                true
        );

        MaterialButton btnBack = view.findViewById(R.id.btnDetailBack);
        MaterialButton btnFav = view.findViewById(R.id.btnDetailFavorite);
        ImageView ivImage = view.findViewById(R.id.ivDetailImage);
        TextView tvCategory = view.findViewById(R.id.tvDetailCategory);
        TextView tvRating = view.findViewById(R.id.tvDetailRating);
        TextView tvName = view.findViewById(R.id.tvDetailName);
        TextView tvPrice = view.findViewById(R.id.tvDetailPrice);
        TextView tvDeliveryInfo = view.findViewById(R.id.tvDetailDeliveryInfo);
        TextView tvDesc = view.findViewById(R.id.tvDetailDescription);
        MaterialButton btnBuyNow = view.findViewById(R.id.btnDetailBuyNow);
        MaterialButton btnAction = view.findViewById(R.id.btnDetailAction);

        TextView tvReviewLocked = view.findViewById(R.id.tvReviewLockedNotice);
        LinearLayout layoutReviewForm = view.findViewById(R.id.layoutReviewForm);
        RatingBar ratingInput = view.findViewById(R.id.ratingBarInput);
        TextInputEditText etComment = view.findViewById(R.id.etReviewComment);
        MaterialButton btnSubmitReview = view.findViewById(R.id.btnSubmitReview);
        TextView tvReviewsHeader = view.findViewById(R.id.tvReviewsHeader);
        LinearLayout reviewsContainer = view.findViewById(R.id.layoutReviewsContainer);

        btnBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        Glide.with(this).load(product.getImageUrl()).centerCrop().into(ivImage);
        tvCategory.setText(product.getCategory());
        tvName.setText(product.getName());
        tvPrice.setText(String.format(RU_LOCALE, "%.2f BYN", product.getPrice()));
        tvDeliveryInfo.setText("Бесплатная доставка в пункт выдачи");
        tvDesc.setText(product.getDescription());

        viewModel.getFavorites().observe(getViewLifecycleOwner(), favs -> {
            boolean isFav = favs != null && favs.contains(product.getId());
            btnFav.setText(isFav ? "♥" : "♡");
            btnFav.setTextColor(isFav ? Color.parseColor("#FF4D6D") : Color.GRAY);
        });

        btnFav.setOnClickListener(v -> {
            if (viewModel.getCurrentUser().getValue() == null) {
                Toast.makeText(requireContext(), "Войдите в аккаунт", Toast.LENGTH_SHORT).show();
                viewModel.exitGuestMode();
                return;
            }
            viewModel.toggleFavorite(product.getId(),
                    err -> Toast.makeText(requireContext(), "Ошибка избранного: " + err, Toast.LENGTH_LONG).show());
        });

        boolean isAdmin = Boolean.TRUE.equals(viewModel.getIsAdmin().getValue());
        if (isAdmin) {
            btnBuyNow.setVisibility(View.GONE);
            btnAction.setText("Удалить товар");
            btnAction.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                    .setTitle("Удаление товара")
                    .setMessage("Вы точно хотите удалить товар «" + product.getName() + "»?")
                    .setPositiveButton("Удалить", (d, w) ->
                            viewModel.getShopRepo().deleteProduct(product.getId(), () -> {
                                if (isAdded()) {
                                    Toast.makeText(requireContext(), "Товар удалён", Toast.LENGTH_SHORT).show();
                                    requireActivity().getSupportFragmentManager().popBackStack();
                                }
                            }))
                    .setNegativeButton("Отмена", null)
                    .show());
        } else {
            btnBuyNow.setVisibility(View.VISIBLE);
            btnBuyNow.setOnClickListener(v -> {
                FirebaseUser user = viewModel.getCurrentUser().getValue();
                if (user == null) {
                    Toast.makeText(requireContext(), "Войдите в аккаунт", Toast.LENGTH_SHORT).show();
                    viewModel.exitGuestMode();
                    return;
                }
                viewModel.getShopRepo().addToCart(user.getUid(), product, () -> {
                    if (requireActivity() instanceof MainActivity) {
                        ((MainActivity) requireActivity()).openCartTab();
                    }
                });
            });

            btnAction.setText("В корзину");
            btnAction.setOnClickListener(v -> {
                FirebaseUser user = viewModel.getCurrentUser().getValue();
                if (user == null) {
                    Toast.makeText(requireContext(), "Войдите в аккаунт", Toast.LENGTH_SHORT).show();
                    viewModel.exitGuestMode();
                    return;
                }
                viewModel.getShopRepo().addToCart(user.getUid(), product,
                        () -> Toast.makeText(requireContext(), "Добавлено в корзину", Toast.LENGTH_SHORT).show());
            });
        }

        viewModel.getOrders().observe(getViewLifecycleOwner(), orders -> {
            if (isAdmin) {
                layoutReviewForm.setVisibility(View.GONE);
                tvReviewLocked.setVisibility(View.GONE);
                return;
            }
            boolean received = hasReceivedProduct(orders, product);
            layoutReviewForm.setVisibility(received ? View.VISIBLE : View.GONE);
            tvReviewLocked.setVisibility(received ? View.GONE : View.VISIBLE);
        });

        btnSubmitReview.setOnClickListener(v -> {
            FirebaseUser user = viewModel.getCurrentUser().getValue();
            if (user == null) return;

            String comment = etComment.getText() != null ? etComment.getText().toString().trim() : "";
            float stars = Math.max(1f, ratingInput.getRating());
            if (comment.isEmpty()) {
                Toast.makeText(requireContext(), "Напишите текст отзыва", Toast.LENGTH_SHORT).show();
                return;
            }

            String author = (user.getDisplayName() != null && !user.getDisplayName().isEmpty())
                    ? user.getDisplayName() : "Покупатель";
            Review review = new Review(user.getUid(), author, stars, comment, Timestamp.now());

            viewModel.getShopRepo().saveReview(product.getId(), review,
                    () -> Toast.makeText(requireContext(), "Оценка и отзыв сохранены!", Toast.LENGTH_SHORT).show(),
                    err -> Toast.makeText(requireContext(), "Ошибка отзыва: " + err, Toast.LENGTH_LONG).show());
        });

        reviewsListener = viewModel.getShopRepo().listenReviews(product.getId(), reviews -> {
            if (!isAdded()) return;
            reviewsContainer.removeAllViews();

            if (reviews == null || reviews.isEmpty()) {
                tvRating.setText("★ Нет оценок");
                tvReviewsHeader.setText("Отзывы покупателей (0):");
                TextView empty = new TextView(requireContext());
                empty.setText("Пока нет отзывов.");
                empty.setPadding(0, 8, 0, 16);
                reviewsContainer.addView(empty);
                return;
            }

            FirebaseUser currentUser = viewModel.getCurrentUser().getValue();
            float sum = 0f;
            for (Review r : reviews) {
                sum += r.getRating();
                if (!userReviewPrefilled && currentUser != null && currentUser.getUid().equals(r.getUserId())) {
                    userReviewPrefilled = true;
                    ratingInput.setRating(r.getRating());
                    etComment.setText(r.getComment());
                    btnSubmitReview.setText("Изменить отзыв");
                }
            }

            float avg = sum / reviews.size();
            tvRating.setText(String.format(RU_LOCALE, "★ %.1f (%d)", avg, reviews.size()));
            tvReviewsHeader.setText("Отзывы покупателей (" + reviews.size() + "):");

            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            for (Review r : reviews) {
                MaterialCardView card = new MaterialCardView(requireContext());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, 14);
                card.setLayoutParams(lp);
                card.setRadius(24f);
                card.setCardElevation(2f);

                LinearLayout box = new LinearLayout(requireContext());
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(28, 22, 28, 22);

                String dateStr = r.getCreatedAt() != null ? sdf.format(r.getCreatedAt().toDate()) : "";
                String starsStr = buildStars(Math.round(r.getRating()));

                TextView header = new TextView(requireContext());
                header.setText(r.getUserName() + "  •  " + starsStr + "  " + dateStr);
                header.setTextSize(14f);

                TextView body = new TextView(requireContext());
                body.setText(r.getComment());
                body.setTextSize(15f);
                body.setPadding(0, 8, 0, 0);

                box.addView(header);
                box.addView(body);

                if (r.getAdminReply() != null && !r.getAdminReply().trim().isEmpty()) {
                    TextView tvReply = new TextView(requireContext());
                    tvReply.setText("Ответ магазина (Админ):\n" + r.getAdminReply());
                    tvReply.setTextSize(13.5f);
                    tvReply.setTextColor(Color.parseColor("#6A1B9A"));
                    tvReply.setBackgroundColor(Color.parseColor("#1A9C27B0"));
                    tvReply.setPadding(20, 14, 20, 14);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.setMargins(0, 14, 0, 0);
                    tvReply.setLayoutParams(rlp);
                    box.addView(tvReply);
                }

                if (isAdmin && r.getId() != null) {
                    MaterialButton btnReply = new MaterialButton(requireContext());
                    btnReply.setText((r.getAdminReply() != null && !r.getAdminReply().isEmpty())
                            ? "Изменить ответ" : "Ответить на отзыв");
                    LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    blp.setMargins(0, 12, 0, 0);
                    btnReply.setLayoutParams(blp);
                    btnReply.setOnClickListener(v -> showAdminReplyDialog(product.getId(), r));
                    box.addView(btnReply);
                }

                card.addView(box);
                reviewsContainer.addView(card);
            }
        });
    }

    private void showAdminReplyDialog(String productId, Review review) {
        EditText etReply = new EditText(requireContext());
        etReply.setHint("Введите ответ от имени магазина...");
        if (review.getAdminReply() != null) {
            etReply.setText(review.getAdminReply());
        }
        etReply.setPadding(40, 28, 40, 28);

        new AlertDialog.Builder(requireContext())
                .setTitle("Ответ на отзыв (" + review.getUserName() + ")")
                .setView(etReply)
                .setPositiveButton("Отправить", (d, w) -> {
                    String text = etReply.getText().toString().trim();
                    if (text.isEmpty()) {
                        Toast.makeText(requireContext(), "Введите текст ответа", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    viewModel.getShopRepo().replyToReview(productId, review.getId(), text,
                            () -> Toast.makeText(requireContext(), "Ответ опубликован!", Toast.LENGTH_SHORT).show(),
                            err -> Toast.makeText(requireContext(), "Ошибка: " + err, Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private boolean hasReceivedProduct(List<Order> orders, Product product) {
        if (orders == null || product == null) return false;
        for (Order o : orders) {
            String st = o.getStatus() != null ? o.getStatus().trim() : "";
            boolean isReceived = "Получен".equalsIgnoreCase(st);
            if (isReceived && o.getItems() != null) {
                for (CartItem item : o.getItems()) {
                    boolean idMatch = product.getId() != null && product.getId().equals(item.getProductId());
                    boolean nameMatch = product.getName() != null && product.getName().equalsIgnoreCase(item.getName());
                    if (idMatch || nameMatch) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private String buildStars(int count) {
        int safe = Math.max(1, Math.min(5, count));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < safe; i++) sb.append('★');
        for (int i = safe; i < 5; i++) sb.append('☆');
        return sb.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (reviewsListener != null) reviewsListener.remove();
    }
}