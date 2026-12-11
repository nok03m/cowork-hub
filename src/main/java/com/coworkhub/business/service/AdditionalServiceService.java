package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.AdditionalServiceRequest;
import com.coworkhub.presentation.dto.AdditionalServiceResponse;

import java.util.List;

public interface AdditionalServiceService {

    List<AdditionalServiceResponse> list();

    AdditionalServiceResponse getById(Long id);

    AdditionalServiceResponse create(AdditionalServiceRequest request);

    AdditionalServiceResponse update(Long id, AdditionalServiceRequest request);

    void delete(Long id);
}
