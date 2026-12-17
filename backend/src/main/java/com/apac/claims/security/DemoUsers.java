package com.apac.claims.security;

import com.apac.claims.claim.Market;
import com.apac.claims.security.Actor.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Stand-in for the company identity provider. All demo users share one password. */
@Component
public class DemoUsers {

    private static final List<Actor> USERS = List.of(
            new Actor("alice", Role.CLAIMANT, null),
            new Actor("bob", Role.CLAIMANT, null),
            new Actor("officer.sg", Role.OFFICER, Market.SG),
            new Actor("officer2.sg", Role.OFFICER, Market.SG),
            new Actor("officer.my", Role.OFFICER, Market.MY),
            new Actor("manager", Role.MANAGER, null));

    private final PasswordEncoder encoder;
    private final String passwordHash;

    public DemoUsers(PasswordEncoder encoder) {
        this.encoder = encoder;
        this.passwordHash = encoder.encode("demo123");
    }

    public Optional<Actor> authenticate(String username, String password) {
        return find(username).filter(u -> encoder.matches(password, passwordHash));
    }

    public Optional<Actor> find(String username) {
        return USERS.stream().filter(u -> u.username().equals(username)).findFirst();
    }
}
