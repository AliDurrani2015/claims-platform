package com.apac.claims.demo;

import com.apac.claims.claim.ClaimRepository;
import com.apac.claims.claim.ClaimRequests.Amount;
import com.apac.claims.claim.ClaimRequests.Submit;
import com.apac.claims.claim.ClaimService;
import com.apac.claims.claim.ClaimType;
import com.apac.claims.claim.Market;
import com.apac.claims.security.Actor;
import com.apac.claims.security.DemoUsers;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Sample claims, created through the real service so they obey the same rules as user input. */
@Component
@ConditionalOnProperty("app.seed-demo-data")
public class DemoDataSeeder implements CommandLineRunner {

    private final ClaimService service;
    private final ClaimRepository claims;
    private final DemoUsers users;

    public DemoDataSeeder(ClaimService service, ClaimRepository claims, DemoUsers users) {
        this.service = service;
        this.claims = claims;
        this.users = users;
    }

    @Override
    public void run(String... args) {
        if (claims.count() > 0) return;
        Actor alice = user("alice"), bob = user("bob"), sg = user("officer.sg"), sg2 = user("officer2.sg"),
                my = user("officer.my");

        submit(alice, ClaimType.MOTOR, Market.SG, "4200", "Rear-ended at a junction on Orchard Road");
        submit(bob, ClaimType.PROPERTY, Market.SG, "18500", "Kitchen fire damaged cabinets and ceiling");
        submit(bob, ClaimType.MOTOR, Market.TH, "85000", "Motorcycle hit the passenger door in Bangkok");

        UUID inReview = submit(alice, ClaimType.PROPERTY, Market.SG, "7600", "Burst pipe flooded the living room");
        service.pickUp(sg, inReview);
        service.setReserve(sg, inReview, new Amount(new BigDecimal("6800")));

        UUID waiting = submit(alice, ClaimType.MOTOR, Market.MY, "12000", "Flood water entered the car in Klang");
        service.pickUp(my, waiting);
        service.requestInformation(my, waiting, "Please send the workshop's repair estimate.");

        UUID settled = submit(bob, ClaimType.MOTOR, Market.SG, "1900", "Cracked windscreen from road debris");
        service.pickUp(sg, settled);
        service.approve(sg, settled, new Amount(new BigDecimal("1750")));
        service.settle(sg2, settled); // not the approver
    }

    private UUID submit(Actor who, ClaimType type, Market market, String amount, String description) {
        return service.submit(who, new Submit(type, market, "POL-" + market + "-1001",
                LocalDate.now().minusDays(3), description, new BigDecimal(amount))).id();
    }

    private Actor user(String name) { return users.find(name).orElseThrow(); }
}
