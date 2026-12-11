package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, Long> {

    List<MembershipPlan> findAllByOrderByNameAsc();

    Optional<MembershipPlan> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
