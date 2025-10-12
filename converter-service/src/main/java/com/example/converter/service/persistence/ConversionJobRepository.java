package com.example.converter.service.persistence;

import com.example.converter.service.job.ConversionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface ConversionJobRepository extends JpaRepository<ConversionJobEntity, UUID> {

    @Modifying(clearAutomatically = true)
    @Query("update ConversionJobEntity j set j.status = :status, j.startedAt = coalesce(j.startedAt, :timestamp) where j.id = :id and j.status in ('PENDING', 'RUNNING')")
    int markRunning(@Param("id") UUID id, @Param("status") ConversionStatus status, @Param("timestamp") Instant timestamp);

    @Modifying(clearAutomatically = true)
    @Query("update ConversionJobEntity j set j.status = :status, j.finishedAt = :timestamp, j.error = :error where j.id = :id")
    int updateCompletion(@Param("id") UUID id,
                         @Param("status") ConversionStatus status,
                         @Param("timestamp") Instant timestamp,
                         @Param("error") String error);
}
