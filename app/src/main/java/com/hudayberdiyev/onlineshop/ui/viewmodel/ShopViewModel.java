package com.hudayberdiyev.onlineshop.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.hudayberdiyev.onlineshop.data.model.BankCard;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.data.model.SupportChat;
import com.hudayberdiyev.onlineshop.data.repository.AuthRepository;
import com.hudayberdiyev.onlineshop.data.repository.ShopRepository;
import com.hudayberdiyev.onlineshop.util.OrderNotificationHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class ShopViewModel extends AndroidViewModel {
    private static final Locale RU_LOCALE = new Locale("ru", "RU");

    private final AuthRepository authRepo = new AuthRepository();
    private final ShopRepository shopRepo = new ShopRepository();

    private final MutableLiveData<FirebaseUser> currentUser = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isGuest = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> isAdmin = new MutableLiveData<>(false);

    private final MutableLiveData<List<Product>> filteredProducts = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<String>> categories = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Set<String>> favoriteIds = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<List<CartItem>> cartItems = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<BankCard>> cards = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Order>> orders = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<SupportChat>> allChats = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> unreadProfileCount = new MutableLiveData<>(0);

    private List<Product> rawProducts = new ArrayList<>();
    private String searchQuery = "";
    private String categoryFilter = "Все";
    private int sortOrder = 0;

    private final Map<String, String> knownOrderStatuses = new HashMap<>();
    private boolean ordersInitialized = false;

    private final Map<String, String> knownAdminChats = new HashMap<>();
    private boolean adminChatsInitialized = false;

    private String lastClientChatSignature = null;
    private boolean clientChatInitialized = false;

    private ListenerRegistration productsListener;
    private ListenerRegistration favoritesListener;
    private ListenerRegistration cartListener;
    private ListenerRegistration cardsListener;
    private ListenerRegistration ordersListener;
    private ListenerRegistration chatsListener;
    private ListenerRegistration clientChatListener;

    public ShopViewModel(@NonNull Application application) {
        super(application);
        refreshAuthState();
    }

    public void refreshAuthState() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        currentUser.setValue(user);

        boolean admin = false;
        if (user != null && user.getEmail() != null) {
            String email = user.getEmail().toLowerCase(Locale.ROOT);
            admin = email.startsWith("admin@") || email.equals("hemra7351@gmail.com");
        }
        isAdmin.setValue(admin);

        if (user != null) {
            isGuest.setValue(false);
        }

        rebindFirestoreListeners(user, admin);
    }

    private void rebindFirestoreListeners(FirebaseUser user, boolean admin) {
        clearListeners();
        knownOrderStatuses.clear();
        ordersInitialized = false;
        knownAdminChats.clear();
        adminChatsInitialized = false;
        lastClientChatSignature = null;
        clientChatInitialized = false;
        unreadProfileCount.setValue(0);

        productsListener = shopRepo.listenProducts(admin, list -> {
            rawProducts = list != null ? list : new ArrayList<>();
            updateCategories();
            applyFilters();
        });

        if (user != null) {
            favoritesListener = shopRepo.listenFavorites(user.getUid(), ids -> {
                favoriteIds.setValue(ids != null ? ids : new HashSet<>());
                applyFilters();
            });

            ordersListener = shopRepo.listenOrders(user.getUid(), admin, list -> {
                List<Order> safeList = list != null ? list : new ArrayList<>();
                handleOrderNotifications(safeList, admin);
                orders.setValue(safeList);
            });

            if (admin) {
                chatsListener = shopRepo.listenAllChats(chats -> {
                    List<SupportChat> safeChats = chats != null ? chats : new ArrayList<>();
                    handleAdminChatNotifications(safeChats);
                    allChats.setValue(safeChats);
                });
                cartItems.setValue(new ArrayList<>());
                cards.setValue(new ArrayList<>());
            } else {
                cartListener = shopRepo.listenCart(user.getUid(), cartItems::setValue);
                cardsListener = shopRepo.listenCards(user.getUid(), cards::setValue);
                clientChatListener = shopRepo.listenClientChat(user.getUid(), this::handleClientChatNotification);
                allChats.setValue(new ArrayList<>());
            }
        } else {
            favoriteIds.setValue(new HashSet<>());
            cartItems.setValue(new ArrayList<>());
            cards.setValue(new ArrayList<>());
            orders.setValue(new ArrayList<>());
            allChats.setValue(new ArrayList<>());
        }
    }

    private void incrementProfileBadge() {
        Integer current = unreadProfileCount.getValue();
        unreadProfileCount.setValue((current != null ? current : 0) + 1);
    }

    public void clearProfileBadge() {
        unreadProfileCount.setValue(0);
    }

    public LiveData<Integer> getUnreadProfileCount() {
        return unreadProfileCount;
    }

    private void handleAdminChatNotifications(List<SupportChat> chats) {
        if (!adminChatsInitialized) {
            for (SupportChat c : chats) {
                if (c.getClientUid() != null) {
                    knownAdminChats.put(c.getClientUid(), buildChatSignature(c));
                }
            }
            adminChatsInitialized = true;
            return;
        }

        for (SupportChat c : chats) {
            if (c.getClientUid() == null) continue;
            String sig = buildChatSignature(c);
            String prev = knownAdminChats.get(c.getClientUid());
            if (!sig.equals(prev)) {
                knownAdminChats.put(c.getClientUid(), sig);
                if ("client".equalsIgnoreCase(c.getLastSenderRole()) && c.getLastMessage() != null) {
                    String sender = (c.getClientName() != null && !c.getClientName().isEmpty())
                            ? c.getClientName()
                            : (c.getClientEmail() != null ? c.getClientEmail() : "Покупатель");
                    OrderNotificationHelper.showChatNotification(
                            getApplication(),
                            ("chat_" + c.getClientUid()).hashCode(),
                            "Новое сообщение • " + sender,
                            c.getLastMessage()
                    );
                }
            }
        }
    }

    private void handleClientChatNotification(SupportChat chat) {
        if (chat == null) return;
        String sig = buildChatSignature(chat);
        if (!clientChatInitialized) {
            lastClientChatSignature = sig;
            clientChatInitialized = true;
            return;
        }
        if (!sig.equals(lastClientChatSignature)) {
            lastClientChatSignature = sig;
            if ("admin".equalsIgnoreCase(chat.getLastSenderRole()) && chat.getLastMessage() != null) {
                OrderNotificationHelper.showChatNotification(
                        getApplication(),
                        "chat_support_reply".hashCode(),
                        "Поддержка OnlineShop",
                        chat.getLastMessage()
                );
            }
        }
    }

    private String buildChatSignature(SupportChat c) {
        long ts = c.getUpdatedAt() != null ? c.getUpdatedAt().getSeconds() : 0L;
        String msg = c.getLastMessage() != null ? c.getLastMessage() : "";
        String role = c.getLastSenderRole() != null ? c.getLastSenderRole() : "";
        return role + "|" + msg + "|" + ts;
    }

    private void handleOrderNotifications(List<Order> list, boolean admin) {
        if (!ordersInitialized) {
            for (Order o : list) {
                if (o.getId() != null) {
                    knownOrderStatuses.put(o.getId(), o.getStatus() != null ? o.getStatus() : "");
                }
            }
            ordersInitialized = true;
            return;
        }

        for (Order o : list) {
            if (o.getId() == null) continue;
            String newStatus = o.getStatus() != null ? o.getStatus().trim() : "";
            String oldStatus = knownOrderStatuses.get(o.getId());
            String shortId = o.getId().length() > 6 ? o.getId().substring(0, 6).toUpperCase(Locale.ROOT) : o.getId();
            String sumStr = String.format(RU_LOCALE, "%.2f BYN", o.getTotal());

            if (oldStatus == null) {
                if (admin) {
                    incrementProfileBadge();
                    OrderNotificationHelper.showOrderNotification(
                            getApplication(),
                            o.getId().hashCode(),
                            "Новый заказ #" + shortId,
                            "Покупатель " + (o.getUserEmail() != null ? o.getUserEmail() : "") + " оформил заказ на " + sumStr + "."
                    );
                } else {
                    OrderNotificationHelper.showOrderNotification(
                            getApplication(),
                            o.getId().hashCode(),
                            "Заказ #" + shortId + " принят!",
                            "Ожидает одобрения администратора."
                    );
                }
            } else if (!oldStatus.equalsIgnoreCase(newStatus)) {
                boolean shouldBadge = admin
                        ? ("Получен".equalsIgnoreCase(newStatus) || "Запрос на возврат".equalsIgnoreCase(newStatus))
                        : ("Одобрен".equalsIgnoreCase(newStatus)
                        || "В пути".equalsIgnoreCase(newStatus)
                        || "Доставлен в пункт выдачи".equalsIgnoreCase(newStatus)
                        || "Возврат выполнен".equalsIgnoreCase(newStatus)
                        || "Возврат отклонён".equalsIgnoreCase(newStatus));

                if (shouldBadge) {
                    incrementProfileBadge();
                }

                String msg;
                if ("Одобрен".equalsIgnoreCase(newStatus)) {
                    msg = "Администратор одобрил заказ #" + shortId + ". Скоро отправим!";
                } else if ("В пути".equalsIgnoreCase(newStatus)) {
                    msg = "Заказ #" + shortId + " уже в пути в пункт выдачи.";
                } else if ("Доставлен в пункт выдачи".equalsIgnoreCase(newStatus)) {
                    msg = "Заказ #" + shortId + " прибыл в пункт выдачи! Заберите товар по QR-коду.";
                } else if ("Получен".equalsIgnoreCase(newStatus)) {
                    msg = admin
                            ? "Покупатель забрал заказ #" + shortId + "."
                            : "Вы получили заказ #" + shortId + "! Теперь можно оценить товар (1–5 ★).";
                } else if ("Запрос на возврат".equalsIgnoreCase(newStatus)) {
                    String retCode = (o.getReturnCode() != null && !o.getReturnCode().isEmpty())
                            ? " (" + o.getReturnCode() + ")" : "";
                    msg = admin
                            ? "Возврат по заказу #" + shortId + retCode + " на сумму " + sumStr + "."
                            : "Заявка на возврат" + retCode + " по заказу #" + shortId + " отправлена администратору.";
                } else if ("Возврат выполнен".equalsIgnoreCase(newStatus)) {
                    String cardInfo = (o.getRefundCard() != null && !o.getRefundCard().isEmpty())
                            ? " (" + o.getRefundCard() + ")" : "";
                    msg = admin
                            ? "Возврат по заказу #" + shortId + " выполнен (" + sumStr + ")."
                            : "Возврат по заказу #" + shortId + " одобрен! Сумма " + sumStr + " возвращена на карту" + cardInfo + ".";
                } else if ("Возврат отклонён".equalsIgnoreCase(newStatus)) {
                    msg = "Запрос на возврат по заказу #" + shortId + " отклонён. Подробности уточните в чате.";
                } else {
                    msg = "Статус заказа #" + shortId + ": " + newStatus;
                }

                OrderNotificationHelper.showOrderNotification(
                        getApplication(),
                        o.getId().hashCode(),
                        "OnlineShop • " + newStatus,
                        msg
                );
            }
            knownOrderStatuses.put(o.getId(), newStatus);
        }
    }

    private void updateCategories() {
        Set<String> set = new LinkedHashSet<>();
        set.add("Все");
        for (Product p : rawProducts) {
            if (p.getCategory() != null && !p.getCategory().trim().isEmpty()) {
                set.add(p.getCategory().trim());
            }
        }
        categories.setValue(new ArrayList<>(set));
    }

    private String normalizeText(String text) {
        if (text == null) return "";
        return text.toLowerCase(RU_LOCALE)
                .replace('ё', 'е')
                .replaceAll("[^a-zа-я0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean matchesSearchQuery(Product p, String normalizedQuery) {
        if (normalizedQuery.isEmpty()) return true;

        String haystack = normalizeText(
                (p.getName() != null ? p.getName() : "") + " " +
                        (p.getCategory() != null ? p.getCategory() : "") + " " +
                        (p.getDescription() != null ? p.getDescription() : "")
        );

        if (haystack.contains(normalizedQuery)) return true;

        String[] tokens = normalizedQuery.split(" ");
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            if (haystack.contains(token)) continue;

            if (token.length() >= 5) {
                String stem = token.substring(0, token.length() - 2);
                if (haystack.contains(stem)) continue;
            } else if (token.length() == 4) {
                String stem = token.substring(0, 3);
                if (haystack.contains(stem)) continue;
            }
            return false;
        }
        return true;
    }

    private void applyFilters() {
        List<Product> result = new ArrayList<>();
        Set<String> favs = favoriteIds.getValue() != null ? favoriteIds.getValue() : Collections.emptySet();
        String normalizedQuery = normalizeText(searchQuery);
        boolean isSearching = !normalizedQuery.isEmpty();

        for (Product p : rawProducts) {
            boolean matchesCategory;
            if (isSearching || "Все".equalsIgnoreCase(categoryFilter)) {
                matchesCategory = true;
            } else if ("Избранное".equalsIgnoreCase(categoryFilter)) {
                matchesCategory = p.getId() != null && favs.contains(p.getId());
            } else {
                matchesCategory = p.getCategory() != null && p.getCategory().equalsIgnoreCase(categoryFilter);
            }

            if (matchesCategory && matchesSearchQuery(p, normalizedQuery)) {
                result.add(p);
            }
        }

        if (sortOrder == 1) {
            result.sort(Comparator.comparingDouble(Product::getPrice));
        } else if (sortOrder == 2) {
            result.sort((a, b) -> Double.compare(b.getPrice(), a.getPrice()));
        }

        filteredProducts.setValue(result);
    }

    public void resetFilters() {
        this.searchQuery = "";
        this.categoryFilter = "Все";
        this.sortOrder = 0;
        applyFilters();
    }

    public void setSearchQuery(String query) {
        this.searchQuery = query != null ? query : "";
        applyFilters();
    }

    public String getSearchQuery() { return searchQuery; }

    public void setCategoryFilter(String category) {
        this.categoryFilter = category != null ? category : "Все";
        applyFilters();
    }

    public String getCategoryFilter() { return categoryFilter; }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
        applyFilters();
    }

    public int getSortOrder() { return sortOrder; }

    public List<Product> getAllCatalogProducts() { return new ArrayList<>(rawProducts); }

    public Product findProductById(String productId) {
        if (productId == null) return null;
        for (Product p : rawProducts) {
            if (productId.equals(p.getId())) return p;
        }
        return null;
    }

    public void toggleFavorite(String productId, Consumer<String> onError) {
        FirebaseUser user = currentUser.getValue();
        if (user == null || productId == null) return;
        Set<String> current = favoriteIds.getValue() != null ? new HashSet<>(favoriteIds.getValue()) : new HashSet<>();
        boolean isFav = current.contains(productId);

        if (isFav) current.remove(productId); else current.add(productId);
        favoriteIds.setValue(current);
        applyFilters();

        shopRepo.toggleFavorite(user.getUid(), productId, isFav, null, onError);
    }

    public void enterGuestMode() { isGuest.setValue(true); }
    public void exitGuestMode() { isGuest.setValue(false); }

    public AuthRepository getAuthRepo() { return authRepo; }
    public ShopRepository getShopRepo() { return shopRepo; }
    public LiveData<FirebaseUser> getCurrentUser() { return currentUser; }
    public LiveData<Boolean> getIsGuest() { return isGuest; }
    public LiveData<Boolean> getIsAdmin() { return isAdmin; }
    public LiveData<List<Product>> getProducts() { return filteredProducts; }
    public LiveData<List<String>> getCategories() { return categories; }
    public LiveData<Set<String>> getFavorites() { return favoriteIds; }
    public LiveData<List<CartItem>> getCart() { return cartItems; }
    public LiveData<List<BankCard>> getCards() { return cards; }
    public LiveData<List<Order>> getOrders() { return orders; }
    public LiveData<List<SupportChat>> getAllChats() { return allChats; }

    private void clearListeners() {
        if (productsListener != null) { productsListener.remove(); productsListener = null; }
        if (favoritesListener != null) { favoritesListener.remove(); favoritesListener = null; }
        if (cartListener != null) { cartListener.remove(); cartListener = null; }
        if (cardsListener != null) { cardsListener.remove(); cardsListener = null; }
        if (ordersListener != null) { ordersListener.remove(); ordersListener = null; }
        if (chatsListener != null) { chatsListener.remove(); chatsListener = null; }
        if (clientChatListener != null) { clientChatListener.remove(); clientChatListener = null; }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        clearListeners();
    }
}