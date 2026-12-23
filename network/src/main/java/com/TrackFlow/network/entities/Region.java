package com.TrackFlow.network.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_region_code", columnNames = "code"))
public class Region {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String nameFr;

    @Column(nullable = false, length = 100)
    private String nameAr;

    public Region(String code, String nameFr, String nameAr) {
        this.code = code;
        this.nameFr = nameFr;
        this.nameAr = nameAr;
    }
}
