package com.TrackFlow.network.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_city_code", columnNames = "code"))
public class City {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String nameFr;

    @Column(nullable = false, length = 100)
    private String nameAr;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "region_id", nullable = false)
    private Region region;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    public City(String code, String nameFr, String nameAr, Region region, double latitude, double longitude) {
        this.code = code;
        this.nameFr = nameFr;
        this.nameAr = nameAr;
        this.region = region;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
