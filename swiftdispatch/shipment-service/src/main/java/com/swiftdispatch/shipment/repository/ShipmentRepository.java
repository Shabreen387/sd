package com.swiftdispatch.shipment.repository;

import com.swiftdispatch.shipment.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    Optional<Shipment> findByTrackingNumber(String trackingNumber);

    List<Shipment> findByOwnerUsernameOrderByCreatedAtDesc(String ownerUsername);

    List<Shipment> findAllByOrderByCreatedAtDesc();
}
