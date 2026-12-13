package com.nevermiss.security;

import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import com.nevermiss.user.UserService;

@Service
public class NeverMissOidcUserService extends OidcUserService {

    private final UserService userService;

    public NeverMissOidcUserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request) {
        OidcUser oidcUser = super.loadUser(request);
        userService.upsertOnLogin(
                oidcUser.getSubject(),
                oidcUser.getEmail(),
                oidcUser.getFullName());
        return oidcUser;
    }
}