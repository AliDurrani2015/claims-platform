package com.apac.claims.claim;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Real HTTP layer, security, database and outbox together. */
@SpringBootTest(properties = {
        "app.seed-demo-data=false", "app.outbox.poll-ms=100", "spring.datasource.url=jdbc:h2:mem:api-test;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class ClaimApiTest {

    @Autowired
    MockMvc mvc;

    @Test
    void claimGoesFromSubmissionToSettlementAndTheClaimantIsNotified() throws Exception {
        String id = submit("alice", "SG", "5000");
        staff("officer.sg", id, "pick-up", "{}").andExpect(status().isOk());
        staff("officer.sg", id, "request-information", "{\"question\":\"Photos?\"}").andExpect(status().isOk());
        send("alice", "/api/claims/" + id + "/information", "{\"answer\":\"Sent by email\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
        staff("officer.sg", id, "approve", "{\"amount\":4200}").andExpect(status().isOk());
        staff("officer2.sg", id, "settle", "{}").andExpect(jsonPath("$.status").value("SETTLED"));

        // Notifications arrive later, through the outbox
        await().atMost(10, SECONDS).untilAsserted(() -> fetch("alice", "/api/notifications")
                .andExpect(jsonPath("$[0].message", containsString("has been settled"))));
        fetch("officer.sg", "/api/notifications")
                .andExpect(jsonPath("$[0].message", containsString("answered your question")));
    }

    @Test
    void claimantNeverSeesTheReserveOrTheOfficersName() throws Exception {
        String id = submit("alice", "SG", "5000");
        staff("officer.sg", id, "pick-up", "{}");
        staff("officer.sg", id, "reserve", "{\"amount\":3333}").andExpect(status().isOk());

        String body = fetch("alice", "/api/claims/" + id).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("3333").doesNotContain("reserve").doesNotContain("officer.sg");
    }

    @Test
    void theApproverCannotSettleButASecondOfficerCan() throws Exception {
        String id = submit("alice", "SG", "5000");
        staff("officer.sg", id, "pick-up", "{}").andExpect(status().isOk());
        staff("officer.sg", id, "approve", "{\"amount\":4200}").andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedBy").value("officer.sg"));

        staff("officer.sg", id, "settle", "{}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You approved this claim, so someone else must settle it."));
        // Another market's claim looks like a missing one
        staff("officer.my", id, "settle", "{}").andExpect(status().isNotFound());
        fetch("manager", "/api/staff/claims/" + id).andExpect(jsonPath("$.status").value("APPROVED"));

        staff("officer2.sg", id, "settle", "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"));

        for (String url : List.of("/api/claims", "/api/claims/" + id)) {
            String body = fetch("alice", url).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(body).doesNotContain("approvedBy").doesNotContain("officer.sg").doesNotContain("officer2.sg");
        }
    }

    @Test
    void accessIsLimitedByRoleOwnerAndMarket() throws Exception {
        String id = submit("alice", "SG", "5000");
        mvc.perform(get("/api/claims")).andExpect(status().isUnauthorized());
        fetch("bob", "/api/claims/" + id).andExpect(status().isNotFound());
        fetch("alice", "/api/staff/claims").andExpect(status().isForbidden());
        fetch("officer.my", "/api/staff/claims/" + id).andExpect(status().isNotFound());
        fetch("manager", "/api/staff/claims/" + id).andExpect(status().isOk());
    }

    @Test
    void amountsAboveTheOfficerLimitNeedAManager() throws Exception {
        String id = submit("bob", "SG", "18500");
        staff("officer.sg", id, "pick-up", "{}").andExpect(jsonPath("$.needsManager").value(true));
        staff("officer.sg", id, "approve", "{\"amount\":18000}").andExpect(status().isForbidden());
        staff("manager", id, "approve", "{\"amount\":18000}").andExpect(status().isOk());
    }

    @Test
    void invalidInputIsExplained() throws Exception {
        send("alice", "/api/claims", body("SG", "-5")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("estimatedAmount")));
    }

    @Test
    void exposureCountsOpenClaimsOnly() throws Exception {
        // PH is used by no other test, so the totals are exact
        submit("alice", "PH", "1000");
        String rejected = submit("alice", "PH", "9000");
        staff("manager", rejected, "pick-up", "{}");
        staff("manager", rejected, "reject", "{\"reason\":\"Not covered\"}").andExpect(status().isOk());

        fetch("manager", "/api/staff/workload").andExpect(status().isOk())
                .andExpect(jsonPath("$.exposure[?(@.market=='PH')].amount").value(1000.0))
                .andExpect(jsonPath("$.exposure[?(@.market=='PH')].openClaims").value(1));
    }

    @Test
    void whenTwoOfficersPickUpTheSameClaimExactlyOneWins() throws Exception {
        String id = submit("alice", "SG", "5000");
        String first = token("officer.sg"), second = token("officer2.sg");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> a = pool.submit(pickUp(id, first, start));
            Future<Integer> b = pool.submit(pickUp(id, second, start));
            start.countDown();
            assertThat(List.of(a.get(10, SECONDS), b.get(10, SECONDS))).containsExactlyInAnyOrder(200, 409);
        } finally {
            pool.shutdownNow();
        }
    }

    private Callable<Integer> pickUp(String id, String token, CountDownLatch start) {
        return () -> {
            start.await();
            return mvc.perform(post("/api/staff/claims/" + id + "/pick-up")
                    .header("Authorization", "Bearer " + token)).andReturn().getResponse().getStatus();
        };
    }

    private String submit(String user, String market, String amount) throws Exception {
        String json = send(user, "/api/claims", body(market, amount)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private static String body(String market, String amount) {
        return """
                {"type":"MOTOR","market":"%s","policyNumber":"POL-1","incidentDate":"2026-01-05",
                 "description":"Bump","estimatedAmount":%s}""".formatted(market, amount);
    }

    private ResultActions staff(String user, String id, String action, String json) throws Exception {
        return send(user, "/api/staff/claims/" + id + "/" + action, json);
    }

    private ResultActions send(String user, String url, String json) throws Exception {
        return mvc.perform(post(url).header("Authorization", "Bearer " + token(user))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions fetch(String user, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token(user)));
    }

    private String token(String user) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"demo123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }
}
