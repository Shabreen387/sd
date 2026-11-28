package com.swiftdispatch.notification.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationControllerIntegrationTest {

    @Autowired
    MockMvc mvc;

    private void send(String recipient, String tn, String type) throws Exception {
        mvc.perform(post("/internal/notifications").contentType(MediaType.APPLICATION_JSON).content("""
                        {"recipient":"%s","trackingNumber":"%s","type":"%s","title":"T","message":"M","receiverPhone":"9876543210"}
                        """.formatted(recipient, tn, type)))
                .andExpect(status().isCreated());
    }

    @Test
    void inboxFlow() throws Exception {
        send("meera", "SDA", "BOOKED");
        send("meera", "SDA", "DELIVERED");
        send("meera", "SDB", "BOOKED");
        send("other", "SDC", "BOOKED");

        mvc.perform(get("/api/notifications").header("X-User-Name", "meera"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].trackingNumber").value("SDB"));

        mvc.perform(get("/api/notifications").param("trackingNumber", "SDA").header("X-User-Name", "meera"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].channels").value("IN_APP,EMAIL,SMS"));

        mvc.perform(get("/api/notifications/unread-count").header("X-User-Name", "meera"))
                .andExpect(jsonPath("$.unread").value(3));

        mvc.perform(put("/api/notifications/read-all").header("X-User-Name", "meera"))
                .andExpect(jsonPath("$.updated").value(3));

        mvc.perform(get("/api/notifications/unread-count").header("X-User-Name", "meera"))
                .andExpect(jsonPath("$.unread").value(0));
        mvc.perform(get("/api/notifications/unread-count").header("X-User-Name", "other"))
                .andExpect(jsonPath("$.unread").value(1));
    }

    @Test
    void invalidInternalRequestIsRejected() throws Exception {
        mvc.perform(post("/internal/notifications").contentType(MediaType.APPLICATION_JSON).content("{\"recipient\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void inboxRequiresGatewayIdentity() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }
}
