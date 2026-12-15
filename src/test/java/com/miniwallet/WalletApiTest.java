package com.miniwallet;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 从 HTTP 接口这一层测试：和真实前端调用的方式一样
@SpringBootTest
@AutoConfigureMockMvc
class WalletApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void depositWithdrawAndInsufficientBalance() throws Exception {
        String token = newUserToken();
        long id = createAccount(token);

        deposit(token, id, "100", "d1").andExpect(status().isOk());
        withdraw(token, id, "30", "w1").andExpect(status().isOk());
        withdraw(token, id, "500", "w2")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_BALANCE"));

        mvc.perform(get("/api/accounts/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(70.0));
    }

    @Test
    void sameIdempotencyKeyIsAppliedOnlyOnce() throws Exception {
        String token = newUserToken();
        long id = createAccount(token);

        deposit(token, id, "100", "same-key").andExpect(status().isOk());
        deposit(token, id, "100", "same-key").andExpect(status().isOk());  // 网络重试

        mvc.perform(get("/api/accounts/" + id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.balance").value(100.0));  // 只加了一次
    }

    @Test
    void sameKeyWithDifferentAmountIsRejected() throws Exception {
        String token = newUserToken();
        long id = createAccount(token);

        deposit(token, id, "100", "k").andExpect(status().isOk());
        deposit(token, id, "200", "k")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void invalidAmountsAreRejected() throws Exception {
        String token = newUserToken();
        long id = createAccount(token);

        deposit(token, id, "-5", "a").andExpect(status().isBadRequest());
        deposit(token, id, "0", "b").andExpect(status().isBadRequest());
        deposit(token, id, "1.234", "c").andExpect(status().isBadRequest());
    }

    @Test
    void userCannotTouchSomeoneElsesAccount() throws Exception {
        String alice = newUserToken();
        String bob = newUserToken();
        long aliceAccount = createAccount(alice);

        mvc.perform(get("/api/accounts/" + aliceAccount).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());
        deposit(bob, aliceAccount, "10", "x").andExpect(status().isNotFound());
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mvc.perform(get("/api/accounts")).andExpect(status().isUnauthorized());
    }

    @Test
    void transferMovesMoneyAndLedgerMatches() throws Exception {
        String alice = newUserToken();
        String bob = newUserToken();
        long a = createAccount(alice);
        long b = createAccount(bob);
        deposit(alice, a, "100", "seed").andExpect(status().isOk());

        mvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + alice)
                        .header("Idempotency-Key", "t1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":" + a + ",\"toAccountId\":" + b + ",\"amount\":40}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("TRANSFER"));

        mvc.perform(get("/api/accounts/" + b).header("Authorization", "Bearer " + bob))
                .andExpect(jsonPath("$.balance").value(40.0));
        mvc.perform(get("/api/accounts/" + a + "/reconciliation").header("Authorization", "Bearer " + alice))
                .andExpect(jsonPath("$.matches").value(true));
    }

    // ---------- 小工具 ----------

    private String newUserToken() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        String body = "{\"email\":\"" + email + "\",\"password\":\"password123\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    private long createAccount(String token) throws Exception {
        String response = mvc.perform(post("/api/accounts").header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    private org.springframework.test.web.servlet.ResultActions deposit(String token, long id, String amount,
                                                                     String key) throws Exception {
        return mvc.perform(post("/api/accounts/" + id + "/deposit")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":" + amount + "}"));
    }

    private org.springframework.test.web.servlet.ResultActions withdraw(String token, long id, String amount,
                                                                      String key) throws Exception {
        return mvc.perform(post("/api/accounts/" + id + "/withdraw")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":" + amount + "}"));
    }
}
