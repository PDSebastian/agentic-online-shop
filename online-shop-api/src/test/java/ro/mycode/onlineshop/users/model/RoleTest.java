package ro.mycode.onlineshop.users.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RoleTest {

    @Test
    void customerHasOnlyCartAndOrderPermissions() {
        // Act
        var permissions = Role.CUSTOMER.getPermissions();

        // Assert
        assertThat(permissions).containsExactlyInAnyOrder(
                Permission.CART_MANAGE, Permission.ORDER_CREATE, Permission.ORDER_READ_OWN);
    }

    @Test
    void adminHasEveryPermission() {
        // Act
        var permissions = Role.ADMIN.getPermissions();

        // Assert
        assertThat(permissions).containsExactlyInAnyOrder(Permission.values());
    }
}
