package ro.mycode.onlineshop.users.model;

import java.util.EnumSet;
import java.util.Set;

public enum Role {
    CUSTOMER(EnumSet.of(Permission.CART_MANAGE, Permission.ORDER_CREATE, Permission.ORDER_READ_OWN)),
    ADMIN(EnumSet.allOf(Permission.class));

    private final Set<Permission> permissions;

    Role(Set<Permission> permissions) {
        this.permissions = permissions;
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }
}
