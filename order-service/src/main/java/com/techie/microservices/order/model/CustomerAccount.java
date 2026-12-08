package com.techie.microservices.order.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "t_accounts")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;
    private String firstName;
    private String lastName;
    private String phone;
    private String address;
    private String passwordHash;
    private String role;       // CUSTOMER or ADMIN
    private String memberTier; // S-NEW | S-STUDENT | S-MEM | S-VIP
    private Instant createdAt;

    @PrePersist
    public void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (role == null || role.isBlank()) role = "CUSTOMER";
        if (memberTier == null || memberTier.isBlank()) memberTier = "S-MEM";
    }
}
