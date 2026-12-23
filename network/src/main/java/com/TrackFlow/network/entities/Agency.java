package com.TrackFlow.network.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = {
        @UniqueConstraint(name = "uk_agency_code", columnNames = "code"),
        @UniqueConstraint(name = "uk_agency_city_name", columnNames = {"city_id", "name"})
})
public class Agency {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 30)
    private String code;

    @Setter
    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id", nullable = false, updatable = false)
    private City city;

    @Setter
    @Column(nullable = false)
    private String address;

    @Setter
    @Column(nullable = false, length = 20)
    private String phone;

    @Setter
    @Column(nullable = false)
    private boolean active = true;

    @Version
    private Long version;

    public Agency(String code, String name, City city, String address, String phone) {
        this.code = code;
        this.name = name;
        this.city = city;
        this.address = address;
        this.phone = phone;
    }
}
