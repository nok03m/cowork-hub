package com.coworkhub.presentation.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MemberUpdateRequest(
        @NotBlank String fullName,
        @NotBlank @Email String email,
        @NotNull Long planId) {
}
