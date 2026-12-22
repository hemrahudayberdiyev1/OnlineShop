package com.hudayberdiyev.onlineshop.data.repository;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.hudayberdiyev.onlineshop.data.model.Product;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class AiLensService {

    private static final String API_URL = "https://text.pollinations.ai/openai";
    private static final String[] CLOUD_MODELS = {"gemini", "openai-large"};

    private static final List<String> NON_SHOP_KEYWORDS = Arrays.asList(
            "umbrella", "parasol", "toy", "plush", "stuffed", "teddy", "doll", "bear",
            "animal", "dog", "cat", "bird", "pet", "food", "fruit", "vegetable", "dish",
            "meal", "drink", "coffee", "car", "vehicle", "truck", "bus", "plant", "tree",
            "flower", "grass", "sky", "cloud", "building", "house", "water", "sea", "mountain"
    );

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static class AnalysisResult {
        public final boolean recognized;
        public final String message;
        public final List<Product> recommendations;

        public AnalysisResult(boolean recognized, String message, List<Product> recommendations) {
            this.recognized = recognized;
            this.message = message;
            this.recommendations = recommendations;
        }
    }

    public void analyzeProductImage(Context context, Bitmap srcBitmap, List<Product> catalog,
                                    Consumer<AnalysisResult> onSuccess, Consumer<String> onError) {
        if (srcBitmap == null) {
            onError.accept("Ошибка: изображение не выбрано.");
            return;
        }

        // Гарантируем программный Bitmap (защита от краша HARDWARE-bitmap на Android 9+)
        Bitmap safeBitmap = (srcBitmap.getConfig() == Bitmap.Config.HARDWARE)
                ? srcBitmap.copy(Bitmap.Config.ARGB_8888, false)
                : srcBitmap;

        String dominantColor = detectDominantColor(safeBitmap);

        executor.execute(() -> {
            // 1. Пытаемся проанализировать через облачную Vision-модель
            String base64Image = bitmapToBase64(safeBitmap);
            for (String model : CLOUD_MODELS) {
                try {
                    String rawJson = callCloudVision(base64Image, model);
                    AnalysisResult cloudResult = parseCloudResponse(rawJson, dominantColor, catalog);
                    if (cloudResult != null) {
                        mainHandler.post(() -> onSuccess.accept(cloudResult));
                        return;
                    }
                } catch (Exception ignored) {
                    // Пробуем следующую модель или переходим на локальный визуальный поиск
                }
            }

            // 2. Резервный локальный визуальный поиск (ML Kit + анализ цвета) — работает всегда
            mainHandler.post(() -> runLocalVisualSearch(safeBitmap, dominantColor, catalog, onSuccess, onError));
        });
    }

    private String callCloudVision(String base64Image, String model) throws Exception {
        URL url = new URL(API_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setDoOutput(true);

        String prompt = "Ты визуальный поиск маркетплейса (как WB/Ozon). Определи главный предмет на фото.\n"
                + "Категории магазина: Футболки, Рубашки, Носки, Телефоны, Ноутбуки, Сумки, Одежда, Обувь, Аксессуары, Дом, Спорт.\n"
                + "Компьютер, мышка, клавиатура или монитор -> категория 'Ноутбуки'.\n"
                + "Зонт, игрушка, еда, животное, машина или предмет не из категорий -> recognized: false.\n"
                + "Ответь СТРОГО JSON без markdown:\n"
                + "{\"recognized\": true/false, \"item_name\": \"название по-русски\", \"category\": \"категория или пусто\", \"material\": \"материалы по-русски\", \"color\": \"основной цвет по-русски\"}";

        JSONObject textPart = new JSONObject();
        textPart.put("type", "text");
        textPart.put("text", prompt);

        JSONObject imageUrlObj = new JSONObject();
        imageUrlObj.put("url", "data:image/jpeg;base64," + base64Image);

        JSONObject imagePart = new JSONObject();
        imagePart.put("type", "image_url");
        imagePart.put("image_url", imageUrlObj);

        JSONArray content = new JSONArray();
        content.put(textPart);
        content.put(imagePart);

        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", content);

        JSONArray messages = new JSONArray();
        messages.put(message);

        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("messages", messages);
        body.put("temperature", 0.1);
        body.put("max_tokens", 280);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new Exception("HTTP " + code);
        }

        InputStream is = conn.getInputStream();
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();

        JSONObject root = new JSONObject(sb.toString());
        return root.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
    }

    private AnalysisResult parseCloudResponse(String rawText, String fallbackColor, List<Product> catalog) {
        try {
            int start = rawText.indexOf('{');
            int end = rawText.lastIndexOf('}');
            if (start == -1 || end == -1) return null;

            JSONObject obj = new JSONObject(rawText.substring(start, end + 1));
            boolean recognized = obj.optBoolean("recognized", false);
            String itemName = obj.optString("item_name", "Неизвестный предмет");
            String category = obj.optString("category", "").trim();
            String material = obj.optString("material", "Комбинированные материалы");
            String color = obj.optString("color", fallbackColor).trim();
            if (color.isEmpty()) color = fallbackColor;

            if (!recognized || category.isEmpty()) {
                return new AnalysisResult(false,
                        "Товар не найден в ассортименте.\nНа фото: " + itemName + ".",
                        new ArrayList<>());
            }

            List<Product> ranked = rankSimilarProducts(catalog, category, color, itemName);
            String priceText = formatPriceRange(ranked);

            String text = "На фото: " + itemName + "\n"
                    + "Категория: " + category + "\n"
                    + "Цвет: " + color + "\n"
                    + "Материалы: " + material + "\n"
                    + "Цена в магазине: " + priceText;

            return new AnalysisResult(true, text, ranked);
        } catch (Exception e) {
            return null;
        }
    }

    private void runLocalVisualSearch(Bitmap bitmap, String dominantColor, List<Product> catalog,
                                      Consumer<AnalysisResult> onSuccess, Consumer<String> onError) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        ImageLabelerOptions options = new ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.65f)
                .build();
        ImageLabeler labeler = ImageLabeling.getClient(options);

        labeler.process(image)
                .addOnSuccessListener(labels -> onSuccess.accept(buildLocalResult(labels, dominantColor, catalog)))
                .addOnFailureListener(e -> onError.accept("Ошибка распознавания: " + e.getMessage()));
    }

    private AnalysisResult buildLocalResult(List<ImageLabel> labels, String dominantColor, List<Product> catalog) {
        if (labels == null || labels.isEmpty()) {
            return new AnalysisResult(false,
                    "Товар не опознан.\nПопробуйте сфотографировать предмет крупнее и при хорошем освещении.",
                    new ArrayList<>());
        }

        int topCheck = Math.min(labels.size(), 3);
        for (int i = 0; i < topCheck; i++) {
            String lower = labels.get(i).getText().toLowerCase(Locale.ROOT);
            for (String blocked : NON_SHOP_KEYWORDS) {
                if (lower.contains(blocked)) {
                    return new AnalysisResult(false,
                            "Товар не найден в ассортименте магазина.",
                            new ArrayList<>());
                }
            }
        }

        String category = null;
        String material = null;

        for (ImageLabel label : labels) {
            String lower = label.getText().toLowerCase(Locale.ROOT);
            if (category == null) {
                if (lower.contains("t-shirt") || lower.contains("tee")) {
                    category = "Футболки";
                    material = "100% натуральный хлопок";
                } else if (lower.contains("shirt") || lower.contains("collar")) {
                    category = "Рубашки";
                    material = "Хлопок / лён";
                } else if (lower.contains("sock") || lower.contains("hosiery")) {
                    category = "Носки";
                    material = "Хлопок (85%), эластан (15%)";
                } else if (lower.contains("phone") || lower.contains("mobile") || lower.contains("smartphone")) {
                    category = "Телефоны";
                    material = "Алюминий, закалённое стекло";
                } else if (lower.contains("laptop") || lower.contains("computer") || lower.contains("keyboard")
                        || lower.contains("monitor") || lower.contains("mouse") || lower.contains("electronics")) {
                    category = "Ноутбуки";
                    material = "Алюминий / износостойкий пластик";
                } else if (lower.contains("bag") || lower.contains("backpack") || lower.contains("luggage") || lower.contains("handbag")) {
                    category = "Сумки";
                    material = "Влагостойкий текстиль / экокожа";
                } else if (lower.contains("shoe") || lower.contains("sneaker") || lower.contains("footwear") || lower.contains("boot")) {
                    category = "Обувь";
                    material = "Дышащий текстиль / кожа, резиновая подошва";
                } else if (lower.contains("hoodie") || lower.contains("jacket") || lower.contains("jeans")
                        || lower.contains("outerwear") || lower.contains("pants") || lower.contains("coat") || lower.contains("sweater")) {
                    category = "Одежда";
                    material = "Натуральный хлопок (80%) и полиэстер (20%)";
                } else if (lower.contains("watch") || lower.contains("glasses") || lower.contains("hat") || lower.contains("jewelry")) {
                    category = "Аксессуары";
                    material = "Сталь, стекло / кожа";
                } else if (lower.contains("lamp") || lower.contains("furniture") || lower.contains("mug") || lower.contains("cup")) {
                    category = "Дом";
                    material = "Керамика / металл / текстиль";
                } else if (lower.contains("ball") || lower.contains("dumbbell") || lower.contains("sport")) {
                    category = "Спорт";
                    material = "Сталь, износостойкая резина";
                }
            }
        }

        if (category == null) {
            return new AnalysisResult(false,
                    "Товар не опознан.\nЗагрузите фото одежды, обуви, техники, сумок или аксессуаров.",
                    new ArrayList<>());
        }

        List<Product> ranked = rankSimilarProducts(catalog, category, dominantColor, category);
        String text = "Категория: " + category + "\n"
                + "Основной цвет: " + dominantColor + "\n"
                + "Материалы: " + material + "\n"
                + "Цена в магазине: " + formatPriceRange(ranked);

        return new AnalysisResult(true, text, ranked);
    }

    // Ранжирование товаров по похожести (категория + цвет + совпадение слов, как в WB/Ozon)
    private List<Product> rankSimilarProducts(List<Product> catalog, String category, String color, String itemName) {
        List<Product> matched = new ArrayList<>();
        if (catalog == null || catalog.isEmpty()) return matched;

        String colorStem = color != null && color.length() >= 3
                ? color.toLowerCase(Locale.ROOT).substring(0, 3) : "";
        String itemLower = itemName != null ? itemName.toLowerCase(Locale.ROOT) : "";

        for (Product p : catalog) {
            if (p.getCategory() != null && p.getCategory().equalsIgnoreCase(category)) {
                matched.add(p);
            }
        }

        matched.sort((a, b) -> Integer.compare(
                scoreProduct(b, colorStem, itemLower),
                scoreProduct(a, colorStem, itemLower)
        ));

        return matched;
    }

    private int scoreProduct(Product p, String colorStem, String itemLower) {
        int score = 0;
        String text = ((p.getName() != null ? p.getName() : "") + " "
                + (p.getDescription() != null ? p.getDescription() : "")).toLowerCase(Locale.ROOT);
        if (!colorStem.isEmpty() && text.contains(colorStem)) score += 3;
        for (String word : itemLower.split("\\s+")) {
            if (word.length() >= 4 && text.contains(word.substring(0, 4))) score += 2;
        }
        return score;
    }

    private String formatPriceRange(List<Product> list) {
        if (list == null || list.isEmpty()) return "Нет в наличии в этой категории";
        double min = Double.MAX_VALUE, max = Double.MIN_VALUE;
        for (Product p : list) {
            if (p.getPrice() < min) min = p.getPrice();
            if (p.getPrice() > max) max = p.getPrice();
        }
        return (min == max)
                ? String.format(Locale.US, "%.2f BYN", min)
                : String.format(Locale.US, "от %.2f до %.2f BYN", min, max);
    }

    // Определение основного цвета центрального объекта на фото
    private String detectDominantColor(Bitmap bitmap) {
        try {
            Bitmap small = Bitmap.createScaledBitmap(bitmap, 40, 40, true);
            long rSum = 0, gSum = 0, bSum = 0;
            int count = 0;
            for (int x = 10; x < 30; x++) {
                for (int y = 10; y < 30; y++) {
                    int px = small.getPixel(x, y);
                    rSum += Color.red(px);
                    gSum += Color.green(px);
                    bSum += Color.blue(px);
                    count++;
                }
            }
            float[] hsv = new float[3];
            Color.RGBToHSV((int) (rSum / count), (int) (gSum / count), (int) (bSum / count), hsv);
            float h = hsv[0], s = hsv[1], v = hsv[2];

            if (v < 0.22f) return "Чёрный";
            if (s < 0.18f) return v > 0.75f ? "Белый" : "Серый";
            if (h < 18 || h >= 340) return "Красный";
            if (h < 45) return v < 0.55f ? "Коричневый" : "Оранжевый";
            if (h < 70) return "Жёлтый";
            if (h < 165) return "Зелёный";
            if (h < 255) return "Синий";
            return "Фиолетовый";
        } catch (Exception e) {
            return "Универсальный";
        }
    }

    private String bitmapToBase64(Bitmap src) {
        int maxDim = 640;
        int w = src.getWidth(), h = src.getHeight();
        Bitmap scaled = src;
        if (w > maxDim || h > maxDim) {
            float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
            scaled = Bitmap.createScaledBitmap(src, Math.round(w * ratio), Math.round(h * ratio), true);
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, baos);
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
    }
}