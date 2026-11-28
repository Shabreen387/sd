package com.swiftdispatch.notification.service;

import com.swiftdispatch.notification.dto.NotificationRequest;
import com.swiftdispatch.notification.dto.NotificationResponse;
import com.swiftdispatch.notification.model.Notification;
import com.swiftdispatch.notification.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationDispatcher dispatcher;

    public NotificationService(NotificationRepository repository, NotificationDispatcher dispatcher) {
        this.repository = repository;
        this.dispatcher = dispatcher;
    }

    @Transactional
    public NotificationResponse create(NotificationRequest request) {
        List<String> channels = dispatcher.dispatch(request);
        Notification saved = repository.save(new Notification(request.recipient(), request.trackingNumber(),
                request.type(), request.title(), request.message(), String.join(",", channels)));
        return NotificationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(String recipient, String trackingNumber, int limit) {
        List<Notification> items = trackingNumber == null || trackingNumber.isBlank()
                ? repository.findByRecipientOrderByCreatedAtDescIdDesc(recipient,
                PageRequest.of(0, Math.max(1, Math.min(limit, 200))))
                : repository.findByRecipientAndTrackingNumberOrderByCreatedAtDescIdDesc(recipient, trackingNumber);
        return items.stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(String recipient) {
        return repository.countByRecipientAndReadFalse(recipient);
    }

    @Transactional
    public NotificationResponse markRead(Long id, String recipient) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.getRecipient().equals(recipient)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your notification");
        }
        n.markRead();
        return NotificationResponse.from(repository.save(n));
    }

    @Transactional
    public int markAllRead(String recipient) {
        return repository.markAllRead(recipient);
    }
}
