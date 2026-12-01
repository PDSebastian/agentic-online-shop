package ro.mycode.onlineshop.system;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String KEYCLOAK = "keycloak";
    private static final String OPENID = "openid";

    @Bean
    public OpenAPI onlineShopOpenApi(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri) {
        String openIdConnect = issuerUri + "/protocol/openid-connect";
        return new OpenAPI()
                .info(new Info()
                        .title("Online Shop API")
                        .version("2.0.0")
                        .description("Products, categories, cart and orders; accounts and tokens come from Keycloak"))
                .components(new Components().addSecuritySchemes(KEYCLOAK, new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(new OAuthFlows().authorizationCode(new OAuthFlow()
                                .authorizationUrl(openIdConnect + "/auth")
                                .tokenUrl(openIdConnect + "/token")
                                .scopes(new Scopes().addString(OPENID, "OpenID Connect"))))))
                .addSecurityItem(new SecurityRequirement().addList(KEYCLOAK, OPENID));
    }
}
