package com.nevermiss.security;

import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import com.nevermiss.audit.AuditService;
import com.nevermiss.user.User;
import com.nevermiss.user.UserService;

@Service
public class NeverMissOidcUserService extends OidcUserService {

    private final UserService userService;
    private final AuditService audit;

    public NeverMissOidcUserService(UserService userService, AuditService audit) {
        this.userService = userService;
        this.audit = audit;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request) {
        OidcUser oidcUser = super.loadUser(request);
        User user = userService.upsertOnLogin(
                oidcUser.getSubject(),
                oidcUser.getEmail(),
                oidcUser.getFullName());
        audit.record(user.getId(), "USER_SIGNED_IN");
        return oidcUser;
    }
}