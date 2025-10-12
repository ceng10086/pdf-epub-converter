package com.example.converter.service.persistence;

import com.example.converter.service.job.ConversionStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversionTaskRepository extends JpaRepository<ConversionTaskEntity, Long> {

    @Query("select t from ConversionTaskEntity t where t.job.id = :jobId order by t.orderIndex asc")
    List<ConversionTaskEntity> findByJobId(@Param("jobId") UUID jobId);

    @Query("select t from ConversionTaskEntity t where t.status = :status and t.job.status in :jobStatuses order by t.createdAt asc")
    List<ConversionTaskEntity> findQueuedTasks(@Param("status") ConversionStatus status,
                                               @Param("jobStatuses") Collection<ConversionStatus> jobStatuses,
                                               Pageable pageable);

    @Modifying(clearAutomatically = true)
    @Query("update ConversionTaskEntity t set t.status = :nextStatus, t.startedAt = :startedAt where t.id = :id and t.status = :expected")
    int transitionTo(@Param("id") Long id,
                     @Param("expected") ConversionStatus expected,
                     @Param("nextStatus") ConversionStatus nextStatus,
                     @Param("startedAt") Instant startedAt);

    @Modifying(clearAutomatically = true)
    @Query("update ConversionTaskEntity t set t.status = :nextStatus, t.finishedAt = :finishedAt, t.producedFile = :producedFile, t.error = :error where t.id = :id")
    int complete(@Param("id") Long id,
                 @Param("nextStatus") ConversionStatus nextStatus,
                 @Param("finishedAt") Instant finishedAt,
                 @Param("producedFile") String producedFile,
                 @Param("error") String error);

    @Modifying(clearAutomatically = true)
    @Query("update ConversionTaskEntity t set t.status = :status, t.error = :error, t.finishedAt = :timestamp where t.job.id = :jobId and t.status = 'PENDING'")
    int markPendingTasks(@Param("jobId") UUID jobId,
                         @Param("status") ConversionStatus status,
                         @Param("error") String error,
                         @Param("timestamp") Instant timestamp);

    Optional<ConversionTaskEntity> findByIdAndJob_Id(Long id, UUID jobId);
}
