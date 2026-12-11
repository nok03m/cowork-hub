package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.AuthenticationFailedException;
import com.coworkhub.business.security.AuthenticatedUser;
import com.coworkhub.business.security.JwtService;
import com.coworkhub.business.security.SecurityUtils;
import com.coworkhub.business.service.AuthService;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.repository.UserAccountRepository;
import com.coworkhub.presentation.dto.LoginResponse;
import com.coworkhub.presentation.dto.PerfilResponse;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserDetailsService userDetailsService;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(UserDetailsService userDetailsService, UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userDetailsService = userDetailsService;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(String username, String password) {
        UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException ex) {
            throw new AuthenticationFailedException();
        }
        if (!passwordEncoder.matches(password, userDetails.getPassword())) {
            throw new AuthenticationFailedException();
        }
        UserAccount account = userAccountRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(AuthenticationFailedException::new);
        String token = jwtService.generateToken(account);
        return new LoginResponse(token, "Bearer", jwtService.expirationMinutes() * 60);
    }

    @Override
    @Transactional(readOnly = true)
    public PerfilResponse perfil() {
        AuthenticatedUser user = SecurityUtils.currentUser().orElseThrow(AuthenticationFailedException::new);
        return new PerfilResponse(user.username(), user.role(), user.memberId());
    }
}
