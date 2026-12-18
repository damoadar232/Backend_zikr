package com.zikrelahi.api.services;

import com.zikrelahi.api.common.ConflictException;
import com.zikrelahi.api.common.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ServiceManagementService {

    private static final Set<String> SERVICE_SORT_FIELDS =
            Set.of("displayOrder", "createdAt", "updatedAt", "name", "id");
    private static final Set<String> PORTFOLIO_SORT_FIELDS =
            Set.of("displayOrder", "createdAt", "updatedAt", "title", "id");

    private final ServiceRepository serviceRepository;
    private final ServicePortfolioRepository portfolioRepository;

    @Transactional
    public ServiceDtos.AdminServiceDto createService(ServiceDtos.CreateServiceRequest request) {
        String name = normalizeRequired(request.name(), "Name");
        String description = normalizeRequired(request.description(), "Description");
        ServiceStatus status = parseStatus(request.status(), ServiceStatus.DRAFT);
        validateCoverForPublish(status, request.coverImageUrl());
        validateOptionalImageReference(request.coverImageUrl(), "Cover image");
        if (request.coverImageUrl() != null && !request.coverImageUrl().isBlank()
                && (request.coverImagePublicId() == null || request.coverImagePublicId().isBlank())
                && request.coverImageUrl().length() > 2048) {
            throw new IllegalArgumentException("Cover image URL must not exceed 2048 characters.");
        }
        ServiceEntity service = ServiceEntity.builder()
                .name(name)
                .slug(generateUniqueSlug(name))
                .description(description)
                .coverImageUrl(normalizeOptional(request.coverImageUrl()))
                .coverImagePublicId(normalizeOptional(request.coverImagePublicId()))
                .displayOrder(normalizeDisplayOrder(request.displayOrder()))
                .status(status)
                .build();
        return toAdminDto(serviceRepository.saveAndFlush(service));
    }

    @Transactional(readOnly = true)
    public ServiceDtos.PageSlice<ServiceDtos.AdminServiceDto> listServices(
            int page, int size, String query, String status, String sort, String direction) {
        validatePage(page, size);
        ServiceStatus statusFilter = status == null || status.isBlank()
                ? null : parseStatus(status, null);
        Pageable pageable = pageRequest(page, size, sort, direction, SERVICE_SORT_FIELDS, "displayOrder");
        Page<ServiceEntity> results = serviceRepository.searchAdmin(normalize(query), statusFilter, pageable);
        Map<Long, Long> counts = loadPortfolioCounts(results.getContent());
        List<ServiceDtos.AdminServiceDto> items = results.getContent().stream()
                .map(entity -> toAdminDto(entity, counts.getOrDefault(entity.getId(), 0L)))
                .toList();
        return toPageSlice(items, results);
    }

    @Transactional(readOnly = true)
    public ServiceDtos.AdminServiceDto getService(Long id) {
        ServiceEntity service = findService(id);
        return toAdminDto(service, portfolioRepository.countByServiceId(id));
    }

    @Transactional
    public ServiceDtos.AdminServiceDto updateService(Long id, ServiceDtos.UpdateServiceRequest request) {
        ServiceEntity service = findService(id);
        String name = normalizeRequired(request.name(), "Name");
        String description = normalizeRequired(request.description(), "Description");
        validateOptionalImageReference(request.coverImageUrl(), "Cover image");

        if (!name.equals(service.getName())) {
            service.setSlug(generateUniqueSlug(name, service.getId()));
        }
        service.setName(name);
        service.setDescription(description);
        if (request.coverImageUrl() != null) {
            service.setCoverImageUrl(normalizeOptional(request.coverImageUrl()));
        }
        if (request.coverImagePublicId() != null) {
            service.setCoverImagePublicId(normalizeOptional(request.coverImagePublicId()));
        }
        if (request.displayOrder() != null) {
            service.setDisplayOrder(normalizeDisplayOrder(request.displayOrder()));
        }
        if (service.getStatus() == ServiceStatus.PUBLISHED) {
            validateCoverForPublish(service.getStatus(), service.getCoverImageUrl());
        }
        return toAdminDto(serviceRepository.saveAndFlush(service),
                portfolioRepository.countByServiceId(id));
    }

    @Transactional
    public ServiceDtos.AdminServiceDto updateServiceStatus(Long id, String status) {
        ServiceEntity service = findService(id);
        ServiceStatus next = parseStatus(status, null);
        if (next == ServiceStatus.PUBLISHED) {
            validateCoverForPublish(next, service.getCoverImageUrl());
        }
        service.setStatus(next);
        return toAdminDto(serviceRepository.saveAndFlush(service),
                portfolioRepository.countByServiceId(id));
    }

    @Transactional
    public void deleteService(Long id) {
        ServiceEntity service = findService(id);
        long count = portfolioRepository.countByServiceId(id);
        if (count > 0) {
            throw new ConflictException("Service cannot be deleted while portfolio items exist. Delete the portfolio items first.");
        }
        serviceRepository.delete(service);
    }

    @Transactional
    public ServiceDtos.PortfolioDto createPortfolio(Long serviceId,
                                                    ServiceDtos.CreatePortfolioRequest request) {
        ServiceEntity service = findService(serviceId);
        PortfolioMediaType mediaType = parseMediaType(request.mediaType());
        validatePortfolioMedia(mediaType, request.mediaUrl(), request.thumbnailUrl(), request.externalUrl());
        validateOptionalImageReference(request.thumbnailUrl(), "Thumbnail");
        ServiceStatus status = parseStatus(request.status(), ServiceStatus.DRAFT);
        if (status == ServiceStatus.PUBLISHED && service.getStatus() != ServiceStatus.PUBLISHED) {
            throw new ConflictException("A portfolio item cannot be published while its service is a draft.");
        }
        ServicePortfolio portfolio = ServicePortfolio.builder()
                .service(service)
                .title(normalizeRequired(request.title(), "Title"))
                .description(normalizeOptional(request.description()))
                .mediaType(mediaType)
                .mediaUrl(normalizeOptional(request.mediaUrl()))
                .thumbnailUrl(normalizeOptional(request.thumbnailUrl()))
                .externalUrl(normalizeOptional(request.externalUrl()))
                .displayOrder(normalizeDisplayOrder(request.displayOrder()))
                .status(status)
                .build();
        return toPortfolioDto(portfolioRepository.saveAndFlush(portfolio));
    }

    @Transactional(readOnly = true)
    public ServiceDtos.PageSlice<ServiceDtos.PortfolioDto> listPortfolio(
            Long serviceId, int page, int size, String query, String mediaType,
            String status, String sort, String direction) {
        findService(serviceId);
        validatePage(page, size);
        PortfolioMediaType mediaTypeFilter =
                mediaType == null || mediaType.isBlank() ? null : parseMediaType(mediaType);
        ServiceStatus statusFilter =
                status == null || status.isBlank() ? null : parseStatus(status, null);
        Pageable pageable = pageRequest(page, size, sort, direction, PORTFOLIO_SORT_FIELDS, "displayOrder");
        Page<ServicePortfolio> results = portfolioRepository.searchAdmin(
                serviceId, normalize(query), mediaTypeFilter, statusFilter, pageable);
        List<ServiceDtos.PortfolioDto> items = results.getContent().stream()
                .map(this::toPortfolioDto).toList();
        return toPageSlice(items, results);
    }

    @Transactional(readOnly = true)
    public ServiceDtos.PortfolioDto getPortfolio(Long id) {
        return toPortfolioDto(findPortfolio(id));
    }

    @Transactional
    public ServiceDtos.PortfolioDto updatePortfolio(Long id,
                                                     ServiceDtos.UpdatePortfolioRequest request) {
        ServicePortfolio portfolio = findPortfolio(id);
        PortfolioMediaType mediaType = parseMediaType(request.mediaType());
        validatePortfolioMedia(mediaType, request.mediaUrl(), request.thumbnailUrl(), request.externalUrl());
        validateOptionalImageReference(request.thumbnailUrl(), "Thumbnail");
        portfolio.setTitle(normalizeRequired(request.title(), "Title"));
        portfolio.setDescription(normalizeOptional(request.description()));
        portfolio.setMediaType(mediaType);
        portfolio.setMediaUrl(normalizeOptional(request.mediaUrl()));
        portfolio.setThumbnailUrl(normalizeOptional(request.thumbnailUrl()));
        portfolio.setExternalUrl(normalizeOptional(request.externalUrl()));
        if (request.displayOrder() != null) {
            portfolio.setDisplayOrder(normalizeDisplayOrder(request.displayOrder()));
        }
        if (portfolio.getStatus() == ServiceStatus.PUBLISHED
                && portfolio.getService().getStatus() != ServiceStatus.PUBLISHED) {
            throw new ConflictException("Published portfolio items require a published parent service.");
        }
        return toPortfolioDto(portfolioRepository.saveAndFlush(portfolio));
    }

    @Transactional
    public ServiceDtos.PortfolioDto updatePortfolioStatus(Long id, String status) {
        ServicePortfolio portfolio = findPortfolio(id);
        ServiceStatus next = parseStatus(status, null);
        if (next == ServiceStatus.PUBLISHED
                && portfolio.getService().getStatus() != ServiceStatus.PUBLISHED) {
            throw new ConflictException("A portfolio item cannot be published while its service is a draft.");
        }
        portfolio.setStatus(next);
        return toPortfolioDto(portfolioRepository.saveAndFlush(portfolio));
    }

    @Transactional
    public void deletePortfolio(Long id) {
        portfolioRepository.delete(findPortfolio(id));
    }

    @Transactional(readOnly = true)
    public ServiceDtos.PageSlice<ServiceDtos.PublicServiceDto> listPublicServices(
            int page, int size, String sort, String direction) {
        validatePage(page, size);
        Page<ServiceEntity> results = serviceRepository.findPublished(
                pageRequest(page, size, sort, direction, SERVICE_SORT_FIELDS, "displayOrder"));
        List<ServiceDtos.PublicServiceDto> items = results.getContent().stream()
                .map(this::toPublicServiceDto).toList();
        return toPageSlice(items, results);
    }

    @Transactional(readOnly = true)
    public ServiceDtos.PublicServiceDto getPublicService(String slug) {
        ServiceEntity service = serviceRepository.findBySlugAndStatus(slug, ServiceStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published service not found."));
        return toPublicServiceDto(service);
    }

    @Transactional(readOnly = true)
    public ServiceDtos.PageSlice<ServiceDtos.PublicPortfolioDto> listPublicPortfolio(
            String slug, int page, int size, String sort, String direction) {
        validatePage(page, size);
        ServiceEntity service = serviceRepository.findBySlugAndStatus(slug, ServiceStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published service not found."));
        Page<ServicePortfolio> results = portfolioRepository.findPublishedByServiceId(
                service.getId(),
                pageRequest(page, size, sort, direction, PORTFOLIO_SORT_FIELDS, "displayOrder"));
        List<ServiceDtos.PublicPortfolioDto> items = results.getContent().stream()
                .map(this::toPublicPortfolioDto).toList();
        return toPageSlice(items, results);
    }

    @Transactional(readOnly = true)
    public ServiceDtos.PublicPortfolioDto getPublicPortfolio(Long id) {
        ServicePortfolio portfolio = portfolioRepository.findPublishedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Published portfolio item not found."));
        return toPublicPortfolioDto(portfolio);
    }

    private ServiceEntity findService(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service not found."));
    }

    private ServicePortfolio findPortfolio(Long id) {
        return portfolioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio item not found."));
    }

    private String generateUniqueSlug(String name) {
        return generateUniqueSlug(name, null);
    }

    private String generateUniqueSlug(String name, Long excludedId) {
        String base = slugify(name);
        if (base.isEmpty()) {
            throw new IllegalArgumentException("Name must contain at least one letter or number.");
        }
        String candidate = base;
        int suffix = 2;
        while (true) {
            var existing = serviceRepository.findBySlug(candidate);
            if (existing.isEmpty()
                    || existing.map(ServiceEntity::getId).filter(id -> id.equals(excludedId)).isPresent()) {
                return candidate;
            }
            candidate = base + "-" + suffix++;
        }
    }

    private String slugify(String value) {
        String normalized = java.text.Normalizer.normalize(value.trim(), java.text.Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);
        String slug = normalized
                .replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.length() > 240 ? slug.substring(0, 240).replaceAll("-+$", "") : slug;
    }

    private void validateCoverForPublish(ServiceStatus status, String coverImageUrl) {
        if (status == ServiceStatus.PUBLISHED
                && (coverImageUrl == null || coverImageUrl.isBlank())) {
            throw new ConflictException("A published service requires a cover image.");
        }
    }

    private void validatePortfolioMedia(PortfolioMediaType mediaType, String mediaUrl,
                                        String thumbnailUrl, String externalUrl) {
        switch (mediaType) {
            case VIDEO, IMAGE, AUDIO -> validateRequiredUrl(mediaUrl, "Media URL");
            case EXTERNAL_LINK -> validateRequiredUrl(externalUrl, "External URL");
            case OTHER -> {
                if ((mediaUrl == null || mediaUrl.isBlank())
                        && (externalUrl == null || externalUrl.isBlank())) {
                    throw new IllegalArgumentException("OTHER media requires a media URL or external URL.");
                }
                validateOptionalUrl(mediaUrl, "Media URL");
                validateOptionalUrl(externalUrl, "External URL");
            }
        }
        validateOptionalUrl(thumbnailUrl, "Thumbnail URL");
    }

    private void validateOptionalImageReference(String url, String label) {
        if (url != null && !url.isBlank()) validateOptionalUrl(url, label);
    }

    private void validateRequiredUrl(String url, String label) {
        if (url == null || url.isBlank()) throw new IllegalArgumentException(label + " is required.");
        validateOptionalUrl(url, label);
    }

    private void validateOptionalUrl(String url, String label) {
        if (url == null || url.isBlank()) return;
        if (url.length() > 2048) throw new IllegalArgumentException(label + " must not exceed 2048 characters.");
        try {
            URI uri = URI.create(url);
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null) {
                throw new IllegalArgumentException(label + " must be a valid HTTPS URL.");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(label + " must be a valid HTTPS URL.");
        }
    }

    private PortfolioMediaType parseMediaType(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Media type is required.");
        try {
            return PortfolioMediaType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Media type must be VIDEO, IMAGE, AUDIO, EXTERNAL_LINK, or OTHER.");
        }
    }

    private ServiceStatus parseStatus(String value, ServiceStatus defaultValue) {
        if (value == null || value.isBlank()) {
            if (defaultValue != null) return defaultValue;
            throw new IllegalArgumentException("Status is required.");
        }
        try {
            return ServiceStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Status must be DRAFT or PUBLISHED.");
        }
    }

    private Pageable pageRequest(int page, int size, String sort, String direction,
                                 Set<String> allowed, String defaultSort) {
        String sortField = sort == null || sort.isBlank() ? defaultSort : sort.trim();
        if (!allowed.contains(sortField)) {
            throw new IllegalArgumentException("Sort must be one of " + String.join(", ", allowed) + ".");
        }
        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(direction == null || direction.isBlank() ? "ASC" : direction.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Sort direction must be ASC or DESC.");
        }
        return PageRequest.of(page, size, Sort.by(sortDirection, sortField));
    }

    private void validatePage(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("page must be zero or greater.");
        if (size < 1 || size > 100) throw new IllegalArgumentException("size must be between 1 and 100.");
    }

    private Integer normalizeDisplayOrder(Integer displayOrder) {
        int value = displayOrder == null ? 0 : displayOrder;
        if (value < 0) throw new IllegalArgumentException("displayOrder must be zero or greater.");
        return value;
    }

    private String normalizeRequired(String value, String label) {
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException(label + " is required.");
        String trimmed = value.trim();
        if (trimmed.length() > 200 && label.equals("Name")) {
            throw new IllegalArgumentException("Name must not exceed 200 characters.");
        }
        if (trimmed.length() > 200 && label.equals("Title")) {
            throw new IllegalArgumentException("Title must not exceed 200 characters.");
        }
        return trimmed;
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private Map<Long, Long> loadPortfolioCounts(List<ServiceEntity> services) {
        if (services.isEmpty()) return Map.of();
        List<Long> ids = services.stream().map(ServiceEntity::getId).toList();
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : portfolioRepository.countByServiceIds(ids)) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    private ServiceDtos.AdminServiceDto toAdminDto(ServiceEntity service) {
        return toAdminDto(service, 0);
    }

    private ServiceDtos.AdminServiceDto toAdminDto(ServiceEntity service, long portfolioCount) {
        return new ServiceDtos.AdminServiceDto(
                service.getId(), service.getName(), service.getSlug(), service.getDescription(),
                service.getCoverImageUrl(), service.getCoverImagePublicId(), service.getDisplayOrder(),
                service.getStatus(), portfolioCount, service.getCreatedAt(), service.getUpdatedAt());
    }

    private ServiceDtos.PublicServiceDto toPublicServiceDto(ServiceEntity service) {
        return new ServiceDtos.PublicServiceDto(
                service.getId(), service.getName(), service.getSlug(), service.getDescription(),
                service.getCoverImageUrl(), service.getDisplayOrder(),
                service.getCreatedAt(), service.getUpdatedAt());
    }

    private ServiceDtos.PortfolioDto toPortfolioDto(ServicePortfolio portfolio) {
        return new ServiceDtos.PortfolioDto(
                portfolio.getId(), portfolio.getService().getId(), portfolio.getTitle(),
                portfolio.getDescription(), portfolio.getMediaType(), portfolio.getMediaUrl(),
                portfolio.getThumbnailUrl(), portfolio.getExternalUrl(), portfolio.getDisplayOrder(),
                portfolio.getStatus(), portfolio.getCreatedAt(), portfolio.getUpdatedAt());
    }

    private ServiceDtos.PublicPortfolioDto toPublicPortfolioDto(ServicePortfolio portfolio) {
        return new ServiceDtos.PublicPortfolioDto(
                portfolio.getId(), portfolio.getService().getId(), portfolio.getTitle(),
                portfolio.getDescription(), portfolio.getMediaType(), portfolio.getMediaUrl(),
                portfolio.getThumbnailUrl(), portfolio.getExternalUrl(), portfolio.getDisplayOrder(),
                portfolio.getCreatedAt(), portfolio.getUpdatedAt());
    }

    private <T> ServiceDtos.PageSlice<T> toPageSlice(List<T> items, Page<?> page) {
        return new ServiceDtos.PageSlice<>(
                items, page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.isFirst(), page.isLast(),
                page.hasNext(), page.hasPrevious());
    }
}
