
package com.photostore.photostore.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UserProfileDto {

    private Long id;

    @NotBlank(message = "Введите имя")
    @Size(max = 100)
    private String firstName;

    @NotBlank(message = "Введите фамилию")
    @Size(max = 100)
    private String lastName;

    @NotBlank(message = "Введите email")
    @Email(message = "Некорректный email")
    @Size(max = 150)
    private String email;

    @Size(max = 30)
    private String phone;

    @Size(max = 500)
    private String address;
}
