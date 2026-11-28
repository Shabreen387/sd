package com.swiftdispatch.shipment.controller;

import com.swiftdispatch.shipment.client.TrackingClient;
import com.swiftdispatch.shipment.dto.TrackingSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full Spring context with an H2 database; only the downstream Tracking Service is mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ShipmentControllerIntegrationTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    TrackingClient trackingClient;

    private static final String BOOKING = """
            {"senderName":"Asha","senderPhone":"+91 98765 43210","receiverName":"Ravi",
             "receiverPhone":"+91 91234 56789","origin":"Mumbai","destination":"Bengaluru",
             "weightKg":3.0,"serviceType":"STANDARD","packageDescription":"Laptop"}
            """;

    @Test
    void bookAndListOwnShipments() throws Exception {
        when(trackingClient.initTracking(any())).thenAnswer(inv -> {
            var req = (com.swiftdispatch.shipment.dto.TrackingInitRequest) inv.getArgument(0);
            return new TrackingSummary(req.trackingNumber(), "BOOKED", "Mumbai", 0, null, null);
        });

        String body = mvc.perform(post("/api/shipments").header("X-User-Name", "asha")
                        .contentType(MediaType.APPLICATION_JSON).content(BOOKING))
                .andExpect(status().isCreated())
                .andExpect(header().exists("X-Served-By"))
                .andExpect(jsonPath("$.trackingNumber", startsWith("SD")))
                .andExpect(jsonPath("$.liveStatus").value("BOOKED"))
                .andExpect(jsonPath("$.price").value(114.0))
                .andReturn().getResponse().getContentAsString();
        String tn = com.jayway.jsonpath.JsonPath.read(body, "$.trackingNumber");

        when(trackingClient.getSummaries(any())).thenReturn(
                List.of(new TrackingSummary(tn, "PICKED_UP", "Mumbai Hub", 10, null, null)));

        mvc.perform(get("/api/shipments").header("X-User-Name", "asha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trackingNumber").value(tn))
                .andExpect(jsonPath("$[0].liveStatus").value("PICKED_UP"));

        mvc.perform(get("/api/shipments").header("X-User-Name", "someone-else"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidBookingIsRejected() throws Exception {
        mvc.perform(post("/api/shipments").header("X-User-Name", "asha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senderName\":\"\",\"weightKg\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void requestWithoutGatewayIdentityIsRejected() throws Exception {
        mvc.perform(get("/api/shipments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void quoteReturnsPrice() throws Exception {
        mvc.perform(get("/api/shipments/quote").param("weightKg", "2").param("serviceType", "EXPRESS")
                        .header("X-User-Name", "asha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(144.0));
    }

    @Test
    void bookingReturns503WhenTrackingUnavailable() throws Exception {
        when(trackingClient.initTracking(any())).thenThrow(new RuntimeException("down"));

        mvc.perform(post("/api/shipments").header("X-User-Name", "asha")
                        .contentType(MediaType.APPLICATION_JSON).content(BOOKING))
                .andExpect(status().isServiceUnavailable());
    }
}
