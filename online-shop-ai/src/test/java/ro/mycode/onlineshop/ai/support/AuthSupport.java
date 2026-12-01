package ro.mycode.onlineshop.ai.support;

import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

public final class AuthSupport {

    public static final String ADMIN_EMAIL = "admin@onlineshop.test";
    public static final String CUSTOMER_EMAIL = "ana@onlineshop.test";
    public static final String OTHER_CUSTOMER_EMAIL = "bob@onlineshop.test";
    public static final String CATALOG_ONLY_EMAIL = "catalog@onlineshop.test";
    public static final String PASSWORD = "test-password-123";

    public String adminToken() {
        return token(ADMIN_EMAIL, PASSWORD);
    }

    public String customerToken() {
        return token(CUSTOMER_EMAIL, PASSWORD);
    }

    public String otherCustomerToken() {
        return token(OTHER_CUSTOMER_EMAIL, PASSWORD);
    }

    public String mcpToken(String email) {
        return token(email, PASSWORD, "mcp");
    }

    public String token(String email, String password) {
        return token(email, password, null);
    }

    public String token(String email, String password, String scope) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", "online-shop-cli");
        form.add("username", email);
        form.add("password", password);
        if (scope != null) {
            form.add("scope", scope);
        }
        JsonNode response = RestClient.create().post()
                .uri(KeycloakTestContainer.issuerUri() + "/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
        return response.path("access_token").asText();
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }
}
