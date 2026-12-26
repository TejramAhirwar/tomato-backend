package com.tomato.tomato_backend.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="orders") @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class OrderEntity {
    @Id private String id;
    private String customerId;
    private String restaurantId;
    private String riderId;
    @Enumerated(EnumType.STRING) private OrderStatus status;
    private Double total;
    private boolean paid;
    @Column(unique=true) private String idempotencyKey;
    private Double pickupLat; private Double pickupLng;
    private Double dropLat; private Double dropLng;
    private Long createdAt; private Long readyAt; private Long assignedAt;
    @Version private Long version;
}