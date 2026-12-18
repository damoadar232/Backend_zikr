package com.zikrelahi.api.services;

import com.zikrelahi.api.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminServiceController {

    private final ServiceManagementService service;

    @PostMapping("/services")
    public ResponseEntity<ApiResponse<ServiceDtos.AdminServiceDto>> createService(
            @Valid @RequestBody ServiceDtos.CreateServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(service.createService(request)));
    }

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<ServiceDtos.PageSlice<ServiceDtos.AdminServiceDto>>> listServices(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "displayOrder") String sort,
            @RequestParam(defaultValue = "ASC") String direction) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.listServices(page, size, query, status, sort, direction)));
    }

    @GetMapping("/services/{id}")
    public ResponseEntity<ApiResponse<ServiceDtos.AdminServiceDto>> getService(@PathVariable @Min(1) Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.getService(id)));
    }

    @PutMapping("/services/{id}")
    public ResponseEntity<ApiResponse<ServiceDtos.AdminServiceDto>> updateService(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody ServiceDtos.UpdateServiceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(service.updateService(id, request)));
    }

    @PatchMapping("/services/{id}/status")
    public ResponseEntity<ApiResponse<ServiceDtos.AdminServiceDto>> updateServiceStatus(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody ServiceDtos.StatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(service.updateServiceStatus(id, request.status())));
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable @Min(1) Long id) {
        service.deleteService(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/services/{serviceId}/portfolio")
    public ResponseEntity<ApiResponse<ServiceDtos.PortfolioDto>> createPortfolio(
            @PathVariable @Min(1) Long serviceId,
            @Valid @RequestBody ServiceDtos.CreatePortfolioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(service.createPortfolio(serviceId, request)));
    }

    @GetMapping("/services/{serviceId}/portfolio")
    public ResponseEntity<ApiResponse<ServiceDtos.PageSlice<ServiceDtos.PortfolioDto>>> listPortfolio(
            @PathVariable @Min(1) Long serviceId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String mediaType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "displayOrder") String sort,
            @RequestParam(defaultValue = "ASC") String direction) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.listPortfolio(serviceId, page, size, query, mediaType, status, sort, direction)));
    }

    @GetMapping("/portfolio/{portfolioId}")
    public ResponseEntity<ApiResponse<ServiceDtos.PortfolioDto>> getPortfolio(
            @PathVariable @Min(1) Long portfolioId) {
        return ResponseEntity.ok(ApiResponse.ok(service.getPortfolio(portfolioId)));
    }

    @PutMapping("/portfolio/{portfolioId}")
    public ResponseEntity<ApiResponse<ServiceDtos.PortfolioDto>> updatePortfolio(
            @PathVariable @Min(1) Long portfolioId,
            @Valid @RequestBody ServiceDtos.UpdatePortfolioRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(service.updatePortfolio(portfolioId, request)));
    }

    @PatchMapping("/portfolio/{portfolioId}/status")
    public ResponseEntity<ApiResponse<ServiceDtos.PortfolioDto>> updatePortfolioStatus(
            @PathVariable @Min(1) Long portfolioId,
            @Valid @RequestBody ServiceDtos.StatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.updatePortfolioStatus(portfolioId, request.status())));
    }

    @DeleteMapping("/portfolio/{portfolioId}")
    public ResponseEntity<Void> deletePortfolio(@PathVariable @Min(1) Long portfolioId) {
        service.deletePortfolio(portfolioId);
        return ResponseEntity.noContent().build();
    }
}
