package com.etiqa.emoney.security;

import com.etiqa.emoney.modules.authentication.model.Role;
import com.etiqa.emoney.modules.authentication.model.UserAccount;
import java.io.Serializable;
import java.security.Principal;

public record AccountPrincipal(long id, String username, String displayName, Role role)
        implements Principal, Serializable {
    public AccountPrincipal(UserAccount user) {
        this(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole());
    }

    @Override
    public String getName() {
        return username;
    }
}
