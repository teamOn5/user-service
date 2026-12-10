package com.teamon5.livepick.dashboard.adapter.out.persistence;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DashProcessedEventJpaRepository extends JpaRepository<DashProcessedEventJpaEntity, String> {

    @Modifying
    @Query("delete from DashProcessedEventJpaEntity e where e.processedAt < :cutoff")
    int deleteProcessedBefore(@Param("cutoff") Instant cutoff);
}
