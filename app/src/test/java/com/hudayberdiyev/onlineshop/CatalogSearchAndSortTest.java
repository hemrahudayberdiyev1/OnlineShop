package com.hudayberdiyev.onlineshop;

import com.hudayberdiyev.onlineshop.data.model.Product;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CatalogSearchAndSortTest {

    private static final Locale RU_LOCALE = new Locale("ru", "RU");
    private List<Product> catalog;

    @Before
    public void setUp() {
        catalog = Arrays.asList(
                new Product("1", "Носки тёплые WoolMix", "С добавлением шерсти мериноса для зимы", 19.49, "Носки", "", true),
                new Product("2", "Куртка демисезонная Urban", "Водоотталкивающая мембрана, чёрный цвет", 159.99, "Одежда", "", true),
                new Product("3", "Кроссовки беговые AirPulse", "Лёгкая подошва, красный цвет", 145.69, "Обувь", "", true),
                new Product("4", "Смартфон Galaxy Pro 256GB", "AMOLED 120 Гц, камера 108 Мп", 1849.99, "Телефоны", "", true),
                new Product("5", "Футболка базовая White", "100% органический хлопок, белый цвет", 34.99, "Футболки", "", true)
        );
    }

    @Test
    public void search_findsProductWithYoNormalizedToYe() {
        List<Product> result = filterCatalog("теплые носки", "Все", Collections.emptySet(), 0);
        assertEquals(1, result.size());
        assertEquals("1", result.get(0).getId());
    }

    @Test
    public void search_handlesRussianWordEndings() {
        List<Product> result = filterCatalog("куртку", "Все", Collections.emptySet(), 0);
        assertEquals(1, result.size());
        assertEquals("2", result.get(0).getId());
    }

    @Test
    public void search_handlesMultipleWordsInAnyOrder() {
        List<Product> result = filterCatalog("красные кроссовки", "Все", Collections.emptySet(), 0);
        assertEquals(1, result.size());
        assertEquals("3", result.get(0).getId());
    }

    @Test
    public void search_isCaseInsensitiveAndMatchesEnglishModel() {
        List<Product> result = filterCatalog("GALAXY pro", "Все", Collections.emptySet(), 0);
        assertEquals(1, result.size());
        assertEquals("4", result.get(0).getId());
    }

    @Test
    public void search_ignoresActiveCategoryFilter() {
        // Выбрана категория "Носки", но поиск ищет по всему каталогу
        List<Product> result = filterCatalog("смартфон", "Носки", Collections.emptySet(), 0);
        assertEquals(1, result.size());
        assertEquals("4", result.get(0).getId());
    }

    @Test
    public void search_unknownQueryReturnsEmptyList() {
        List<Product> result = filterCatalog("холодильник", "Все", Collections.emptySet(), 0);
        assertTrue(result.isEmpty());
    }

    @Test
    public void categoryFilter_returnsOnlySelectedCategory() {
        List<Product> result = filterCatalog("", "Одежда", Collections.emptySet(), 0);
        assertEquals(1, result.size());
        assertEquals("Куртка демисезонная Urban", result.get(0).getName());
    }

    @Test
    public void favoritesFilter_returnsOnlyFavoriteProducts() {
        Set<String> favs = new HashSet<>(Arrays.asList("2", "5"));
        List<Product> result = filterCatalog("", "Избранное", favs, 0);
        assertEquals(2, result.size());
    }

    @Test
    public void sortOrder_ascendingOrdersFromCheapestToMostExpensive() {
        List<Product> result = filterCatalog("", "Все", Collections.emptySet(), 1);
        assertEquals(19.49, result.get(0).getPrice(), 0.001);
        assertEquals(1849.99, result.get(result.size() - 1).getPrice(), 0.001);
    }

    @Test
    public void sortOrder_descendingOrdersFromMostExpensiveToCheapest() {
        List<Product> result = filterCatalog("", "Все", Collections.emptySet(), 2);
        assertEquals(1849.99, result.get(0).getPrice(), 0.001);
        assertEquals(19.49, result.get(result.size() - 1).getPrice(), 0.001);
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

        for (String token : normalizedQuery.split(" ")) {
            if (token.isEmpty()) continue;
            if (haystack.contains(token)) continue;
            if (token.length() >= 5 && haystack.contains(token.substring(0, token.length() - 2))) continue;
            if (token.length() == 4 && haystack.contains(token.substring(0, 3))) continue;
            return false;
        }
        return true;
    }

    private List<Product> filterCatalog(String query, String category, Set<String> favs, int sortOrder) {
        List<Product> result = new ArrayList<>();
        String normalizedQuery = normalizeText(query);
        boolean isSearching = !normalizedQuery.isEmpty();

        for (Product p : catalog) {
            boolean matchesCategory;
            if (isSearching || "Все".equalsIgnoreCase(category)) {
                matchesCategory = true;
            } else if ("Избранное".equalsIgnoreCase(category)) {
                matchesCategory = p.getId() != null && favs.contains(p.getId());
            } else {
                matchesCategory = p.getCategory() != null && p.getCategory().equalsIgnoreCase(category);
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
        return result;
    }
}