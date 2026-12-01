package ro.mycode.onlineshop.ai.mcp;

import java.util.Map;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

public final class McpPermissions {

    public static final String AUTHORITY_PREFIX = "MCP_";

    private static final Map<String, String> ROLE_BY_TOOL = Map.of(
            "search_products", "products.search",
            "get_product", "products.read",
            "list_categories", "categories.list",
            "list_my_orders", "orders.read-own",
            "get_order", "orders.read");

    private McpPermissions() {
    }

    public static String authority(Object role) {
        return AUTHORITY_PREFIX + role;
    }

    public static Optional<String> roleFor(String toolName) {
        return Optional.ofNullable(ROLE_BY_TOOL.get(toolName));
    }

    public static boolean isAllowed(Authentication authentication, String toolName) {
        if (authentication == null) {
            return false;
        }
        return roleFor(toolName)
                .map(role -> authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .anyMatch(authority(role)::equals))
                .orElse(false);
    }
}
