package ro.mycode.onlineshop.users.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.mycode.onlineshop.users.dto.UserResponse;
import ro.mycode.onlineshop.users.exceptions.UserNotFoundException;
import ro.mycode.onlineshop.users.mapper.UserMapper;
import ro.mycode.onlineshop.users.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserQueryServiceImpl implements UserQueryService {

    private final UserRepository userRepository;

    @Override
    public UserResponse findByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(UserMapper::toResponse)
                .orElseThrow(() -> new UserNotFoundException(email));
    }
}
