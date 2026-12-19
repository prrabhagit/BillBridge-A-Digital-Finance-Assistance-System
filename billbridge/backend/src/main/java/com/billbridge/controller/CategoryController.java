package com.billbridge.controller;

import com.billbridge.dto.CategoryRequest;
import com.billbridge.dto.CategoryResponse;
import com.billbridge.dto.UpdateCategoryRequest;
import com.billbridge.security.AuthenticatedUser;
import com.billbridge.service.CategoryService;
import com.billbridge.util.ClientInfo;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Categories")
public class CategoryController {

    private final CategoryService categories;

    @GetMapping("/categories")
    public List<CategoryResponse> list() {
        return categories.listActive();
    }

    @PostMapping("/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@AuthenticationPrincipal AuthenticatedUser admin,
                                   @Valid @RequestBody CategoryRequest request, HttpServletRequest http) {
        return categories.create(admin.id(), request, ClientInfo.from(http));
    }

    @PatchMapping("/admin/categories/{id}")
    public CategoryResponse update(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable Short id,
                                   @Valid @RequestBody UpdateCategoryRequest request, HttpServletRequest http) {
        return categories.update(admin.id(), id, request, ClientInfo.from(http));
    }
}
