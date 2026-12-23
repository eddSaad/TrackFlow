package com.TrackFlow.identity.entities;

import com.TrackFlow.identity.entities.enums.DriverType;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@DynamicUpdate
@Table(name = "users",
        uniqueConstraints = @UniqueConstraint(columnNames = {"id_type", "id_number"}))
@Data
@AllArgsConstructor
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Size(max = 100)
    @Column(name = "first_name", length = 100, nullable = false)
    private String firstName;

    @NotBlank
    @Size(max = 100)
    @Column(name = "last_name", length = 100, nullable = false)
    private String lastName;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "id_type", nullable = false)
    private IdType idType;

    @NotBlank
    @Size(max = 30)
    @Column(nullable = false, length = 30)
    private String idNumber;


    @NotBlank
    @Email
    @Column(unique = true, nullable = false)
    private String email;

    @NotBlank
    @Column(nullable = false)
    private String password;

    @Pattern(regexp = "^\\+?[0-9]{8,15}$")
    @Column(nullable = false, name = "phone_number", length = 16)
    private String phoneNumber;

    @Past
    private LocalDate birthday;

    @Size(max = 100)
    private String address;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Role role;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    private boolean enabled = true;

    /** False until a new employee has chosen his password. */
    @Column(nullable = false)
    @ColumnDefault("true")
    private boolean activated = true;

    /** Agency of an AGENT, in the network service. */
    private UUID agencyId;

    /** City of an AGENT, DISPATCHER or DELIVERY_PERSON, in the network service. */
    @Column(length = 10)
    private String cityCode;

    /** Only for a DELIVERY_PERSON. */
    @Enumerated(EnumType.STRING)
    private DriverType driverType;

    @OneToOne(mappedBy = "user")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Customer customer;

}
