package ro.mycode.onlineshop.users.service;

import ro.mycode.onlineshop.users.dto.UserResponse;

public interface UserQueryService {

    UserResponse findByEmail(String email);
}
