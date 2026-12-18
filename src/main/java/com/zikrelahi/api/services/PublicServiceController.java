package com.zikrelahi.api.services;

import com.zikrelahi.api.common.ApiResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PublicServiceController {

    private final ServiceManagementService service;

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<ServiceDtos.PageSlice<ServiceDtos.PublicServiceDto>>> listServices(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "displayOrder") String sort,
            @RequestParam(defaultValue = "ASC") String direction) {
        return ResponseEntity.ok(ApiResponse.ok(service.listPublicServices(page, size, sort, direction)));
    }

    @GetMapping("/services/{slug}")
    public ResponseEntity<ApiResponse<ServiceDtos.PublicServiceDto>> getService(
            @PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(service.getPublicService(slug)));
    }

    @GetMapping("/services/{slug}/portfolio")
    public ResponseEntity<ApiResponse<ServiceDtos.PageSlice<ServiceDtos.PublicPortfolioDto>>> listPortfolio(
            @PathVariable String slug,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "displayOrder") String sort,
            @RequestParam(defaultValue = "ASC") String direction) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.listPublicPortfolio(slug, page, size, sort, direction)));
    }

    @GetMapping("/portfolio/{id}")
    public ResponseEntity<ApiResponse<ServiceDtos.PublicPortfolioDto>> getPortfolio(
            @PathVariable @Min(1) Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.getPublicPortfolio(id)));
    }
}
