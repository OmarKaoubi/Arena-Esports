package com.gaming.stream.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/** The publishing key of a native stream, as a hash. The key itself is shown once and never stored. */
@Entity
@Table(name = "stream_credential")
@Getter
@Setter
public class StreamCredential {

    @Id
    private UUID streamId;

    @Column(nullable = false)
    private UUID ownerId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 64)
    private String keyHash;

    @Column(nullable = false)
    private Instant createdAt;
}
