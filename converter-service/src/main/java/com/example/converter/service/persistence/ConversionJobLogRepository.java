package com.example.converter.service.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ConversionJobLogRepository extends JpaRepository<ConversionJobLogEntity, Long> {

    @Query("select l from ConversionJobLogEntity l where l.job.id = :jobId order by l.createdAt asc, l.id asc")
    List<ConversionJobLogEntity> findByJobId(@Param("jobId") UUID jobId);
}
