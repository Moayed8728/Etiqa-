package com.etiqa.emoney.modules.authentication.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginForm(
        @NotBlank(message = "Enter your username.")
        @Size(max = 64, message = "Use at most 64 characters.")
        @Pattern(regexp = "[a-zA-Z0-9._-]*", message = "Enter a valid username.")
        String username,
        @NotBlank(message = "Enter your password.")
        @Size(max = 72, message = "Use at most 72 characters.")
        String password) {
}
