package ro.mycode.onlineshop;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.support.AuthSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiIT {

    @Autowired
    private MockMvc mockMvc;

    private final AuthSupport auth = new AuthSupport();

    @Test
    void apiDocsDescribeTheShopForAnAdmin() throws Exception {
        // Arrange
        String token = auth.adminToken();

        // Act + Assert
        mockMvc.perform(get("/v3/api-docs").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Online Shop API"))
                .andExpect(jsonPath("$.info.version").value("2.0.0"))
                .andExpect(jsonPath("$.components.securitySchemes.keycloak.type").value("oauth2"))
                .andExpect(jsonPath("$.components.securitySchemes.keycloak.flows.authorizationCode.authorizationUrl")
                        .value(containsString("/protocol/openid-connect/auth")))
                .andExpect(jsonPath("$.components.securitySchemes.keycloak.flows.authorizationCode.tokenUrl")
                        .value(containsString("/protocol/openid-connect/token")));
    }

    @Test
    void yamlExportIsAvailableToAnAdmin() throws Exception {
        // Arrange
        String token = auth.adminToken();

        // Act + Assert
        mockMvc.perform(get("/v3/api-docs.yaml").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("title: Online Shop API")));
    }

    @Test
    void swaggerUiIsAvailableToAnAdmin() throws Exception {
        // Arrange
        String token = auth.adminToken();

        // Act + Assert
        mockMvc.perform(get("/swagger-ui/index.html").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void swaggerUiConfigurationPointsAtTheSwaggerClient() throws Exception {
        // Arrange
        String token = auth.adminToken();

        // Act + Assert
        mockMvc.perform(get("/v3/api-docs/swagger-config").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oauth2RedirectUrl").value(containsString("/swagger-ui/oauth2-redirect.html")));
    }

    @Test
    void docsRequireAToken() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v3/api-docs.yaml")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isUnauthorized());
    }

    @Test
    void docsAreForbiddenToACustomer() throws Exception {
        // Arrange
        String token = auth.customerToken();

        // Act + Assert
        mockMvc.perform(get("/v3/api-docs").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/swagger-ui/index.html").header("Authorization", AuthSupport.bearer(token)))
                .andExpect(status().isForbidden());
    }
}
