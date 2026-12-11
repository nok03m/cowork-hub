package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.MembershipPlanRequest;
import com.coworkhub.presentation.dto.MembershipPlanResponse;

import java.util.List;

public interface MembershipPlanService {

    List<MembershipPlanResponse> list();

    MembershipPlanResponse getById(Long id);

    MembershipPlanResponse create(MembershipPlanRequest request);

    MembershipPlanResponse update(Long id, MembershipPlanRequest request);

    void delete(Long id);
}
