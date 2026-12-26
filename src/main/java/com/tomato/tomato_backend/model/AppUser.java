package com.tomato.tomato_backend.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="app_users") @Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AppUser {
    @Id private String id;
    private String name;
    @Enumerated(EnumType.STRING) private Role role;
    private Integer capacity;
    private Double lat;
    private Double lng;
    private Long lastPingAt;
    private boolean online;
}