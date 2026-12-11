package com.coworkhub.business.security;

import com.coworkhub.business.exception.ForbiddenException;
import com.coworkhub.persistence.entity.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<AuthenticatedUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    /** MEMBER principals may only access their own data; other roles pass. No-op when unauthenticated (tests). */
    public static void requireOwnMemberData(Long memberId) {
        currentUser().ifPresent(user -> {
            if (user.role() == Role.MEMBER && (user.memberId() == null || !user.memberId().equals(memberId))) {
                throw new ForbiddenException("Members can only access their own data");
            }
        });
    }
}
