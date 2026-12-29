package com.university.ticketbooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status = ReservationStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean forResale = false;

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<ReservationItem> items = new ArrayList<>();

    protected Reservation() {}

    public Reservation(User user, Event event, LocalDateTime expiresAt) {
        this.user = user;
        this.event = event;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = expiresAt;
    }

    /** Ajoute un item et met a jour le total avec le prix copie. */
    public void addItem(ReservationItem item) {
        items.add(item);
        totalAmount = totalAmount.add(item.getPrice());
    }

    public void applyDiscount(BigDecimal factor) {
        totalAmount = totalAmount.multiply(factor).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Event getEvent() { return event; }
    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public boolean isForResale() { return forResale; }
    public void setForResale(boolean forResale) { this.forResale = forResale; }
    public void transferTo(User newOwner) { this.user = newOwner; this.forResale = false; }
    public List<ReservationItem> getItems() { return items; }
}
