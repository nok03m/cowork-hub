package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.MembershipPlanService;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.presentation.dto.MembershipPlanRequest;
import com.coworkhub.presentation.dto.MembershipPlanResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MembershipPlanServiceImpl implements MembershipPlanService {

    private final MembershipPlanRepository planRepository;
    private final MemberRepository memberRepository;

    public MembershipPlanServiceImpl(MembershipPlanRepository planRepository, MemberRepository memberRepository) {
        this.planRepository = planRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipPlanResponse> list() {
        return planRepository.findAllByOrderByNameAsc().stream().map(MembershipPlanResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MembershipPlanResponse getById(Long id) {
        return MembershipPlanResponse.from(findOrThrow(id));
    }

    @Override
    @Transactional
    public MembershipPlanResponse create(MembershipPlanRequest request) {
        ensureNameAvailable(request.name(), null);
        MembershipPlan plan = new MembershipPlan(request.name(), request.includedHoursPerMonth(),
                request.overageDiscount(), request.maxActiveBookings());
        return MembershipPlanResponse.from(planRepository.save(plan));
    }

    @Override
    @Transactional
    public MembershipPlanResponse update(Long id, MembershipPlanRequest request) {
        MembershipPlan plan = findOrThrow(id);
        ensureNameAvailable(request.name(), id);
        plan.setName(request.name());
        plan.setIncludedHoursPerMonth(request.includedHoursPerMonth());
        plan.setOverageDiscount(request.overageDiscount());
        plan.setMaxActiveBookings(request.maxActiveBookings());
        return MembershipPlanResponse.from(plan);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findOrThrow(id);
        if (memberRepository.existsByMembershipPlanId(id)) {
            throw new BusinessRuleException("RN-12", "Cannot delete a plan with members");
        }
        planRepository.deleteById(id);
    }

    private void ensureNameAvailable(String name, Long excludeId) {
        planRepository.findByNameIgnoreCase(name)
                .ifPresent(existing -> {
                    if (excludeId == null || !existing.getId().equals(excludeId)) {
                        throw new BusinessRuleException("RN-11", "Membership plan name already exists: " + name);
                    }
                });
    }

    private MembershipPlan findOrThrow(Long id) {
        return planRepository.findById(id).orElseThrow(() -> new NotFoundException("MembershipPlan", id));
    }
}
