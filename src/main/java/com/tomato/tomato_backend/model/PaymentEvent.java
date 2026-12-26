package com.tomato.tomato_backend.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="payment_events") @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class PaymentEvent {
    @Id private String id; // webhook event id, duplicate rokega
    private String orderId;
    private Long processedAt;
}