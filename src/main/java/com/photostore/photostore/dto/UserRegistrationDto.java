
package com.photostore.photostore.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UserRegistrationDto {

    @NotBlank(message = "Введите имя")
    @Size(max = 100, message = "Имя слишком длинное")
    private String firstName;

    @NotBlank(message = "Введите фамилию")
    @Size(max = 100, message = "Фамилия слишком длинная")
    private String lastName;

    @NotBlank(message = "Введите email")
    @Email(message = "Некорректный email")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Введите пароль")
    @Size(
            min = 8,
            max = 72,
            message = "Пароль должен содержать от 8 до 72 символов"
    )
    private String password;

    @NotBlank(message = "Повторите пароль")
    private String confirmPassword;

    @Size(max = 30)
    private String phone;
}
