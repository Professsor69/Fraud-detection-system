package com.example.fraud;

import com.example.fraud.dto.SimulationReportDTO;
import com.example.fraud.service.FraudSimulationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FraudSystemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FraudSimulationService simulationService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void databaseStoresSensitiveFinancialFieldsAesEncrypted() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT card_number, account_number, merchant_name FROM transactions LIMIT 5"
        );
        assertFalse(rows.isEmpty(), "Seeded transactions should exist");
        for (Map<String, Object> row : rows) {
            String card = (String) row.get("card_number");
            String acc = (String) row.get("account_number");
            String merchant = (String) row.get("merchant_name");

            assertNotNull(card);
            assertTrue(card.startsWith("ENC::"), "card_number must be AES-GCM encrypted in DB, got: " + card);
            assertTrue(acc.startsWith("ENC::"), "account_number must be AES-GCM encrypted in DB");
            assertTrue(merchant.startsWith("ENC::"), "merchant_name must be AES-GCM encrypted in DB");
        }
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = {"USER"})
    void userFlowMasksSensitiveFieldsAndRestrictsAdminEndpoints() throws Exception {
        String body = """
                {
                  "amount": 6500.00,
                  "location": "Iran",
                  "currency": "USD",
                  "merchantName": "Offshore Exchange",
                  "cardNumber": "4111-9999-8888-7777"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/transactions/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals("FLAGGED", json.get("status").asText());
        assertEquals("****-****-7777", json.get("maskedCardNumber").asText());
        assertTrue(json.get("riskScore").asInt() >= 60);

        mockMvc.perform(get("/api/admin/transactions"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = {"ADMIN"})
    void adminEndpointsThymeleafReportAndAuditLogsWork() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("FraudShield")));

        mockMvc.perform(get("/admin/audit-report"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Transaction Fraud")));

        mockMvc.perform(get("/api/admin/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").exists());

        mockMvc.perform(get("/api/admin/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCounts").exists())
                .andExpect(jsonPath("$.riskDistribution").isArray());

        mockMvc.perform(get("/api/admin/transactions/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("transactions-report.csv")));

        mockMvc.perform(get("/api/admin/watchlist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchValue").exists());

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").exists());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = {"USER"})
    void watchlistMerchantIsFlaggedAndUserCanSubmitAppeal() throws Exception {
        String body = """
                {
                  "amount": 50.00,
                  "location": "USA",
                  "merchantName": "ShadowCrypto Mixer",
                  "cardNumber": "4111-2222-3333-4444"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/transactions/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals("FLAGGED", json.get("status").asText());
        long txnId = json.get("id").asLong();

        mockMvc.perform(post("/api/transactions/" + txnId + "/dispute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"Authorized hardware wallet purchase\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disputed").value(true))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void simulationMeetsPrecisionAndLatencyTargets() {
        // Warm-up JVM JIT
        simulationService.runSimulation(50, null, "127.0.0.1");

        SimulationReportDTO report = simulationService.runSimulation(200, "admin@example.com", "127.0.0.1");
        System.out.printf("[SIMULATION] Precision=%.2f%% Recall=%.2f%% F1=%.2f%% MedianCheckMs=%.3fms P95=%.3fms%n",
                report.precisionPercent(), report.recallPercent(), report.f1Percent(),
                report.medianCheckLatencyMs(), report.p95CheckLatencyMs());
        assertTrue(report.precisionPercent() >= 91.5,
                "Expected precision >= 91.5%, actual: " + report.precisionPercent());
        assertTrue(report.medianCheckLatencyMs() < 25.0,
                "Expected median check latency < 25ms, actual: " + report.medianCheckLatencyMs());
    }

    @Test
    @WithMockUser(username = "alice@example.com", roles = {"USER"})
    void apiMedianLatencyIsSub20MsAfterWarmup() throws Exception {
        for (int i = 0; i < 15; i++) {
            mockMvc.perform(get("/api/dashboard/summary")).andExpect(status().isOk());
        }

        double[] durationsMs = new double[60];
        for (int i = 0; i < durationsMs.length; i++) {
            long start = System.nanoTime();
            mockMvc.perform(get("/api/transactions/my-history")).andExpect(status().isOk());
            durationsMs[i] = (System.nanoTime() - start) / 1_000_000.0;
        }
        Arrays.sort(durationsMs);
        double medianMs = durationsMs[durationsMs.length / 2];
        System.out.printf("[API LATENCY] Median=%.2fms P95=%.2fms%n",
                medianMs, durationsMs[(int) (durationsMs.length * 0.95)]);
        assertTrue(medianMs < 20.0, "Expected median API latency < 20ms, actual: " + medianMs + "ms");
    }
}
