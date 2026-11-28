package com.swiftdispatch.notification.service;

import com.swiftdispatch.notification.dto.NotificationRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationDispatcherTest {

    private final NotificationDispatcher dispatcher = new NotificationDispatcher();

    @Test
    void routineUpdatesGoInAppAndEmailOnly() {
        var channels = dispatcher.dispatch(new NotificationRequest("asha", "SD1", "PICKED_UP", "t", "m", "+91 98765 43210"));
        assertThat(channels).containsExactly("IN_APP", "EMAIL");
    }

    @Test
    void deliveryMilestonesAlsoTextTheReceiver() {
        var channels = dispatcher.dispatch(new NotificationRequest("asha", "SD1", "OUT_FOR_DELIVERY", "t", "m", "+91 98765 43210"));
        assertThat(channels).containsExactly("IN_APP", "EMAIL", "SMS");
    }

    @Test
    void noSmsWithoutPhone() {
        var channels = dispatcher.dispatch(new NotificationRequest("asha", "SD1", "DELIVERED", "t", "m", null));
        assertThat(channels).doesNotContain("SMS");
    }

    @Test
    void phoneNumbersAreMaskedInLogs() {
        assertThat(NotificationDispatcher.mask("+91 98765 43210")).isEqualTo("********3210");
    }
}
