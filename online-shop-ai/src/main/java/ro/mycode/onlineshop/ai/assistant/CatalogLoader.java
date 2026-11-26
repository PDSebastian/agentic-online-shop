package ro.mycode.onlineshop.ai.assistant;

import java.util.ArrayList;
import java.util.List;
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
        String text = "# %s\n\nCategorie: %s\n\n%s\n\nPreț: %s lei. Stoc: %d bucăți."
                .formatted(product.name(), product.category().name(), product.description(), product.price(), product.stock());
        return new SourceDocument(KIND, product.name(), text);
    }
}
