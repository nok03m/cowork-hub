package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.LoginResponse;
import com.coworkhub.presentation.dto.PerfilResponse;

public interface AuthService {

    LoginResponse login(String username, String password);

    PerfilResponse perfil();
}
