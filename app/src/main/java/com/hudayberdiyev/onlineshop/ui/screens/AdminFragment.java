package com.hudayberdiyev.onlineshop.ui.screens;

import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.hudayberdiyev.onlineshop.MainActivity;
import com.hudayberdiyev.onlineshop.R;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.ui.adapter.OrderAdapter;
import com.hudayberdiyev.onlineshop.ui.viewmodel.ShopViewModel;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminFragment extends Fragment {
    private static final Locale RU_LOCALE = new Locale("ru", "RU");

    private ShopViewModel viewModel;
    private String pickedBase64Image = null;
    private TextView tvPhotoStatusInDialog = null;

    private final ActivityResultLauncher<String> pickProductImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handlePickedImage);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        MaterialButton btnAddProduct = view.findViewById(R.id.btnAdminAddProduct);
        MaterialButton btnSeedDemo = view.findViewById(R.id.btnAdminSeedDemo);
        MaterialButton btnFindReturn = view.findViewById(R.id.btnAdminFindReturn);
        RecyclerView rvOrders = view.findViewById(R.id.rvAdminOrders);

        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOrders.setItemAnimator(null);

        OrderAdapter adapter = new OrderAdapter(true, this::changeOrderStatus, this::showStatusPickerDialog);
        rvOrders.setAdapter(adapter);

        viewModel.getOrders().observe(getViewLifecycleOwner(), list ->
                adapter.submitList(list != null ? new ArrayList<>(list) : new ArrayList<>()));

        btnAddProduct.setOnClickListener(v -> showAddProductDialog());

        btnSeedDemo.setOnClickListener(v -> viewModel.getShopRepo().seedDemoCatalog(
                () -> Toast.makeText(requireContext(), "Демо-каталог загружен (33 товара)", Toast.LENGTH_SHORT).show(),
                err -> Toast.makeText(requireContext(), "Ошибка: " + err, Toast.LENGTH_LONG).show()
        ));

        btnFindReturn.setOnClickListener(v -> showFindReturnByOrderNumberDialog());
    }

    private void showFindReturnByOrderNumberDialog() {
        EditText etOrderNum = new EditText(requireContext());
        etOrderNum.setHint("Например: A1B2C3 или RET-A1B2C3");
        etOrderNum.setPadding(48, 28, 48, 20);

        new AlertDialog.Builder(requireContext())
                .setTitle("Поиск возврата по № заказа")
                .setMessage("Введите номер заказа или код заявки на возврат:")
                .setView(etOrderNum)
                .setPositiveButton("Найти", (d, w) -> {
                    String query = etOrderNum.getText().toString().trim()
                            .replace("#", "")
                            .replace("RET-", "")
                            .replace("ret-", "")
                            .toUpperCase(Locale.ROOT);
                    if (query.isEmpty()) {
                        Toast.makeText(requireContext(), "Введите номер заказа", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    findAndProcessReturn(query);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void findAndProcessReturn(String shortQuery) {
        List<Order> orders = viewModel.getOrders().getValue();
        if (orders == null || orders.isEmpty()) {
            Toast.makeText(requireContext(), "Список заказов пуст", Toast.LENGTH_SHORT).show();
            return;
        }

        Order matched = null;
        for (Order o : orders) {
            if (o.getId() != null && o.getId().toUpperCase(Locale.ROOT).startsWith(shortQuery)) {
                matched = o;
                break;
            }
            if (o.getReturnCode() != null && o.getReturnCode().toUpperCase(Locale.ROOT).contains(shortQuery)) {
                matched = o;
                break;
            }
        }

        if (matched == null) {
            Toast.makeText(requireContext(), "Заказ #" + shortQuery + " не найден", Toast.LENGTH_LONG).show();
            return;
        }

        Order found = matched;
        String shortId = found.getId().length() > 6
                ? found.getId().substring(0, 6).toUpperCase(Locale.ROOT) : found.getId();
        String sumStr = String.format(RU_LOCALE, "%.2f BYN", found.getTotal());
        String card = (found.getRefundCard() != null && !found.getRefundCard().isEmpty())
                ? found.getRefundCard()
                : (found.getPaymentMethod() != null ? found.getPaymentMethod() : "Карта оплаты");
        String reason = (found.getReturnReason() != null && !found.getReturnReason().isEmpty())
                ? found.getReturnReason() : "Не указана";

        String info = "Клиент: " + (found.getUserEmail() != null ? found.getUserEmail() : "—")
                + "\nТекущий статус: " + found.getStatus()
                + "\nСумма возврата: " + sumStr
                + "\nКарта возврата: " + card
                + "\nПричина: " + reason;

        new AlertDialog.Builder(requireContext())
                .setTitle("Возврат по заказу #" + shortId)
                .setMessage(info)
                .setPositiveButton("Вернуть на карту", (d, w) -> changeOrderStatus(found, "Возврат выполнен"))
                .setNeutralButton("Отклонить", (d, w) -> changeOrderStatus(found, "Возврат отклонён"))
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private void showStatusPickerDialog(Order order) {
        String[] statuses = {
                "Принят на заказ",
                "Одобрен",
                "В пути",
                "Доставлен в пункт выдачи",
                "Получен",
                "Запрос на возврат",
                "Возврат выполнен",
                "Возврат отклонён"
        };
        new AlertDialog.Builder(requireContext())
                .setTitle("Выберите статус заказа")
                .setItems(statuses, (d, which) -> changeOrderStatus(order, statuses[which]))
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void changeOrderStatus(Order order, String newStatus) {
        if (order == null || order.getId() == null || order.getId().trim().isEmpty()) {
            Toast.makeText(requireContext(), "Ошибка: не найден ID заказа", Toast.LENGTH_LONG).show();
            return;
        }
        viewModel.getShopRepo().updateOrderStatus(
                order.getId(),
                newStatus,
                () -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Статус заказа: " + newStatus, Toast.LENGTH_SHORT).show();
                    }
                },
                err -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Ошибка обновления: " + err, Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void showAddProductDialog() {
        pickedBase64Image = null;

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 12);

        EditText etName = new EditText(requireContext());
        etName.setHint("Название товара");

        EditText etDesc = new EditText(requireContext());
        etDesc.setHint("Описание");

        EditText etPrice = new EditText(requireContext());
        etPrice.setHint("Цена (BYN)");
        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        EditText etCat = new EditText(requireContext());
        etCat.setHint("Категория (Футболки, Телефоны, Обувь...)");

        MaterialButton btnPickImg = new MaterialButton(requireContext());
        btnPickImg.setText("Выбрать фото из галереи");

        tvPhotoStatusInDialog = new TextView(requireContext());
        tvPhotoStatusInDialog.setText("Фото не выбрано");
        tvPhotoStatusInDialog.setPadding(0, 8, 0, 8);

        btnPickImg.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).ignoreNextRestartReset();
            }
            pickProductImageLauncher.launch("image/*");
        });

        layout.addView(etName);
        layout.addView(etDesc);
        layout.addView(etPrice);
        layout.addView(etCat);
        layout.addView(btnPickImg);
        layout.addView(tvPhotoStatusInDialog);

        new AlertDialog.Builder(requireContext())
                .setTitle("Новый товар")
                .setView(layout)
                .setPositiveButton("Сохранить", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    String desc = etDesc.getText().toString().trim();
                    String priceStr = etPrice.getText().toString().trim();
                    String cat = etCat.getText().toString().trim();

                    if (name.isEmpty() || priceStr.isEmpty() || cat.isEmpty()) {
                        Toast.makeText(requireContext(), "Заполните название, цену и категорию", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double price;
                    try {
                        price = Double.parseDouble(priceStr.replace(',', '.'));
                    } catch (NumberFormatException e) {
                        Toast.makeText(requireContext(), "Некорректная цена", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String imageUrl = pickedBase64Image != null
                            ? pickedBase64Image
                            : "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600";

                    Product product = new Product(null, name, desc, price, cat, imageUrl, true);
                    viewModel.getShopRepo().addProduct(product,
                            () -> Toast.makeText(requireContext(), "Товар добавлен!", Toast.LENGTH_SHORT).show(),
                            err -> Toast.makeText(requireContext(), "Ошибка: " + err, Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void handlePickedImage(Uri uri) {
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

            int maxDim = 500;
            int w = bitmap.getWidth(), h = bitmap.getHeight();
            if (w > maxDim || h > maxDim) {
                float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
                bitmap = Bitmap.createScaledBitmap(bitmap, Math.round(w * ratio), Math.round(h * ratio), true);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            pickedBase64Image = "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

            if (tvPhotoStatusInDialog != null) {
                tvPhotoStatusInDialog.setText("Фото выбрано ✓");
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Ошибка загрузки фото: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}