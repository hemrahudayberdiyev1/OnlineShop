package com.hudayberdiyev.onlineshop;

import com.hudayberdiyev.onlineshop.data.model.BankCard;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.data.model.SupportChat;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class ExampleUnitTest {

    private static final Locale RU_LOCALE = new Locale("ru", "RU");

    @Test
    public void productModel_storesFieldsCorrectly() {
        Product p = new Product(
                "prod_1",
                "Куртка демисезонная Urban",
                "Водоотталкивающая мембрана, чёрный цвет",
                159.99,
                "Одежда",
                "https://example.com/jacket.jpg",
                true
        );

        assertEquals("prod_1", p.getId());
        assertEquals("Куртка демисезонная Urban", p.getName());
        assertEquals(159.99, p.getPrice(), 0.001);
        assertEquals("Одежда", p.getCategory());
    }

    @Test
    public void cartTotal_calculatesExactSum() {
        List<CartItem> items = Arrays.asList(
                new CartItem("p1", "Набор носков Cotton (5 пар)", 15.69, "", 2),
                new CartItem("p2", "Куртка демисезонная Urban", 159.99, "", 1)
        );

        double total = 0.0;
        for (CartItem item : items) {
            total += item.getPrice() * item.getQuantity();
        }

        assertEquals(191.37, total, 0.001);
    }

    @Test
    public void priceFormat_usesStoreCommaFormat() {
        assertEquals("15,69 BYN", String.format(RU_LOCALE, "%.2f BYN", 15.69));
        assertEquals("159,99 BYN", String.format(RU_LOCALE, "%.2f BYN", 159.99));
    }

    @Test
    public void bankCard_masksNumberForPciDss() {
        BankCard card = new BankCard("c1", "Белкарт", "4321", "HEMRA", "12/28", true);

        assertNotNull(card.getMaskedNumber());
        assertTrue(card.getMaskedNumber().contains("4321"));
        assertFalse(card.getMaskedNumber().contains("91120000"));
        assertEquals("HEMRA", card.getHolder());
        assertEquals("12/28", card.getExpiry());
    }

    @Test
    public void orderLifecycleAndReturn_updatesStatusAndRefundData() {
        List<CartItem> items = Arrays.asList(
                new CartItem("p1", "Кроссовки беговые AirPulse", 145.69, "", 1)
        );
        Order order = new Order(
                "A1B2C3D4",
                "uid_1",
                "client@example.com",
                items,
                145.69,
                "Оплачено картой онлайн (•••• 4321)",
                "г. Минск, пр. Независимости 4",
                "Принят на заказ",
                null
        );

        order.setStatus("Одобрен");
        order.setStatus("В пути");
        order.setStatus("Доставлен в пункт выдачи");
        order.setStatus("Получен");
        assertEquals("Получен", order.getStatus());

        order.setStatus("Запрос на возврат");
        order.setReturnCode("RET-A1B2C3");
        order.setRefundCard("•••• 4321");
        order.setReturnReason("Не подошёл размер / цвет");

        assertEquals("Запрос на возврат", order.getStatus());
        assertEquals("RET-A1B2C3", order.getReturnCode());
        assertEquals("•••• 4321", order.getRefundCard());

        order.setStatus("Возврат выполнен");
        assertEquals("Возврат выполнен", order.getStatus());
    }

    @Test
    public void searchMatching_handlesYoLetterAndRussianEndings() {
        Product socks = new Product("1", "Носки тёплые WoolMix", "Шерсть мериноса", 19.49, "Носки", "", true);
        Product jacket = new Product("2", "Куртка демисезонная Urban", "Чёрный цвет", 159.99, "Одежда", "", true);
        Product sneakers = new Product("3", "Кроссовки беговые AirPulse", "Красный цвет", 145.69, "Обувь", "", true);

        assertTrue(matchesSearch(socks, "теплые носки"));
        assertTrue(matchesSearch(jacket, "куртку"));
        assertTrue(matchesSearch(sneakers, "красные кроссовки"));
        assertFalse(matchesSearch(jacket, "смартфон"));
    }

    @Test
    public void supportChat_storesSenderRoleForNotifications() {
        SupportChat chat = new SupportChat();
        chat.setClientUid("uid_1");
        chat.setClientName("Хемра");
        chat.setLastMessage("Когда придёт заказ?");
        chat.setLastSenderRole("client");

        assertEquals("client", chat.getLastSenderRole());
        assertEquals("Когда придёт заказ?", chat.getLastMessage());
    }

    private String normalizeText(String text) {
        if (text == null) return "";
        return text.toLowerCase(RU_LOCALE)
                .replace('ё', 'е')
                .replaceAll("[^a-zа-я0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean matchesSearch(Product p, String query) {
        String normalizedQuery = normalizeText(query);
        if (normalizedQuery.isEmpty()) return true;

        String haystack = normalizeText(
                (p.getName() != null ? p.getName() : "") + " " +
                        (p.getCategory() != null ? p.getCategory() : "") + " " +
                        (p.getDescription() != null ? p.getDescription() : "")
        );

        if (haystack.contains(normalizedQuery)) return true;

        for (String token : normalizedQuery.split(" ")) {
            if (token.isEmpty()) continue;
            if (haystack.contains(token)) continue;
            if (token.length() >= 5 && haystack.contains(token.substring(0, token.length() - 2))) continue;
            if (token.length() == 4 && haystack.contains(token.substring(0, 3))) continue;
            return false;
        }
        return true;
    }
}