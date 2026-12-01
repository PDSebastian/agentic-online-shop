package ro.mycode.onlineshop.ai.mcp;

import org.aopalliance.intercept.MethodInvocation;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.authorization.method.MethodAuthorizationDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class McpAccessDeniedHandler implements MethodAuthorizationDeniedHandler {

    @Override
    public Object handleDeniedInvocation(MethodInvocation invocation, AuthorizationResult result) {
        McpTool tool = AnnotationUtils.findAnnotation(invocation.getMethod(), McpTool.class);
        String role = McpPermissions.roleFor(tool.name()).orElseThrow();
        throw new AccessDeniedException("Access denied: missing permission " + role,
                new AccessDeniedException("Ask an administrator to grant this permission in Keycloak"));
    }
}
