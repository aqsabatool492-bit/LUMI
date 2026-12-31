package com.lumi.assistant.web.admin;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.user.AssignRoleRequest;
import com.lumi.assistant.dto.user.SetActiveRequest;
import com.lumi.assistant.dto.user.UserResponse;
import com.lumi.assistant.service.admin.AdminUserService;
import com.lumi.assistant.web.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin user management (A2). Protected by SecurityConfig: /api/admin/**
 * requires ROLE_ADMIN. All business rules (last-admin protection, self
 * deactivation block, audit) live in {@link AdminUserService}.
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin — Users", description = "User management (admin)")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @Operation(summary = "Search / filter users")
    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                adminUserService.searchUsers(q, active, page, size)));
    }

    @Operation(summary = "Get a user's details")
    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<UserResponse>> get(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.getUser(userId)));
    }

    @Operation(summary = "Activate or deactivate a user")
    @PatchMapping("/users/{userId}/active")
    public ResponseEntity<ApiResponse<UserResponse>> setActive(
            @PathVariable Long userId,
            @Valid @RequestBody SetActiveRequest request,
            HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Account status updated",
                adminUserService.setActive(userId, request.getActive(), CurrentUser.actor(http))));
    }

    @Operation(summary = "Assign a role to a user")
    @PostMapping("/users/{userId}/roles")
    public ResponseEntity<ApiResponse<UserResponse>> assignRole(
            @PathVariable Long userId,
            @Valid @RequestBody AssignRoleRequest request,
            HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Role assigned",
                adminUserService.assignRole(userId, request.getRole(), CurrentUser.actor(http))));
    }

    @Operation(summary = "Remove a role from a user")
    @DeleteMapping("/users/{userId}/roles/{role}")
    public ResponseEntity<ApiResponse<UserResponse>> removeRole(
            @PathVariable Long userId,
            @PathVariable String role,
            HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Role removed",
                adminUserService.removeRole(userId, role, CurrentUser.actor(http))));
    }

    @Operation(summary = "List assignable roles")
    @GetMapping("/roles")
    public ResponseEntity<ApiResponse<List<String>>> roles() {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.listRoles()));
    }
}
