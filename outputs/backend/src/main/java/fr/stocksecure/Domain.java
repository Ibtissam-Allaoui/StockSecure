package fr.stocksecure;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

enum Role { EMPLOYE, ADMIN }
enum MovementType { ENTREE, SORTIE }

@Entity @Table(name="users") class AppUser {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @Column(nullable=false,unique=true) String email;
 @Column(name="password_hash",nullable=false) String passwordHash;
 @Enumerated(EnumType.STRING) @Column(nullable=false) Role role=Role.EMPLOYE;
 @Column(nullable=false) boolean enabled=true;
 @Column(name="created_at",nullable=false) Instant createdAt=Instant.now();
 int failedAttempts;
 Instant lockedUntil;
}
@Entity @Table(name="products") class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @Column(nullable=false) String name;
 @Column(nullable=false,unique=true) String reference;
 @Column(nullable=false) int quantity;
 @Column(name="alert_threshold",nullable=false) int alertThreshold;
 @Column(nullable=false,precision=12,scale=2) BigDecimal price;
 @Column(name="image_url",length=2048) String imageUrl;
}
@Entity @Table(name="stock_movements") class StockMovement {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @ManyToOne(optional=false) @JoinColumn(name="product_id") Product product;
 @ManyToOne(optional=false) @JoinColumn(name="user_id") AppUser user;
 @Enumerated(EnumType.STRING) @Column(nullable=false) MovementType type;
 @Column(nullable=false) int quantity;
 @Column(name="created_at",nullable=false) Instant createdAt=Instant.now();
}
