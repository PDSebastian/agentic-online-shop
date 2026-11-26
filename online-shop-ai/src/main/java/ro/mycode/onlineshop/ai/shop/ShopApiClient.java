package ro.mycode.onlineshop.ai.shop;

import java.util.List;
import java.util.Optional;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ro.mycode.onlineshop.ai.shop.dto.CategoryResponse;
import ro.mycode.onlineshop.ai.shop.dto.OrderResponse;
import ro.mycode.onlineshop.ai.shop.dto.PageResponse;
import ro.mycode.onlineshop.ai.shop.dto.ProductResponse;
import ro.mycode.onlineshop.ai.system.AppProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ShopApiClient {

    private static final int PAGE_SIZE = 12;

    private final RestClient restClient;

    public ShopApiClient(RestClient.Builder builder, AppProperties properties, JsonMapper jsonMapper) {
        this.restClient = builder
                .baseUrl(properties.shop().apiUrl())
                .defaultStatusHandler(status -> status.is4xxClientError() || status.is5xxServerError(), (request, response) -> {
                    int status = response.getStatusCode().value();
                    JsonNode detail = jsonMapper.readTree(response.getBody()).path("detail");
                    throw new ShopApiException(status,
                            detail.isTextual() ? detail.asText() : "Shop API answered with status " + status);
                })
                .build();
    }

    public PageResponse<ProductResponse> searchProducts(String search, Long categoryId, int page) {
        return restClient.get()
                .uri(uri -> uri.path("/api/products")
                        .queryParamIfPresent("search", Optional.ofNullable(search))
                        .queryParamIfPresent("categoryId", Optional.ofNullable(categoryId))
                        .queryParam("page", page)
                        .queryParam("size", PAGE_SIZE)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }

    public ProductResponse getProduct(Long id) {
        return restClient.get().uri("/api/products/{id}", id).retrieve().body(ProductResponse.class);
    }

    public List<CategoryResponse> listCategories() {
        return restClient.get().uri("/api/categories").retrieve().body(new ParameterizedTypeReference<>() {
        });
    }

    public List<OrderResponse> listMyOrders() {
        return restClient.get()
                .uri("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, bearer())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }

    public OrderResponse getOrder(Long id) {
        return restClient.get()
                .uri("/api/orders/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer())
                .retrieve()
                .body(OrderResponse.class);
    }

    private String bearer() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return "Bearer " + authentication.getCredentials();
    }
}
