package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;

public record MemberResponse(Long id, String documentNumber, String fullName, String email, MemberStatus status,
        Long planId, String planName, String username) {

    public static MemberResponse from(Member member) {
        String username = member.getUserAccount() == null ? null : member.getUserAccount().getUsername();
        return new MemberResponse(member.getId(), member.getDocumentNumber(), member.getFullName(), member.getEmail(),
                member.getStatus(), member.getMembershipPlan().getId(), member.getMembershipPlan().getName(), username);
    }
}
