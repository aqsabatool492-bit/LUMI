package com.lumi.assistant.web;

import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dto.announcement.AnnouncementResponse;
import com.lumi.assistant.dto.catalogue.CategoryResponse;
import com.lumi.assistant.dto.catalogue.FaqResponse;
import com.lumi.assistant.dto.catalogue.ServiceResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.dialogflow.DialogflowSettingsResponse;
import com.lumi.assistant.dto.dialogflow.DialogflowStatusResponse;
import com.lumi.assistant.dto.dialogflow.WebhookResponseDto;
import com.lumi.assistant.dto.notification.NotificationResponse;
import com.lumi.assistant.dto.user.UserResponse;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import com.lumi.assistant.service.admin.AdminUserService;
import com.lumi.assistant.service.announcement.AnnouncementService;
import com.lumi.assistant.service.catalogue.AdminCatalogueService;
import com.lumi.assistant.service.catalogue.ServiceCatalogueService;
import com.lumi.assistant.service.dialogflow.AdminDialogflowService;
import com.lumi.assistant.service.notification.NotificationService;
import com.lumi.assistant.web.admin.AdminAnnouncementController;
import com.lumi.assistant.web.admin.AdminCatalogueController;
import com.lumi.assistant.web.admin.AdminDialogflowController;
import com.lumi.assistant.web.admin.AdminUserController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CatalogueController.class, AnnouncementController.class, AdminUserController.class,
        AdminCatalogueController.class, AdminAnnouncementController.class,
        NotificationController.class, AdminDialogflowController.class})
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class})
class Phase5ControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServiceCatalogueService catalogueService;
    @MockBean
    private AdminUserService adminUserService;
    @MockBean
    private AdminCatalogueService adminCatalogueService;
    @MockBean
    private AnnouncementService announcementService;
    @MockBean
    private NotificationService notificationService;
    @MockBean
    private AdminDialogflowService adminDialogflowService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private CustomUserDetailsService userDetailsService;

    // ---------- Catalogue (U3) ----------

    @Test
    void announcementsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void announcementsListWorksForUser() throws Exception {
        when(announcementService.listForUser()).thenReturn(List.of(new AnnouncementResponse()));
        mockMvc.perform(get("/api/announcements").with(TestAuth.user(5L)))
                .andExpect(status().isOk());
    }

    @Test
    void catalogueRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/catalogue/categories"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void catalogueCategoriesWorkForUser() throws Exception {
        when(catalogueService.listActiveCategories()).thenReturn(List.of(new CategoryResponse()));
        mockMvc.perform(get("/api/catalogue/categories").with(TestAuth.user(5L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void catalogueServicesSearchWorks() throws Exception {
        Page<ServiceResponse> page = new PageImpl<>(List.of(new ServiceResponse()));
        when(catalogueService.searchServices(any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(page, x -> x));
        mockMvc.perform(get("/api/catalogue/services").param("q", "passport")
                        .with(TestAuth.user(5L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void catalogueServiceFaqsWork() throws Exception {
        when(catalogueService.listPublishedFaqs(3L)).thenReturn(List.of(new FaqResponse()));
        mockMvc.perform(get("/api/catalogue/services/3/faqs").with(TestAuth.user(5L)))
                .andExpect(status().isOk());
    }

    // ---------- Admin users (A2) ----------

    @Test
    void adminUsersRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(TestAuth.user(5L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminUsersSearchWorksForAdmin() throws Exception {
        Page<UserResponse> page = new PageImpl<>(List.of(new UserResponse()));
        when(adminUserService.searchUsers(any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(page, x -> x));
        mockMvc.perform(get("/api/admin/users").with(TestAuth.admin(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void adminSetActiveValidatesBody() throws Exception {
        mockMvc.perform(patch("/api/admin/users/9/active")
                        .with(TestAuth.admin(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminSetActiveWorks() throws Exception {
        when(adminUserService.setActive(eq(9L), eq(false), any()))
                .thenReturn(new UserResponse());
        mockMvc.perform(patch("/api/admin/users/9/active")
                        .with(TestAuth.admin(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    void adminRolesListWorks() throws Exception {
        when(adminUserService.listRoles()).thenReturn(List.of("ADMIN", "USER"));
        mockMvc.perform(get("/api/admin/roles").with(TestAuth.admin(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value("ADMIN"));
    }

    // ---------- Admin catalogue (A3) ----------

    @Test
    void adminCatalogueRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/catalogue/categories").with(TestAuth.user(5L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCatalogueCategoriesWork() throws Exception {
        when(adminCatalogueService.listAllCategories()).thenReturn(List.of(new CategoryResponse()));
        mockMvc.perform(get("/api/admin/catalogue/categories").with(TestAuth.admin(1L)))
                .andExpect(status().isOk());
    }

    @Test
    void adminCatalogueCreateCategoryValidates() throws Exception {
        mockMvc.perform(post("/api/admin/catalogue/categories")
                        .with(TestAuth.admin(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"slug\":\"Bad Slug\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminAnnouncementsRequireAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/announcements").with(TestAuth.user(5L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAnnouncementsListWorks() throws Exception {
        when(announcementService.listAllForAdmin()).thenReturn(List.of(new AnnouncementResponse()));
        mockMvc.perform(get("/api/admin/announcements").with(TestAuth.admin(1L)))
                .andExpect(status().isOk());
    }

    // ---------- Notifications (U1) ----------

    @Test
    void notificationsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void notificationsListWorksForUser() throws Exception {
        Page<NotificationResponse> page = new PageImpl<>(List.of(new NotificationResponse()));
        when(notificationService.listForUser(eq(5L), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(page, x -> x));
        mockMvc.perform(get("/api/notifications").with(TestAuth.user(5L)))
                .andExpect(status().isOk());
    }

    @Test
    void notificationsUnreadCountWorks() throws Exception {
        when(notificationService.countUnread(5L)).thenReturn(3L);
        mockMvc.perform(get("/api/notifications/unread/count").with(TestAuth.user(5L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(3));
    }

    // ---------- Admin Dialogflow (A4) ----------

    @Test
    void adminDialogflowRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/dialogflow/status").with(TestAuth.user(5L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminDialogflowStatusWorks() throws Exception {
        when(adminDialogflowService.status()).thenReturn(new DialogflowStatusResponse());
        mockMvc.perform(get("/api/admin/dialogflow/status").with(TestAuth.admin(1L)))
                .andExpect(status().isOk());
    }

    @Test
    void adminDialogflowSettingsWorks() throws Exception {
        when(adminDialogflowService.getSettings()).thenReturn(new DialogflowSettingsResponse());
        mockMvc.perform(get("/api/admin/dialogflow/settings").with(TestAuth.admin(1L)))
                .andExpect(status().isOk());
    }

    @Test
    void adminDialogflowWebhookTestWorks() throws Exception {
        when(adminDialogflowService.testWebhook(any()))
                .thenReturn(new WebhookResponseDto("ok"));
        mockMvc.perform(post("/api/admin/dialogflow/webhook/test").with(TestAuth.admin(1L)))
                .andExpect(status().isOk());
    }
}
