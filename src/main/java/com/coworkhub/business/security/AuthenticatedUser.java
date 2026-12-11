package com.coworkhub.business.security;

import com.coworkhub.persistence.entity.Role;

public record AuthenticatedUser(Long userId, String username, Role role, Long memberId) {
}
