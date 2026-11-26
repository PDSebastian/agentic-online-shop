package ro.mycode.onlineshop.users.mapper;

import ro.mycode.onlineshop.users.dto.UserResponse;
import ro.mycode.onlineshop.users.model.Permission;
import ro.mycode.onlineshop.users.model.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getRole().getPermissions().stream().map(Permission::name).toList());
    }
}
