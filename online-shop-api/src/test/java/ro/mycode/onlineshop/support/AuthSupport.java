package ro.mycode.onlineshop.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

public final class AuthSupport {

    public static final String ADMIN_EMAIL = "admin@onlineshop.local";
    public static final String ADMIN_PASSWORD = "admin-password-change-me";
    public static final String CUSTOMER_PASSWORD = "customer-pass-123";

    private final MockMvc mockMvc;

    public AuthSupport(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    public String adminToken() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    public String registerCustomer() throws Exception {
        return registerCustomer("customer-" + UUID.randomUUID() + "@example.com");
    }

    public String registerCustomer(String email) throws Exception {
        String body = """
                {"email": "%s", "password": "%s", "fullName": "Test Customer"}
                """.formatted(email, CUSTOMER_PASSWORD);
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    public String login(String email, String password) throws Exception {
        String body = """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }
}
