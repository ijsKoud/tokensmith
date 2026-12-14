package nl.klrnbk.tokensmith.providers.datasource.repositories

import java.time.Instant
import nl.klrnbk.tokensmith.providers.datasource.models.HistoryModel
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.transaction.annotation.Transactional

interface HistoryRepository : JpaRepository<HistoryModel, Long> {
    fun findTop200ByAppOrderByCreatedAtDesc(app: String): List<HistoryModel>

    @Transactional
    fun deleteByCreatedAtBefore(cutoff: Instant): Long
}
