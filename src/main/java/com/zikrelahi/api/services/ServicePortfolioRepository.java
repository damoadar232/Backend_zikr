package com.zikrelahi.api.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface ServicePortfolioRepository extends JpaRepository<ServicePortfolio, Long> {
    long countByServiceId(Long serviceId);

    @Query("""
            select p.service.id, count(p)
            from ServicePortfolio p
            where p.service.id in :serviceIds
            group by p.service.id
            """)
    List<Object[]> countByServiceIds(@Param("serviceIds") List<Long> serviceIds);

    @Query("""
            select p from ServicePortfolio p
            where p.service.id = :serviceId
              and (:query is null or lower(p.title) like concat('%', :query, '%'))
              and (:mediaType is null or p.mediaType = :mediaType)
              and (:status is null or p.status = :status)
            """)
    Page<ServicePortfolio> searchAdmin(
            @Param("serviceId") Long serviceId,
            @Param("query") String query,
            @Param("mediaType") PortfolioMediaType mediaType,
            @Param("status") ServiceStatus status,
            Pageable pageable);

    @Query("""
            select p from ServicePortfolio p
            where p.service.id = :serviceId
              and p.service.status = com.zikrelahi.api.services.ServiceStatus.PUBLISHED
              and p.status = com.zikrelahi.api.services.ServiceStatus.PUBLISHED
            """)
    Page<ServicePortfolio> findPublishedByServiceId(
            @Param("serviceId") Long serviceId,
            Pageable pageable);

    @Query("""
            select p from ServicePortfolio p
            where p.id = :id
              and p.service.status = com.zikrelahi.api.services.ServiceStatus.PUBLISHED
              and p.status = com.zikrelahi.api.services.ServiceStatus.PUBLISHED
            """)
    Optional<ServicePortfolio> findPublishedById(@Param("id") Long id);
}
