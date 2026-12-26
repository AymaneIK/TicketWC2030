package com.university.ticketbooking.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ticket")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.VALID;

    @Column(nullable = false)
    private LocalDateTime issuedAt = LocalDateTime.now();

    private LocalDateTime usedAt;

    /** Contenu a encoder dans le QR code du billet (genere a la creation du ticket). */
    @Column(name = "qr_code_data")
    private String qrCodeData;

    @OneToOne(optional = false)
    @JoinColumn(name = "reservation_item_id", unique = true)
    private ReservationItem reservationItem;

    protected Ticket() {}

    public Ticket(ReservationItem reservationItem, String code) {
        this.reservationItem = reservationItem;
        this.code = code;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public TicketStatus getStatus() { return status; }
    public void setStatus(TicketStatus status) { this.status = status; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public LocalDateTime getUsedAt() { return usedAt; }
    public void setUsedAt(LocalDateTime usedAt) { this.usedAt = usedAt; }
    public String getQrCodeData() { return qrCodeData; }
    public void setQrCodeData(String qrCodeData) { this.qrCodeData = qrCodeData; }
    public ReservationItem getReservationItem() { return reservationItem; }
}
