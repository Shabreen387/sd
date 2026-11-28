package com.swiftdispatch.notification.service;

import com.swiftdispatch.notification.dto.NotificationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Outbound channels. Email and SMS are simulated (logged); swap in a real provider
 * (SES, SendGrid, Twilio...) here without touching the rest of the service.
 */
@Component
public class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

    /** Statuses important enough to also text the receiver. */
    static final Set<String> SMS_TYPES = Set.of("OUT_FOR_DELIVERY", "DELIVERED");

    public List<String> dispatch(NotificationRequest request) {
        List<String> channels = new ArrayList<>();
        channels.add("IN_APP");

        log.info("[EMAIL] to={} subject=\"{}\" body=\"{}\"", request.recipient(), request.title(), request.message());
        channels.add("EMAIL");

        if (SMS_TYPES.contains(request.type()) && request.receiverPhone() != null && !request.receiverPhone().isBlank()) {
            log.info("[SMS] to={} \"SwiftDispatch: {}\"", mask(request.receiverPhone()), request.message());
            channels.add("SMS");
        }
        return channels;
    }

    static String mask(String phone) {
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() <= 4) {
            return "****";
        }
        return "*".repeat(digits.length() - 4) + digits.substring(digits.length() - 4);
    }
}
