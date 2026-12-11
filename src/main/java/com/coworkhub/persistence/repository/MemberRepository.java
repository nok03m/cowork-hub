package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByEmailIgnoreCase(String email);

    boolean existsByDocumentNumber(String documentNumber);

    boolean existsByEmailIgnoreCase(String email);

    List<Member> findByStatus(MemberStatus status);

    List<Member> findByFullNameContainingIgnoreCase(String fullName);

    List<Member> findByFullNameContainingIgnoreCaseAndStatus(String fullName, MemberStatus status);

    boolean existsByMembershipPlanId(Long membershipPlanId);
}
