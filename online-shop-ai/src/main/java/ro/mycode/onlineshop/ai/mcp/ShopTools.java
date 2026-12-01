package ro.mycode.onlineshop.ai.mcp;

import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authorization.method.HandleAuthorizationDenied;
import org.springframework.stereotype.Component;
import ro.mycode.onlineshop.ai.shop.ShopApiClient;
import ro.mycode.onlineshop.ai.shop.ShopApiException;
import ro.mycode.onlineshop.ai.shop.dto.CategoryResponse;
import ro.mycode.onlineshop.ai.shop.dto.OrderResponse;
import ro.mycode.onlineshop.ai.shop.dto.PageResponse;
import ro.mycode.onlineshop.ai.shop.dto.ProductResponse;

@Component
@RequiredArgsConstructor
@HandleAuthorizationDenied(handlerClass = McpAccessDeniedHandler.class)
public class ShopTools {

    private final ShopApiClient shopApiClient;

    @McpTool(name = "search_products",
            description = "Searches the product catalog. Returns one page of 12 products, each with id, name, "
                    + "description, price, stock and category, plus the paging fields totalPages and totalElements.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true))
    @PreAuthorize("hasAuthority('MCP_products.search')")
    public PageResponse<ProductResponse> searchProducts(
            @McpToolParam(description = "Text to look for in the product name; omit to list every product", required = false) String search,
            @McpToolParam(description = "Only products of this category id; omit for all categories", required = false) Long categoryId,
            @McpToolParam(description = "Zero-based page number; omit for the first page", required = false) Integer page) {
        return call(() -> shopApiClient.searchProducts(search, categoryId, page == null ? 0 : page));
    }

    @McpTool(name = "get_product",
            description = "Returns one product by id, with description, price, stock and category. Fails if the product does not exist.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true))
    @PreAuthorize("hasAuthority('MCP_products.read')")
    public ProductResponse getProduct(
            @McpToolParam(description = "The product id", required = true) Long id) {
        return call(() -> shopApiClient.getProduct(id));
    }

    @McpTool(name = "list_categories",
            description = "Lists all product categories with their ids, sorted by name. Use the ids to filter search_products.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true))
    @PreAuthorize("hasAuthority('MCP_categories.list')")
    public List<CategoryResponse> listCategories() {
        return call(shopApiClient::listCategories);
    }

    @McpTool(name = "list_my_orders",
            description = "Lists the orders of the signed-in user, newest first, with status, total and items.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true))
    @PreAuthorize("hasAuthority('MCP_orders.read-own')")
    public List<OrderResponse> listMyOrders() {
        return call(shopApiClient::listMyOrders);
    }

    @McpTool(name = "get_order",
            description = "Admin only: returns any customer's order by id, with status, total, customer email and items. Fails if the order does not exist.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, idempotentHint = true))
    @PreAuthorize("hasAuthority('MCP_orders.read')")
    public OrderResponse getOrder(
            @McpToolParam(description = "The order id", required = true) Long id) {
        return call(() -> shopApiClient.getOrder(id));
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (ShopApiException exception) {
            throw new IllegalStateException("Shop API answered with status " + exception.getStatus(), exception);
        }
    }
}
