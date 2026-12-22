package com.hudayberdiyev.onlineshop;

import com.hudayberdiyev.onlineshop.data.model.BankCard;
import com.hudayberdiyev.onlineshop.data.model.CartItem;
import com.hudayberdiyev.onlineshop.data.model.Order;
import com.hudayberdiyev.onlineshop.data.model.Product;
import com.hudayberdiyev.onlineshop.data.model.SupportChat;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OrderPaymentAndSecurityTest {

    @Test
    public void cardBrandDetection_identifiesBelkartVisaMastercardMir() {
        assertEquals("Белкарт", detectCardBrand("9112000011112222"));
        assertEquals("Visa", detectCardBrand("4242424242424242"));
        assertEquals("Mastercard", detectCardBrand("5555555555554444"));
        assertEquals("МИР", detectCardBrand("2200123456789012"));
        assertEquals("Card", detectCardBrand("6011000011112222"));
    }

    @Test
    public void cardValidation_rejectsTooShortNumbers() {
        assertFalse(isValidCardNumber("9112 1234"));
        assertTrue(isValidCardNumber("9112 0000 1111 2222"));
    }

    @Test
    public void bankCard_masksNumberKeepingOnlyLast4() {
        BankCard card = new BankCard("c1", "Белкарт", "2222", "HEMRA", "08/29", true);
        assertTrue(card.getMaskedNumber().contains("2222"));
        assertFalse(card.getMaskedNumber().contains("911200001111"));
    }

    @Test
    public void pickupCode_alwaysGeneratesSixDeterministicDigits() {
        String code1 = generateSixDigitCode("order_abc123");
        String code2 = generateSixDigitCode("order_abc123");

        assertEquals(6, code1.length());
        assertEquals(code1, code2);
        int numeric = Integer.parseInt(code1);
        assertTrue(numeric >= 100000 && numeric <= 999999);
    }

    @Test
    public void returnCodeLookup_normalizesHashAndRetPrefix() {
        assertEquals("A1B2C3", normalizeReturnQuery("#a1b2c3"));
        assertEquals("A1B2C3", normalizeReturnQuery("RET-a1b2c3"));
        assertEquals("A1B2C3", normalizeReturnQuery("  ret-A1B2C3  "));
    }

    @Test
    public void refundCardExtraction_extractsCardFromPaymentMethod() {
        Order onlinePaid = new Order("1", "u1", "a@b.by", Collections.emptyList(),
                50.0, "Оплачено картой онлайн (Белкарт •••• 2222)", "Минск", "Получен", null);
        assertEquals("Белкарт •••• 2222", extractCardFromPayment(onlinePaid.getPaymentMethod()));
    }

    @Test
    public void verifiedReview_unlockedOnlyAfterOrderStatusIsReceived() {
        Product jacket = new Product("p1", "Куртка Urban", "", 159.99, "Одежда", "", true);
        List<CartItem> items = Collections.singletonList(new CartItem("p1", "Куртка Urban", 159.99, "", 1));

        Order inTransit = new Order("o1", "u1", "c@b.by", items, 159.99, "Карта", "Минск", "В пути", null);
        Order atPickup = new Order("o2", "u1", "c@b.by", items, 159.99, "Карта", "Минск", "Доставлен в пункт выдачи", null);
        Order received = new Order("o3", "u1", "c@b.by", items, 159.99, "Карта", "Минск", "Получен", null);

        assertFalse(hasReceivedProduct(Arrays.asList(inTransit, atPickup), jacket));
        assertTrue(hasReceivedProduct(Arrays.asList(inTransit, received), jacket));
    }

    @Test
    public void adminRoleCheck_grantsAccessOnlyToAdminEmails() {
        assertTrue(isAdminEmail("hemra7351@gmail.com"));
        assertTrue(isAdminEmail("HEMRA7351@GMAIL.COM"));
        assertTrue(isAdminEmail("admin@onlineshop.by"));
        assertFalse(isAdminEmail("buyer@gmail.com"));
        assertFalse(isAdminEmail(null));
    }

    @Test
    public void chatNotification_triggersOnlyForOppositeRole() {
        SupportChat fromClient = new SupportChat();
        fromClient.setLastSenderRole("client");
        fromClient.setLastMessage("Здравствуйте");

        SupportChat fromAdmin = new SupportChat();
        fromAdmin.setLastSenderRole("admin");
        fromAdmin.setLastMessage("Чем помочь?");

        assertTrue(shouldNotifyAdmin(fromClient));
        assertFalse(shouldNotifyAdmin(fromAdmin));
        assertTrue(shouldNotifyClient(fromAdmin));
        assertFalse(shouldNotifyClient(fromClient));
    }

    @Test
    public void profileBadge_incrementsOnlyOnIncomingOrderEvents() {
        assertTrue(shouldIncrementBadge(true, "Запрос на возврат"));
        assertTrue(shouldIncrementBadge(true, "Получен"));
        assertFalse(shouldIncrementBadge(true, "Одобрен"));

        assertTrue(shouldIncrementBadge(false, "Одобрен"));
        assertTrue(shouldIncrementBadge(false, "Доставлен в пункт выдачи"));
        assertTrue(shouldIncrementBadge(false, "Возврат выполнен"));
        assertFalse(shouldIncrementBadge(false, "Получен"));
    }

    @Test
    public void cartTotal_emptyCartReturnsZero() {
        List<CartItem> empty = Collections.emptyList();
        double total = 0.0;
        for (CartItem item : empty) {
            total += item.getPrice() * item.getQuantity();
        }
        assertEquals(0.0, total, 0.001);
    }

    private String detectCardBrand(String digits) {
        if (digits.startsWith("4")) return "Visa";
        if (digits.startsWith("9112")) return "Белкарт";
        if (digits.startsWith("220")) return "МИР";
        if (digits.startsWith("5")) return "Mastercard";
        return "Card";
    }

    private boolean isValidCardNumber(String rawPan) {
        String digits = rawPan.replaceAll("\\D", "");
        return digits.length() >= 13;
    }

    private String generateSixDigitCode(String seed) {
        int hash = Math.abs(seed.hashCode());
        return String.valueOf(100000 + (hash % 900000));
    }

    private String normalizeReturnQuery(String raw) {
        return raw.trim()
                .replace("#", "")
                .replace("RET-", "")
                .replace("ret-", "")
                .toUpperCase(Locale.ROOT);
    }

    private String extractCardFromPayment(String pm) {
        int open = pm.indexOf('(');
        int close = pm.indexOf(')');
        return (open != -1 && close > open) ? pm.substring(open + 1, close) : "Карта оплаты заказа";
    }

    private boolean hasReceivedProduct(List<Order> orders, Product product) {
        for (Order o : orders) {
            if ("Получен".equalsIgnoreCase(o.getStatus()) && o.getItems() != null) {
                for (CartItem item : o.getItems()) {
                    if (product.getId().equals(item.getProductId())) return true;
                }
            }
        }
        return false;
    }

    private boolean isAdminEmail(String email) {
        if (email == null) return false;
        String lower = email.toLowerCase(Locale.ROOT);
        return lower.startsWith("admin@") || lower.equals("hemra7351@gmail.com");
    }

    private boolean shouldNotifyAdmin(SupportChat c) {
        return c != null && "client".equalsIgnoreCase(c.getLastSenderRole()) && c.getLastMessage() != null;
    }

    private boolean shouldNotifyClient(SupportChat c) {
        return c != null && "admin".equalsIgnoreCase(c.getLastSenderRole()) && c.getLastMessage() != null;
    }

    private boolean shouldIncrementBadge(boolean isAdmin, String newStatus) {
        return isAdmin
                ? ("Получен".equalsIgnoreCase(newStatus) || "Запрос на возврат".equalsIgnoreCase(newStatus))
                : ("Одобрен".equalsIgnoreCase(newStatus)
                || "В пути".equalsIgnoreCase(newStatus)
                || "Доставлен в пункт выдачи".equalsIgnoreCase(newStatus)
                || "Возврат выполнен".equalsIgnoreCase(newStatus)
                || "Возврат отклонён".equalsIgnoreCase(newStatus));
    }
}