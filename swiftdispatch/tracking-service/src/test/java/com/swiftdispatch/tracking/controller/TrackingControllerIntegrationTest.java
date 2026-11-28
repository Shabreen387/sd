package com.swiftdispatch.tracking.controller;

import com.swiftdispatch.tracking.client.NotificationClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TrackingControllerIntegrationTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    NotificationClient notificationClient;

    private void init(String tn) throws Exception {
        mvc.perform(post("/internal/tracking").contentType(MediaType.APPLICATION_JSON).content("""
                        {"trackingNumber":"%s","ownerUsername":"asha","origin":"Pune","destination":"Chennai",
                         "serviceType":"STANDARD","receiverName":"Ravi","receiverPhone":"9999999"}
                        """.formatted(tn)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BOOKED"));
    }

    @Test
    void fullChainInitAdvanceAndTrack() throws Exception {
        init("SDINT1");
        verify(notificationClient).send(argThat(n -> n.trackingNumber().equals("SDINT1") && n.type().equals("BOOKED")));

        mvc.perform(post("/api/tracking/SDINT1/advance").header("X-User-Name", "admin").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKED_UP"));
        mvc.perform(post("/api/tracking/SDINT1/advance").header("X-User-Name", "admin").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"))
                .andExpect(jsonPath("$.currentStep").value(1));

        mvc.perform(get("/api/tracking/sdint1").header("X-User-Name", "asha"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Served-By"))
                .andExpect(jsonPath("$.origin").value("Pune"))
                .andExpect(jsonPath("$.events.length()").value(3))
                .andExpect(jsonPath("$.events[0].status").value("BOOKED"))
                .andExpect(jsonPath("$.events[2].status").value("IN_TRANSIT"));

        verify(notificationClient, atLeastOnce()).send(argThat(n -> n.type().equals("IN_TRANSIT")));
    }

    @Test
    void customersCannotChangeStatus() throws Exception {
        init("SDINT2");
        mvc.perform(post("/api/tracking/SDINT2/advance").header("X-User-Name", "asha").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void dispatcherCanSetStatusManually() throws Exception {
        init("SDINT3");
        mvc.perform(put("/api/tracking/SDINT3/status").header("X-User-Name", "admin").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OUT_FOR_DELIVERY\",\"note\":\"Priority run\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OUT_FOR_DELIVERY"))
                .andExpect(jsonPath("$.progress").value(90));
    }

    @Test
    void cancelBeforePickupThenConflictAfter() throws Exception {
        init("SDINT4");
        mvc.perform(post("/internal/tracking/SDINT4/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post("/internal/tracking/SDINT4/cancel"))
                .andExpect(status().isConflict());
    }

    @Test
    void batchSummariesAndUnknownNumber() throws Exception {
        init("SDINT5");
        mvc.perform(post("/internal/tracking/summaries").contentType(MediaType.APPLICATION_JSON)
                        .content("[\"SDINT5\",\"MISSING\"]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/tracking/MISSING").header("X-User-Name", "asha"))
                .andExpect(status().isNotFound());
    }

    @Test
    void citiesAreListed() throws Exception {
        mvc.perform(get("/api/tracking/cities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(30))
                .andExpect(jsonPath("$[0].name").value("Agra"))
                .andExpect(jsonPath("$[0].lat").isNumber());
    }
}
