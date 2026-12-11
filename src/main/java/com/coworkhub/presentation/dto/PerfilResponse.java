package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.Role;

public record PerfilResponse(String username, Role role, Long memberId) {
}
