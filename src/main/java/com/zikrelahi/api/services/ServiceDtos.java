package com.zikrelahi.api.services;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class ServiceDtos {
    private ServiceDtos() {}

    public record CreateServiceRequest(
            @NotBlank(message = "Name is required.") @Size(max = 200) String name,
            @NotBlank(message = "Description is required.") String description,
            String coverImageUrl,
            String coverImagePublicId,
            Integer displayOrder,
            String status) {}

    public record UpdateServiceRequest(
            @NotBlank(message = "Name is required.") @Size(max = 200) String name,
            @NotBlank(message = "Description is required.") String description,
            String coverImageUrl,
            String coverImagePublicId,
            Integer displayOrder) {}

    public record StatusRequest(
            @NotBlank(message = "Status is required.") String status) {}

    public record AdminServiceDto(
            Long id,
            String name,
            String slug,
            String description,
            String coverImageUrl,
            String coverImagePublicId,
            Integer displayOrder,
            ServiceStatus status,
            long portfolioItemCount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {}

    public record PublicServiceDto(
            Long id,
            String name,
            String slug,
            String description,
            String coverImageUrl,
            Integer displayOrder,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {}

    public record CreatePortfolioRequest(
            @NotBlank(message = "Title is required.") @Size(max = 200) String title,
            String description,
            @NotBlank(message = "Media type is required.") String mediaType,
            String mediaUrl,
            String thumbnailUrl,
            String externalUrl,
            Integer displayOrder,
            String status) {}

    public record UpdatePortfolioRequest(
            @NotBlank(message = "Title is required.") @Size(max = 200) String title,
            String description,
            @NotBlank(message = "Media type is required.") String mediaType,
            String mediaUrl,
            String thumbnailUrl,
            String externalUrl,
            Integer displayOrder) {}

    public record PortfolioDto(
            Long id,
            Long serviceId,
            String title,
            String description,
            PortfolioMediaType mediaType,
            String mediaUrl,
            String thumbnailUrl,
            String externalUrl,
            Integer displayOrder,
            ServiceStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {}

    public record PublicPortfolioDto(
            Long id,
            Long serviceId,
            String title,
            String description,
            PortfolioMediaType mediaType,
            String mediaUrl,
            String thumbnailUrl,
            String externalUrl,
            Integer displayOrder,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {}

    public record PageSlice<T>(
            List<T> items,
            int page,
            int size,
            long totalElements,
            int totalPages,
            boolean first,
            boolean last,
            boolean hasNext,
            boolean hasPrevious) {}
}
