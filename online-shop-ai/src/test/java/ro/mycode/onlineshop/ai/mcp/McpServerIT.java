package ro.mycode.onlineshop.ai.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import ro.mycode.onlineshop.ai.TestcontainersConfiguration;
import ro.mycode.onlineshop.ai.support.AuthSupport;
import ro.mycode.onlineshop.ai.support.KeycloakTestContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.rag.index-on-startup=false")
@Import(TestcontainersConfiguration.class)
class McpServerIT {

    private static final String INITIALIZE = """
            {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
            "capabilities":{},"clientInfo":{"name":"it","version":"1"}}}""";
    private static final String INITIALIZED = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}";
    private static final String TOOLS_LIST = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}";

    private static final List<String> receivedAuthorization = new CopyOnWriteArrayList<>();
    private static HttpServer shopApi;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @LocalServerPort
    private int port;

    @BeforeAll
    static void startShopApi() throws Exception {
        shopApi = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        shopApi.createContext("/api/products", exchange -> respondJson(exchange,
                "{\"content\":[],\"page\":0,\"size\":12,\"totalElements\":0,\"totalPages\":0}"));
        shopApi.createContext("/api/categories", exchange -> respondJson(exchange, "[]"));
        shopApi.createContext("/api/orders", exchange -> {
            receivedAuthorization.add(exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION));
            byte[] body = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        shopApi.createContext("/api/admin/orders/9", exchange -> {
            byte[] body = "{\"status\":404,\"title\":\"Not Found\",\"detail\":\"Order with id 9 was not found\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            exchange.sendResponseHeaders(404, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        shopApi.createContext("/api/admin/orders/5", exchange -> {
            receivedAuthorization.add(exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION));
            respondJson(exchange, "{\"id\":5,\"status\":\"NEW\",\"total\":10.00,\"createdAt\":\"2026-11-02T09:30:00Z\","
                    + "\"customerEmail\":\"someone.else@example.com\",\"items\":[]}");
        });
        shopApi.start();
    }

    private static void respondJson(HttpExchange exchange, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    @AfterAll
    static void stopShopApi() {
        shopApi.stop(0);
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.shop.api-url", () -> "http://localhost:" + shopApi.getAddress().getPort());
    }

    @Test
    void mcpWithoutTokenIsUnauthorizedAndPointsToTheResourceMetadata() {
        // Act
        ResponseEntity<String> response = post(null, null, INITIALIZE);

        // Assert
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE))
                .isEqualTo("Bearer resource_metadata=\"http://localhost/.well-known/oauth-protected-resource/mcp\"");
        assertThat(response.getBody()).contains("\"status\":401").contains("Authentication is required to access this resource");
    }

    @Test
    void mcpWithTamperedTokenIsUnauthorized() {
        // Act
        ResponseEntity<String> response = post(new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL) + "x", null, INITIALIZE);

        // Assert
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void mcpRefusesAValidRealmTokenWithoutTheMcpAudience() {
        // Arrange
        String token = new AuthSupport().customerToken();

        // Act
        ResponseEntity<String> response = post(token, null, INITIALIZE);

        // Assert
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE))
                .contains("error=\"invalid_token\"")
                .contains("resource_metadata=\"http://localhost/.well-known/oauth-protected-resource/mcp\"");
    }

    @Test
    void healthIsPublic() {
        // Act
        ResponseEntity<String> response = client().get().uri("/actuator/health").retrieve()
                .onStatus(status -> true, (request, answer) -> { })
                .toEntity(String.class);

        // Assert
        assertThat(response.getStatusCode().value()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/.well-known/oauth-protected-resource", "/.well-known/oauth-protected-resource/mcp"})
    void protectedResourceMetadataIsPublicAtTheRootAndAtThePathSuffix(String path) {
        // Act
        ResponseEntity<String> response = client().get().uri(path).retrieve()
                .onStatus(status -> true, (request, answer) -> { })
                .toEntity(String.class);

        // Assert
        JsonNode metadata = jsonMapper.readTree(response.getBody());
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(metadata.path("resource").asText()).isEqualTo("http://localhost/mcp");
        assertThat(metadata.path("authorization_servers").valueStream().map(JsonNode::asText).toList())
                .containsExactly(KeycloakTestContainer.issuerUri());
        assertThat(metadata.path("scopes_supported").valueStream().map(JsonNode::asText).toList()).containsExactly("mcp");
        assertThat(metadata.path("bearer_methods_supported").valueStream().map(JsonNode::asText).toList()).containsExactly("header");
        assertThat(metadata.path("tls_client_certificate_bound_access_tokens").asBoolean()).isFalse();
    }

    @Test
    void customerSeesOnlyTheToolsItMayCall() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, TOOLS_LIST);

        // Assert
        assertThat(toolNames(response.getBody()))
                .containsExactlyInAnyOrder("search_products", "get_product", "list_categories", "list_my_orders");
    }

    @Test
    void adminSeesAllFiveTools() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.ADMIN_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, TOOLS_LIST);

        // Assert
        assertThat(toolNames(response.getBody()))
                .containsExactlyInAnyOrder("search_products", "get_product", "list_categories", "list_my_orders", "get_order");
    }

    @Test
    void customerMaySearchProducts() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, toolCall("search_products", "{}"));

        // Assert
        assertThat(resultOf(response.getBody()).path("isError").asBoolean()).isFalse();
    }

    @Test
    void customerIsRefusedTheAdminOnlyToolWithAReadableMessage() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, toolCall("get_order", "{\"id\":9}"));

        // Assert
        assertThat(errorText(response.getBody()))
                .isEqualTo("Access denied: missing permission orders.read" + System.lineSeparator()
                        + "Ask an administrator to grant this permission in Keycloak");
        assertThat(response.getBody()).doesNotContain("stackTrace").doesNotContain("AccessDeniedException");
    }

    @Test
    void userWithASinglePermissionCanCallOnlyThatTool() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CATALOG_ONLY_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> listed = post(token, session, TOOLS_LIST);
        ResponseEntity<String> allowed = post(token, session, toolCall("list_categories", "{}"));
        ResponseEntity<String> refused = post(token, session, toolCall("search_products", "{}"));

        // Assert
        assertThat(toolNames(listed.getBody())).containsExactly("list_categories");
        assertThat(resultOf(allowed.getBody()).path("isError").asBoolean()).isFalse();
        assertThat(errorText(refused.getBody())).startsWith("Access denied: missing permission products.search");
    }

    @Test
    void aToolHiddenFromTheListIsStillRefusedWhenCalledByName() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CATALOG_ONLY_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, toolCall("list_my_orders", "{}"));

        // Assert
        assertThat(errorText(response.getBody())).startsWith("Access denied: missing permission orders.read-own");
        assertThat(receivedAuthorization).doesNotContain("Bearer " + token);
    }

    @Test
    void orderToolCallsShopApiWithTheCallerToken() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, toolCall("list_my_orders", "{}"));

        // Assert
        assertThat(resultOf(response.getBody()).path("isError").asBoolean()).isFalse();
        assertThat(receivedAuthorization).contains("Bearer " + token);
    }

    @Test
    void adminReadsAnotherCustomersOrderThroughTheAdminRoute() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.ADMIN_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, toolCall("get_order", "{\"id\":5}"));

        // Assert
        assertThat(resultOf(response.getBody()).path("isError").asBoolean()).isFalse();
        assertThat(response.getBody()).contains("someone.else@example.com");
        assertThat(receivedAuthorization).contains("Bearer " + token);
    }

    @Test
    void unknownArgumentIsRefusedInsteadOfIgnored() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, toolCall("search_products", "{\"query\":\"monitor\"}"));

        // Assert
        assertThat(resultOf(response.getBody()).path("isError").asBoolean()).isTrue();
        assertThat(errorText(response.getBody())).contains("query");
    }

    @Test
    void apiErrorReachesTheCallerAsToolErrorWithTheApiDetail() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.ADMIN_EMAIL);
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, toolCall("get_order", "{\"id\":9}"));

        // Assert
        assertThat(errorText(response.getBody()))
                .isEqualTo("Shop API answered with status 404" + System.lineSeparator() + "Order with id 9 was not found");
    }

    @Test
    void requestWithoutASessionGetsACleanErrorWithoutInternals() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL);

        // Act
        ResponseEntity<String> response = post(token, null, TOOLS_LIST);

        // Assert
        JsonNode error = jsonMapper.readTree(response.getBody());
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(error.path("code").asInt()).isEqualTo(-32601);
        assertThat(error.path("message").asText()).isEqualTo("Session ID missing");
        assertThat(response.getBody()).doesNotContain("stackTrace").doesNotContain("localizedMessage").doesNotContain("cause");
    }

    @Test
    void requestWithAnUnknownSessionGetsACleanErrorWithoutInternals() {
        // Arrange
        String token = new AuthSupport().mcpToken(AuthSupport.CUSTOMER_EMAIL);

        // Act
        ResponseEntity<String> response = post(token, "no-such-session", TOOLS_LIST);

        // Assert
        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).contains("Session not found")
                .doesNotContain("stackTrace").doesNotContain("localizedMessage").doesNotContain("cause");
    }

    private String openSession(String token) {
        ResponseEntity<String> initialized = post(token, null, INITIALIZE);
        String session = initialized.getHeaders().getFirst("Mcp-Session-Id");
        post(token, session, INITIALIZED);
        return session;
    }

    private String toolCall(String name, String arguments) {
        return "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\""
                + name + "\",\"arguments\":" + arguments + "}}";
    }

    private JsonNode resultOf(String body) {
        String json = body.lines().filter(line -> line.startsWith("data:")).map(line -> line.substring(5).trim())
                .findFirst().orElse(body);
        return jsonMapper.readTree(json).path("result");
    }

    private String errorText(String body) {
        JsonNode result = resultOf(body);
        assertThat(result.path("isError").asBoolean()).isTrue();
        return result.path("content").path(0).path("text").asText();
    }

    private List<String> toolNames(String body) {
        String json = body.lines().filter(line -> line.startsWith("data:")).map(line -> line.substring(5).trim())
                .findFirst().orElse(body);
        JsonNode tools = jsonMapper.readTree(json).path("result").path("tools");
        return tools.valueStream().map(tool -> tool.path("name").asText()).toList();
    }

    private ResponseEntity<String> post(String token, String session, String body) {
        return client().post().uri("/mcp")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .headers(headers -> {
                    if (token != null) {
                        headers.setBearerAuth(token);
                    }
                    if (session != null) {
                        headers.add("Mcp-Session-Id", session);
                    }
                })
                .body(body)
                .retrieve()
                .onStatus(status -> true, (request, answer) -> { })
                .toEntity(String.class);
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}
