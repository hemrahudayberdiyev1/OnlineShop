package com.hudayberdiyev.onlineshop.data.repository;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.hudayberdiyev.onlineshop.data.model.BankCard;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.ChatMessage;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.data.model.Review;
import com.hudayberdiyev.onlineshop.data.model.SupportChat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class ShopRepository {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // === ТОВАРЫ ===
    public ListenerRegistration listenProducts(boolean isAdmin, Consumer<List<Product>> onUpdate) {
        Query query = isAdmin
                ? db.collection("products")
                : db.collection("products").whereEqualTo("published", true);

        return query.addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            List<Product> list = new ArrayList<>();
            for (DocumentSnapshot doc : snap.getDocuments()) {
                Product p = doc.toObject(Product.class);
                if (p != null) {
                    p.setId(doc.getId());
                    list.add(p);
                }
            }
            onUpdate.accept(list);
        });
    }

    public void addProduct(Product product, Runnable onSuccess, Consumer<String> onError) {
        db.collection("products").add(product)
                .addOnSuccessListener(ref -> onSuccess.run())
                .addOnFailureListener(e -> onError.accept(e.getMessage()));
    }

    public void deleteProduct(String productId, Runnable onSuccess) {
        db.collection("products").document(productId).delete()
                .addOnSuccessListener(unused -> {
                    if (onSuccess != null) onSuccess.run();
                });
    }

    public void seedDemoCatalog(Runnable onSuccess, Consumer<String> onError) {
        List<Product> demo = Arrays.asList(
                new Product(null, "Футболка базовая White", "100% органический хлопок, прямой крой, белый цвет", 34.99, "Футболки",
                        "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=600", true),
                new Product(null, "Футболка Oversize Black", "Плотный хлопок 220 г/м², спущенное плечо, чёрный цвет", 44.69, "Футболки",
                        "https://images.unsplash.com/photo-1583743814966-8936f5b7be1a?w=600", true),
                new Product(null, "Футболка спортивная DryFit", "Дышащая ткань с отводом влаги для тренировок", 49.99, "Футболки",
                        "https://images.unsplash.com/photo-1576566588028-4147f3842f27?w=600", true),

                new Product(null, "Рубашка классическая Oxford", "100% хлопок, приталенный силуэт, белый цвет", 79.99, "Рубашки",
                        "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=600", true),
                new Product(null, "Рубашка в клетку Flannel", "Мягкая байковая ткань, нагрудный карман", 67.49, "Рубашки",
                        "https://images.unsplash.com/photo-1602810318383-e386cc2a3ccf?w=600", true),
                new Product(null, "Рубашка льняная Summer", "Натуральный лён, свободная посадка", 83.99, "Рубашки",
                        "https://images.unsplash.com/photo-1598033129183-c4f50c736f10?w=600", true),

                new Product(null, "Набор носков Cotton (5 пар)", "Высокие белые носки, 85% хлопок", 15.69, "Носки",
                        "https://images.unsplash.com/photo-1586350977771-b3b0abd50c82?w=600", true),
                new Product(null, "Носки спортивные ProRun", "Усиленная пятка и носок, вентиляция стопы", 12.99, "Носки",
                        "https://images.unsplash.com/photo-1582966772680-860e372bb558?w=600", true),
                new Product(null, "Носки тёплые WoolMix", "С добавлением шерсти мериноса для зимы", 19.49, "Носки",
                        "https://images.unsplash.com/photo-1586350977771-b3b0abd50c82?w=600", true),

                new Product(null, "Смартфон Galaxy Pro 256GB", "AMOLED 120 Гц, камера 108 Мп, быстрая зарядка", 1849.99, "Телефоны",
                        "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600", true),
                new Product(null, "Смартфон Nova Lite 128GB", "Батарея 5000 мАч, NFC, двойная камера", 789.99, "Телефоны",
                        "https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=600", true),
                new Product(null, "Смартфон Flagship Ultra 512GB", "Титановый корпус, зум 5x, беспроводная зарядка", 2689.99, "Телефоны",
                        "https://images.unsplash.com/photo-1565849904461-04a58ad377e0?w=600", true),

                new Product(null, "Ноутбук UltraBook 15\"", "Core i7, 16 ГБ ОЗУ, SSD 512 ГБ, алюминий", 2989.99, "Ноутбуки",
                        "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=600", true),
                new Product(null, "Ноутбук WorkBook 14\"", "Лёгкий корпус 1.3 кг, до 12 часов работы", 1889.99, "Ноутбуки",
                        "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=600", true),
                new Product(null, "Ноутбук Gaming Pro 16\"", "RTX 4060, 144 Гц, подсветка клавиатуры", 3749.99, "Ноутбуки",
                        "https://images.unsplash.com/photo-1603302576837-37561b2e2302?w=600", true),

                new Product(null, "Рюкзак городской TechPack", "Отделение для ноутбука 15.6\", влагозащита, чёрный", 73.99, "Сумки",
                        "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=600", true),
                new Product(null, "Сумка через плечо Crossbody", "Компактная, износостойкий нейлон", 57.69, "Сумки",
                        "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?w=600", true),
                new Product(null, "Дорожная сумка Weekender", "Вместительная, съёмный плечевой ремень", 114.99, "Сумки",
                        "https://images.unsplash.com/photo-1590874103328-eac38a683ce7?w=600", true),

                new Product(null, "Куртка демисезонная Urban", "Водоотталкивающая мембрана, утеплитель синтепон, чёрный цвет", 159.99, "Одежда",
                        "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=600", true),
                new Product(null, "Худи хлопковое Oversize", "Плотный футер 3-нитка, 100% хлопок, серый цвет", 88.99, "Одежда",
                        "https://images.unsplash.com/photo-1556821840-3a63f95609a7?w=600", true),
                new Product(null, "Джинсы классические Straight", "Плотный деним, средняя посадка, синий цвет", 111.49, "Одежда",
                        "https://images.unsplash.com/photo-1542272604-787c3835535d?w=600", true),

                new Product(null, "Кроссовки беговые AirPulse", "Лёгкая амортизирующая подошва, дышащий верх, красный цвет", 145.69, "Обувь",
                        "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600", true),
                new Product(null, "Кеды классические Canvas", "Износостойкая резиновая подошва, белый цвет", 94.99, "Обувь",
                        "https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?w=600", true),
                new Product(null, "Ботинки кожаные Trek", "Натуральная кожа, протекторная подошва, коричневый", 214.99, "Обувь",
                        "https://images.unsplash.com/photo-1608256246200-53e635b5b65f?w=600", true),

                new Product(null, "Часы наручные Minimalist", "Стальной корпус, кварцевый механизм", 119.99, "Аксессуары",
                        "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600", true),
                new Product(null, "Очки солнцезащитные Aviator", "Защита UV400, поляризационные линзы", 63.89, "Аксессуары",
                        "https://images.unsplash.com/photo-1511499767150-a48a237f0083?w=600", true),
                new Product(null, "Ремень кожаный Classic", "Натуральная кожа, металлическая пряжка", 47.99, "Аксессуары",
                        "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=600", true),

                new Product(null, "Настольная лампа Loft", "Тёплый LED-свет, сенсорная регулировка", 84.99, "Дом",
                        "https://images.unsplash.com/photo-1513506003901-1e6a229e2d15?w=600", true),
                new Product(null, "Плед вязаный SoftTouch", "150×200 см, гипоаллергенный хлопок", 68.99, "Дом",
                        "https://images.unsplash.com/photo-1580301762395-21ce84d00bc6?w=600", true),
                new Product(null, "Набор кружек Ceramic (4 шт)", "Матовая керамика, объём 350 мл", 43.69, "Дом",
                        "https://images.unsplash.com/photo-1514228742587-6b1558fcca3d?w=600", true),

                new Product(null, "Гантель разборная 15 кг", "Прорезиненное покрытие, стальной гриф", 109.99, "Спорт",
                        "https://images.unsplash.com/photo-1517836357463-d25dfeac3438?w=600", true),
                new Product(null, "Коврик для йоги YogaMat", "Нескользящая поверхность, толщина 6 мм", 41.99, "Спорт",
                        "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?w=600", true),
                new Product(null, "Бутылка спортивная 750 мл", "Пищевой тритан без BPA, герметичная крышка", 28.69, "Спорт",
                        "https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=600", true)
        );

        db.collection("products").get()
                .addOnSuccessListener(snap -> {
                    WriteBatch batch = db.batch();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    for (Product p : demo) {
                        DocumentReference ref = db.collection("products").document();
                        batch.set(ref, p);
                    }
                    batch.commit()
                            .addOnSuccessListener(unused -> onSuccess.run())
                            .addOnFailureListener(e -> onError.accept(e.getMessage()));
                })
                .addOnFailureListener(e -> onError.accept(e.getMessage()));
    }

    // === ИЗБРАННОЕ ===
    public ListenerRegistration listenFavorites(String uid, Consumer<Set<String>> onUpdate) {
        return db.collection("users").document(uid).collection("favorites")
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) return;
                    Set<String> favIds = new HashSet<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        favIds.add(doc.getId());
                    }
                    onUpdate.accept(favIds);
                });
    }

    public void toggleFavorite(String uid, String productId, boolean currentlyFavorite,
                               Runnable onDone, Consumer<String> onError) {
        DocumentReference ref = db.collection("users").document(uid).collection("favorites").document(productId);
        if (currentlyFavorite) {
            ref.delete()
                    .addOnSuccessListener(unused -> { if (onDone != null) onDone.run(); })
                    .addOnFailureListener(e -> { if (onError != null) onError.accept(e.getMessage()); });
        } else {
            Map<String, Object> data = new HashMap<>();
            data.put("addedAt", FieldValue.serverTimestamp());
            ref.set(data)
                    .addOnSuccessListener(unused -> { if (onDone != null) onDone.run(); })
                    .addOnFailureListener(e -> { if (onError != null) onError.accept(e.getMessage()); });
        }
    }

    // === ОТЗЫВЫ И ОТВЕТЫ АДМИНИСТРАТОРА ===
    public ListenerRegistration listenReviews(String productId, Consumer<List<Review>> onUpdate) {
        return db.collection("products").document(productId).collection("reviews")
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) return;
                    List<Review> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Review r = doc.toObject(Review.class);
                        if (r != null) {
                            r.setId(doc.getId());
                            list.add(r);
                        }
                    }
                    list.sort((a, b) -> {
                        if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
                        if (a.getCreatedAt() == null) return 1;
                        if (b.getCreatedAt() == null) return -1;
                        return b.getCreatedAt().compareTo(a.getCreatedAt());
                    });
                    onUpdate.accept(list);
                });
    }

    public void saveReview(String productId, Review review, Runnable onSuccess, Consumer<String> onError) {
        db.collection("products").document(productId).collection("reviews")
                .document(review.getUserId())
                .set(review)
                .addOnSuccessListener(unused -> { if (onSuccess != null) onSuccess.run(); })
                .addOnFailureListener(e -> { if (onError != null) onError.accept(e.getMessage()); });
    }

    public void replyToReview(String productId, String reviewId, String replyText,
                              Runnable onSuccess, Consumer<String> onError) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("adminReply", replyText.trim());
        updates.put("adminReplyAt", Timestamp.now());
        db.collection("products").document(productId)
                .collection("reviews").document(reviewId)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> { if (onSuccess != null) onSuccess.run(); })
                .addOnFailureListener(e -> { if (onError != null) onError.accept(e.getMessage()); });
    }

    // === КОРЗИНА ===
    public ListenerRegistration listenCart(String uid, Consumer<List<CartItem>> onUpdate) {
        return db.collection("users").document(uid).collection("cart")
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) return;
                    List<CartItem> items = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        CartItem item = doc.toObject(CartItem.class);
                        if (item != null) items.add(item);
                    }
                    onUpdate.accept(items);
                });
    }

    public void addToCart(String uid, Product product, Runnable onSuccess) {
        DocumentReference ref = db.collection("users").document(uid).collection("cart").document(product.getId());
        ref.get().addOnSuccessListener(doc -> {
            int qty = 1;
            if (doc.exists() && doc.getLong("quantity") != null) {
                qty = doc.getLong("quantity").intValue() + 1;
            }
            CartItem item = new CartItem(product.getId(), product.getName(), product.getPrice(), product.getImageUrl(), qty);
            ref.set(item).addOnSuccessListener(unused -> {
                if (onSuccess != null) onSuccess.run();
            });
        });
    }

    public void updateCartQuantity(String uid, String productId, int newQty) {
        DocumentReference ref = db.collection("users").document(uid).collection("cart").document(productId);
        if (newQty <= 0) {
            ref.delete();
        } else {
            ref.update("quantity", newQty);
        }
    }

    // === КАРТЫ ===
    public ListenerRegistration listenCards(String uid, Consumer<List<BankCard>> onUpdate) {
        return db.collection("users").document(uid).collection("cards")
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) return;
                    List<BankCard> cards = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        BankCard c = doc.toObject(BankCard.class);
                        if (c != null) {
                            c.setId(doc.getId());
                            cards.add(c);
                        }
                    }
                    onUpdate.accept(cards);
                });
    }

    public void saveMaskedCard(String uid, String rawPan, String holder, String expiry, Runnable onSuccess, Consumer<String> onError) {
        String digits = rawPan.replaceAll("\\D", "");
        if (digits.length() < 13) {
            onError.accept("Введите корректный номер карты");
            return;
        }
        String brand = detectCardBrand(digits);
        String last4 = digits.substring(digits.length() - 4);
        BankCard maskedCard = new BankCard(null, brand, last4, holder.toUpperCase(), expiry, true);

        db.collection("users").document(uid).collection("cards").add(maskedCard)
                .addOnSuccessListener(ref -> onSuccess.run())
                .addOnFailureListener(e -> onError.accept(e.getMessage()));
    }

    public void deleteCard(String uid, String cardId, Runnable onSuccess) {
        db.collection("users").document(uid).collection("cards").document(cardId).delete()
                .addOnSuccessListener(unused -> {
                    if (onSuccess != null) onSuccess.run();
                });
    }

    private String detectCardBrand(String digits) {
        if (digits.startsWith("4")) return "Visa";
        if (digits.startsWith("9112")) return "Белкарт";
        if (digits.startsWith("220")) return "МИР";
        if (digits.startsWith("5")) return "Mastercard";
        return "Card";
    }

    // === ЗАКАЗЫ, ДОСТАВКА И ВОЗВРАТ НА КАРТУ ===
    public void placeOrder(String uid, String email, List<CartItem> items, double total,
                           String paymentMethod, String address, Runnable onSuccess, Consumer<String> onError) {
        WriteBatch batch = db.batch();
        DocumentReference orderRef = db.collection("orders").document();

        Order order = new Order(orderRef.getId(), uid, email, items, total, paymentMethod, address, "Принят на заказ", Timestamp.now());
        batch.set(orderRef, order);

        for (CartItem item : items) {
            DocumentReference cartDoc = db.collection("users").document(uid).collection("cart").document(item.getProductId());
            batch.delete(cartDoc);
        }

        batch.commit()
                .addOnSuccessListener(unused -> onSuccess.run())
                .addOnFailureListener(e -> onError.accept(e.getMessage()));
    }

    public ListenerRegistration listenOrders(String uid, boolean isAdmin, Consumer<List<Order>> onUpdate) {
        Query query = isAdmin
                ? db.collection("orders")
                : db.collection("orders").whereEqualTo("userId", uid);

        return query.addSnapshotListener((snap, e) -> {
            if (snap == null) return;
            List<Order> list = new ArrayList<>();
            for (DocumentSnapshot doc : snap.getDocuments()) {
                Order o = doc.toObject(Order.class);
                if (o != null) {
                    o.setId(doc.getId());
                    list.add(o);
                }
            }
            list.sort((a, b) -> {
                if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
                if (a.getCreatedAt() == null) return 1;
                if (b.getCreatedAt() == null) return -1;
                return b.getCreatedAt().compareTo(a.getCreatedAt());
            });
            onUpdate.accept(list);
        });
    }

    public void updateOrderStatus(String orderId, String nextStatus, Runnable onSuccess, Consumer<String> onError) {
        if (orderId == null || orderId.trim().isEmpty()) {
            if (onError != null) onError.accept("Не найден ID заказа");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", nextStatus);
        db.collection("orders").document(orderId)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> { if (onSuccess != null) onSuccess.run(); })
                .addOnFailureListener(e -> { if (onError != null) onError.accept("Ошибка статуса: " + e.getMessage()); });
    }

    public void requestOrderReturn(String orderId, String returnCode, String refundCard, String reason,
                                   Runnable onSuccess, Consumer<String> onError) {
        if (orderId == null || orderId.trim().isEmpty()) {
            if (onError != null) onError.accept("Не найден ID заказа");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "Запрос на возврат");
        updates.put("returnCode", returnCode);
        updates.put("refundCard", refundCard);
        updates.put("returnReason", reason != null ? reason.trim() : "");
        db.collection("orders").document(orderId)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> { if (onSuccess != null) onSuccess.run(); })
                .addOnFailureListener(e -> { if (onError != null) onError.accept("Ошибка возврата: " + e.getMessage()); });
    }

    // === ЧАТ И УВЕДОМЛЕНИЯ ===
    public ListenerRegistration listenChatMessages(String clientUid, Consumer<List<ChatMessage>> onUpdate) {
        return db.collection("chats").document(clientUid).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) return;
                    List<ChatMessage> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        ChatMessage m = doc.toObject(ChatMessage.class);
                        if (m != null) {
                            m.setId(doc.getId());
                            list.add(m);
                        }
                    }
                    onUpdate.accept(list);
                });
    }

    public ListenerRegistration listenAllChats(Consumer<List<SupportChat>> onUpdate) {
        return db.collection("chats").orderBy("updatedAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (snap == null) return;
                    List<SupportChat> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        SupportChat c = doc.toObject(SupportChat.class);
                        if (c != null) list.add(c);
                    }
                    onUpdate.accept(list);
                });
    }

    public ListenerRegistration listenClientChat(String clientUid, Consumer<SupportChat> onUpdate) {
        return db.collection("chats").document(clientUid)
                .addSnapshotListener((doc, e) -> {
                    if (doc == null || !doc.exists()) return;
                    SupportChat c = doc.toObject(SupportChat.class);
                    if (c != null) onUpdate.accept(c);
                });
    }

    public void sendChatMessage(String clientUid, String clientEmail, ChatMessage message, Runnable onSuccess, Consumer<String> onError) {
        WriteBatch batch = db.batch();
        DocumentReference chatRef = db.collection("chats").document(clientUid);
        DocumentReference msgRef = chatRef.collection("messages").document();

        batch.set(msgRef, message);

        Map<String, Object> header = new HashMap<>();
        header.put("clientUid", clientUid);
        if (clientEmail != null) header.put("clientEmail", clientEmail);
        if ("client".equals(message.getSenderRole())) {
            header.put("clientName", message.getSenderName());
        }
        header.put("lastMessage", message.getText());
        header.put("lastSenderRole", message.getSenderRole());
        header.put("updatedAt", FieldValue.serverTimestamp());

        batch.set(chatRef, header, SetOptions.merge());

        batch.commit()
                .addOnSuccessListener(unused -> { if (onSuccess != null) onSuccess.run(); })
                .addOnFailureListener(e -> { if (onError != null) onError.accept(e.getMessage()); });
    }
}