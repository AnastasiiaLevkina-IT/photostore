
package com.photostore.photostore.service;

import com.photostore.photostore.dto.UserProfileDto;
import com.photostore.photostore.dto.UserRegistrationDto;
import com.photostore.photostore.entity.Cart;
import com.photostore.photostore.entity.Role;
import com.photostore.photostore.entity.User;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.repository.CartRepository;
import com.photostore.photostore.repository.RoleRepository;
import com.photostore.photostore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User register(UserRegistrationDto dto) {

        if (dto.getPassword() == null
                || !dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("Пароли не совпадают");
        }

        String email = normalizeEmail(dto.getEmail());

        if (email.isBlank()) {
            throw new BusinessException("Введите email");
        }

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(
                    "Пользователь с таким email уже существует"
            );
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Роль ROLE_USER не найдена в базе данных"
                        )
                );

        User user = new User();

        user.setFirstName(dto.getFirstName().trim());
        user.setLastName(dto.getLastName().trim());
        user.setEmail(email);
        user.setPhone(normalizeOptional(dto.getPhone()));

        user.setPassword(
                passwordEncoder.encode(dto.getPassword())
        );

        user.setEnabled(true);
        user.getRoles().add(userRole);

        userRepository.save(user);

        Cart cart = new Cart();
        cart.setUser(user);
        cartRepository.save(cart);

        return user;
    }

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);

        return userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Пользователь не найден"
                        )
                );
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(String email) {

        User user = getUserByEmail(email);

        UserProfileDto dto = new UserProfileDto();

        dto.setId(user.getId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setAddress(user.getAddress());

        return dto;
    }

    @Transactional
    public UserProfileDto updateProfile(
            String email,
            UserProfileDto dto
    ) {
        User user = getUserByEmail(email);

        if (dto.getFirstName() == null || dto.getFirstName().isBlank()) {
            throw new BusinessException("Введите имя");
        }

        if (dto.getLastName() == null || dto.getLastName().isBlank()) {
            throw new BusinessException("Введите фамилию");
        }

        if (dto.getFirstName().trim().length() > 100
                || dto.getLastName().trim().length() > 100) {
            throw new BusinessException("Имя и фамилия слишком длинные");
        }

        if (dto.getPhone() != null && dto.getPhone().trim().length() > 30) {
            throw new BusinessException("Номер телефона слишком длинный");
        }

        if (dto.getAddress() != null && dto.getAddress().trim().length() > 500) {
            throw new BusinessException("Адрес слишком длинный");
        }

        user.setFirstName(dto.getFirstName().trim());
        user.setLastName(dto.getLastName().trim());
        user.setPhone(normalizeOptional(dto.getPhone()));
        user.setAddress(normalizeOptional(dto.getAddress()));

        userRepository.save(user);

        return getProfile(user.getEmail());
    }

    private String normalizeEmail(String email) {
        return email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
