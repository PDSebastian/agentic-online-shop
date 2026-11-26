package ro.mycode.onlineshop.ai.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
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
import ro.mycode.onlineshop.ai.security.JwtTestTokens;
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
        shopApi.createContext("/api/orders", exchange -> {
            receivedAuthorization.add(exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION));
            byte[] body = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        shopApi.createContext("/api/orders/9", exchange -> {
            byte[] body = "{\"status\":404,\"title\":\"Not Found\",\"detail\":\"Order with id 9 was not found\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            exchange.sendResponseHeaders(404, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        shopApi.start();
    }

    @AfterAll
    static void stopShopApi() {
        shopApi.stop(0);
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> JwtTestTokens.SECRET);
        registry.add("app.shop.api-url", () -> "http://localhost:" + shopApi.getAddress().getPort());
    }

    @Test
    void mcpWithoutTokenIsUnauthorized() {
        // Act
        ResponseEntity<String> response = post(null, null, INITIALIZE);

        // Assert
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).contains("\"status\":401").contains("Authentication is required to access this resource");
    }

    @Test
    void mcpWithTamperedTokenIsUnauthorized() {
        // Act
        ResponseEntity<String> response = post(JwtTestTokens.customer() + "x", null, INITIALIZE);

        // Assert
        assertThat(response.getStatusCode().value()).isEqualTo(401);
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

    @Test
    void toolsListReturnsTheFiveShopTools() {
        // Arrange
        String token = JwtTestTokens.customer();
        String session = openSession(token);

        // Act
        ResponseEntity<String> response = post(token, session, TOOLS_LIST);

        // Assert
        assertThat(toolNames(response.getBody()))
                .containsExactlyInAnyOrder("search_products", "get_product", "list_categories", "list_my_orders", "get_order");
    }

    @Test
    void orderToolCallsShopApiWithTheCallerToken() {
        // Arrange
        String token = JwtTestTokens.customer();
        String session = openSession(token);
        String call = "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"list_my_orders\",\"arguments\":{}}}";

        // Act
        ResponseEntity<String> response = post(token, session, call);

        // Assert
        assertThat(response.getBody()).doesNotContain("\"isError\":true");
        assertThat(receivedAuthorization).contains("Bearer " + token);
    }

    @Test
    void apiErrorReachesTheCallerAsToolErrorWithTheApiDetail() {
        // Arrange
        String token = JwtTestTokens.customer();
        String session = openSession(token);
        String call = "{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"tools/call\",\"params\":{\"name\":\"get_order\",\"arguments\":{\"id\":9}}}";

        // Act
        ResponseEntity<String> response = post(token, session, call);

        // Assert
        assertThat(errorText(response.getBody()))
                .isEqualTo("Shop API answered with status 404" + System.lineSeparator() + "Order with id 9 was not found");
    }

    private String openSession(String token) {
        ResponseEntity<String> initialized = post(token, null, INITIALIZE);
        String session = initialized.getHeaders().getFirst("Mcp-Session-Id");
        post(token, session, INITIALIZED);
        return session;
    }

    private String errorText(String body) {
        String json = body.lines().filter(line -> line.startsWith("data:")).map(line -> line.substring(5).trim())
                .findFirst().orElse(body);
        JsonNode result = jsonMapper.readTree(json).path("result");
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
