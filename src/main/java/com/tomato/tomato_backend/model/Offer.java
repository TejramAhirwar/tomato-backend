package com.tomato.tomato_backend.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="offers") @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Offer {
    @Id private String id;
    private String orderId;
    private String riderId;
    private String status; // PENDING, ACCEPTED, EXPIRED, REJECTED
    private Long expiresAt;
    private Long createdAt;
}