package nl.klrnbk.tokensmith.providers.datasource.models

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "history", indexes = [Index(columnList = "app, createdAt")])
class HistoryModel(
    @Column(nullable = false) val username: String,
    @Column(nullable = false) val app: String,
    @Enumerated(EnumType.STRING) @Column(nullable = false) val type: TokenType,
    @Column(nullable = false, length = 2000) val scopes: String,
    @Column(nullable = false) val createdAt: Instant = Instant.now(),
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
)
