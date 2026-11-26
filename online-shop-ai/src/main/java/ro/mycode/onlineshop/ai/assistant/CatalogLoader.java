package ro.mycode.onlineshop.ai.assistant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ro.mycode.onlineshop.ai.assistant.dto.SourceDocument;
import ro.mycode.onlineshop.ai.shop.ShopApiClient;
import ro.mycode.onlineshop.ai.shop.dto.PageResponse;
import ro.mycode.onlineshop.ai.shop.dto.ProductResponse;

@Component
@RequiredArgsConstructor
public class CatalogLoader {

    public static final String KIND = "catalog";

    private static final Map<String, String> CATEGORY_TRANSLATIONS = Map.of(
            "Keyboards", "tastaturi",
            "Mice", "mouse-uri",
            "Monitors", "monitoare",
            "Audio", "căști și boxe",
            "Storage", "stocare, SSD și hard disk-uri");

    private final ShopApiClient shopApiClient;

    public List<SourceDocument> load() {
        List<SourceDocument> documents = new ArrayList<>();
        int page = 0;
        PageResponse<ProductResponse> current;
        do {
            current = shopApiClient.searchProducts(null, null, page++);
            current.content().forEach(product -> documents.add(toDocument(product)));
        } while (page < current.totalPages());
        return documents;
    }

    private SourceDocument toDocument(ProductResponse product) {
        String category = product.category().name();
        String text = "Produs: %s.\nCategorie: %s (%s).\n".formatted(product.name(), category, CATEGORY_TRANSLATIONS.getOrDefault(category, category));
        if (product.description() != null && !product.description().isBlank()) {
            text += "Descriere: %s\n".formatted(product.description());
        }
        text += "Preț: %s lei. Stoc: %d bucăți.".formatted(product.price(), product.stock());
        return new SourceDocument(KIND, product.name(), text);
    }
}
