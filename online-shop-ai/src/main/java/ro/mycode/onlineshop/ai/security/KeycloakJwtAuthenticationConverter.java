package ro.mycode.onlineshop.ai.security;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import ro.mycode.onlineshop.ai.mcp.McpPermissions;

public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final String mcpClientId;

    public KeycloakJwtAuthenticationConverter(String mcpClientId) {
        this.mcpClientId = mcpClientId;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        realmRoles(jwt).forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        mcpRoles(jwt).forEach(role -> authorities.add(new SimpleGrantedAuthority(McpPermissions.authority(role))));
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    private List<?> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        return realmAccess != null && realmAccess.get("roles") instanceof List<?> roles ? roles : List.of();
    }

    private List<?> mcpRoles(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        return resourceAccess != null
                && resourceAccess.get(mcpClientId) instanceof Map<?, ?> client
                && client.get("roles") instanceof List<?> roles ? roles : List.of();
    }
}
