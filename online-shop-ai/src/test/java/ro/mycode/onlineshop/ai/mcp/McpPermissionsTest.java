package ro.mycode.onlineshop.ai.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

class McpPermissionsTest {

    @Test
    void everyToolMethodRequiresExactlyThePermissionOfItsTool() {
        // Arrange
        List<Method> toolMethods = Arrays.stream(ShopTools.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(McpTool.class))
                .toList();

        // Act
        List<String> expressions = toolMethods.stream()
                .map(method -> method.getAnnotation(PreAuthorize.class).value())
                .toList();

        // Assert
        assertThat(toolMethods).hasSize(5);
        assertThat(expressions).containsExactlyInAnyOrderElementsOf(toolMethods.stream()
                .map(method -> "hasAuthority('" + McpPermissions.authority(
                        McpPermissions.roleFor(method.getAnnotation(McpTool.class).name()).orElseThrow()) + "')")
                .toList());
    }

    @Test
    void toolIsAllowedWhenTheCallerHoldsItsPermission() {
        // Arrange
        Authentication authentication = new TestingAuthenticationToken("ana", null, "MCP_products.search");

        // Act
        boolean allowed = McpPermissions.isAllowed(authentication, "search_products");

        // Assert
        assertThat(allowed).isTrue();
    }

    @Test
    void toolIsRefusedWhenTheCallerHoldsAnotherPermission() {
        // Arrange
        Authentication authentication = new TestingAuthenticationToken("ana", null, "MCP_products.search");

        // Act
        boolean allowed = McpPermissions.isAllowed(authentication, "get_order");

        // Assert
        assertThat(allowed).isFalse();
    }

    @Test
    void realmRolesAloneGrantNoTool() {
        // Arrange
        Authentication authentication = new TestingAuthenticationToken("admin", null, "ROLE_ADMIN");

        // Act
        boolean allowed = McpPermissions.isAllowed(authentication, "search_products");

        // Assert
        assertThat(allowed).isFalse();
    }

    @Test
    void unknownToolAndMissingAuthenticationAreRefused() {
        // Arrange
        Authentication authentication = new TestingAuthenticationToken("ana", null, "MCP_products.search");

        // Act
        boolean unknownTool = McpPermissions.isAllowed(authentication, "delete_everything");
        boolean noAuthentication = McpPermissions.isAllowed(null, "search_products");

        // Assert
        assertThat(unknownTool).isFalse();
        assertThat(noAuthentication).isFalse();
    }
}
