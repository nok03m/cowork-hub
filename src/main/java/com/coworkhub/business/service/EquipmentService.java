package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.NamedRequest;
import com.coworkhub.presentation.dto.NamedResponse;

import java.util.List;

public interface EquipmentService {

    List<NamedResponse> list();

    NamedResponse getById(Long id);

    NamedResponse create(NamedRequest request);

    NamedResponse update(Long id, NamedRequest request);

    void delete(Long id);
}
