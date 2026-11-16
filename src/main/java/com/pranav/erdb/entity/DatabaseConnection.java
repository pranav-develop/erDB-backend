package com.pranav.erdb.entity;

import com.pranav.erdb.entity.enums.SslMode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.sql.Timestamp;

/**
 * How to reach a {@link Database}. Kept in its own table, sharing the database's id, so
 * connection secrets never load with the database list.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "database_connection")
public class DatabaseConnection {

    @Id
    private String databaseId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "database_id")
    private Database database;

    @Column(nullable = false, length = 255)
    private String host;

    @Column(nullable = false)
    private int port;

    @Column(nullable = false, length = 63)
    private String databaseName;

    @Column(nullable = false, length = 63)
    private String username;

    /** Encrypted with CredentialCipher; never returned by the API */
    @Column(nullable = false, columnDefinition = "text")
    private String passwordEncrypted;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private SslMode sslMode;

    /** Result of the latest test of the saved details; all null until tested */
    private Timestamp lastTestedAt;

    private Boolean lastTestOk;

    @Column(length = 500)
    private String lastTestMessage;

    @Column(length = 300)
    private String serverVersion;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Timestamp updatedAt;
}
