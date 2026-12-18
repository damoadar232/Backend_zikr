package com.zikrelahi.api.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ServiceRepository extends JpaRepository<ServiceEntity, Long> {
    Optional<ServiceEntity> findBySlug(String slug);
    boolean existsBySlug(String slug);

    @Query("""
            select s from ServiceEntity s
            where (:query is null or lower(s.name) like concat('%', :query, '%'))
              and (:status is null or s.status = :status)
            """)
    Page<ServiceEntity> searchAdmin(
            @Param("query") String query,
            @Param("status") ServiceStatus status,
            Pageable pageable);

    @Query("""
            select s from ServiceEntity s
            where s.status = com.zikrelahi.api.services.ServiceStatus.PUBLISHED
            """)
    Page<ServiceEntity> findPublished(Pageable pageable);

    Optional<ServiceEntity> findBySlugAndStatus(String slug, ServiceStatus status);
}
