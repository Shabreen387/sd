package com.swiftdispatch.notification.service;

import com.swiftdispatch.notification.dto.NotificationRequest;
import com.swiftdispatch.notification.model.Notification;
import com.swiftdispatch.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private NotificationRepository repository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        when(repository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new NotificationService(repository, new NotificationDispatcher());
    }

    @Test
    void createStoresNotificationWithChannels() {
        var response = service.create(new NotificationRequest("asha", "SD1", "DELIVERED", "Delivered", "Done", "9876543210"));

        assertThat(response.channels()).isEqualTo("IN_APP,EMAIL,SMS");
        assertThat(response.read()).isFalse();
        verify(repository).save(any(Notification.class));
    }

    @Test
    void usersCannotMarkOthersNotifications() {
        when(repository.findById(5L)).thenReturn(Optional.of(new Notification("bob", "SD1", "BOOKED", "t", "m", "IN_APP")));

        assertThatThrownBy(() -> service.markRead(5L, "asha"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void markReadFlipsFlag() {
        Notification n = new Notification("asha", "SD1", "BOOKED", "t", "m", "IN_APP");
        when(repository.findById(5L)).thenReturn(Optional.of(n));

        assertThat(service.markRead(5L, "asha").read()).isTrue();
    }
}
