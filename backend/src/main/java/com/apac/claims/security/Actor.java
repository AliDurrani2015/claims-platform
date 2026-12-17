package com.apac.claims.security;

import com.apac.claims.claim.Market;
import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;

/** Who is acting, taken from the verified token. A null market means all markets. */
public record Actor(String username, Role role, Market market) {

    public enum Role { CLAIMANT, OFFICER, MANAGER }

    public static Actor from(Jwt jwt) {
        String market = jwt.getClaimAsString("market");
        return new Actor(jwt.getSubject(), Role.valueOf(jwt.getClaimAsString("role")),
                market == null ? null : Market.valueOf(market));
    }

    public boolean isManager() { return role == Role.MANAGER; }

    public List<Market> markets() { return market == null ? List.of(Market.values()) : List.of(market); }
}
