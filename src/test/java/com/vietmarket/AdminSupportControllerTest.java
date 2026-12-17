package com.vietmarket;

import com.vietmarket.controller.AdminSupportController;
import com.vietmarket.entity.Role;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.repository.UserRepository;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Kiem thu don vi cho AdminSupportController - cac rang buoc BAO MAT khi cap/thu hoi quyen CSKH.
 * Dung Mockito thuan, KHONG can database.
 */
@ExtendWith(MockitoExtension.class)
class AdminSupportControllerTest {

    @Mock private UserRepository userRepository;
    @Mock private UserService userService;
    @Mock private SupportTicketService ticketService;
    @Mock private ComplaintService complaintService;
    @Mock private AdminAuditService adminAuditService;
    @Mock private CurrentUser currentUser;

    @InjectMocks private AdminSupportController controller;

    private User admin;
    private User normalUser;
    private User csUser;
    private RedirectAttributes ra;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@example.com");
        admin.setRole(new Role("ADMIN", "Quan tri vien"));

        normalUser = new User();
        normalUser.setId(2L);
        normalUser.setEmail("customer1@example.com");
        normalUser.setRole(new Role("CUSTOMER", "Khach hang"));

        csUser = new User();
        csUser.setId(3L);
        csUser.setEmail("support@example.com");
        csUser.setRole(new Role("CUSTOMER_SERVICE", "Nhan vien CSKH"));

        ra = new RedirectAttributesModelMap();
    }

    // ---------- 1. CAP QUYEN ----------

    @Test
    @DisplayName("grant: cap quyen CSKH cho khach thuong -> goi service + ghi audit")
    void grant_normalUser_ok() {
        when(currentUser.require()).thenReturn(admin);
        when(userRepository.findById(2L)).thenReturn(Optional.of(normalUser));
        when(userService.grantCustomerServiceRole(2L, 1L)).thenReturn(normalUser);

        String view = controller.grant(2L, ra);

        assertEquals("redirect:/admin/support/staff", view);
        verify(userService).grantCustomerServiceRole(2L, 1L);
        verify(adminAuditService).record(eq(admin), eq("GRANT_CS"), eq("USER"), eq(2L), anyString());
        assertNotNull(ra.getFlashAttributes().get("success"));
    }

    @Test
    @DisplayName("grant: KHONG cap quyen cho tai khoan da la ADMIN")
    void grant_adminAccount_rejected() {
        when(currentUser.require()).thenReturn(admin);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        controller.grant(1L, ra);

        verify(userService, never()).grantCustomerServiceRole(anyLong(), anyLong());
        assertNotNull(ra.getFlashAttributes().get("error"));
    }

    @Test
    @DisplayName("grant: KHONG cap lai cho tai khoan da la CSKH")
    void grant_alreadyCs_rejected() {
        when(currentUser.require()).thenReturn(admin);
        when(userRepository.findById(3L)).thenReturn(Optional.of(csUser));

        controller.grant(3L, ra);

        verify(userService, never()).grantCustomerServiceRole(anyLong(), anyLong());
        assertNotNull(ra.getFlashAttributes().get("error"));
    }

    @Test
    @DisplayName("grant: tai khoan khong ton tai -> bao loi, khong crash")
    void grant_missingUser_error() {
        when(currentUser.require()).thenReturn(admin);
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        String view = controller.grant(999L, ra);

        assertEquals("redirect:/admin/support/staff", view);
        assertNotNull(ra.getFlashAttributes().get("error"));
    }

    // ---------- 2. THU HOI QUYEN ----------

    @Test
    @DisplayName("revoke: KHONG the thu hoi quyen cua ADMIN")
    void revoke_adminAccount_rejected() {
        when(currentUser.require()).thenReturn(admin);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        controller.revoke(1L, ra);

        verify(userService, never()).revokeCustomerServiceRole(anyLong(), anyLong());
        assertNotNull(ra.getFlashAttributes().get("error"));
    }

    @Test
    @DisplayName("revoke: KHONG the tu thu hoi quyen cua chinh minh")
    void revoke_self_rejected() {
        User otherAdmin = new User();
        otherAdmin.setId(9L);
        otherAdmin.setEmail("admin2@example.com");
        otherAdmin.setRole(new Role("ADMIN", "Quan tri vien"));

        when(currentUser.require()).thenReturn(otherAdmin);
        when(userRepository.findById(9L)).thenReturn(Optional.of(otherAdmin));

        controller.revoke(9L, ra);

        verify(userService, never()).revokeCustomerServiceRole(anyLong(), anyLong());
        assertNotNull(ra.getFlashAttributes().get("error"));
    }

    @Test
    @DisplayName("revoke: thu hoi quyen cua nhan vien CSKH -> thanh cong + ghi audit")
    void revoke_csUser_ok() {
        when(currentUser.require()).thenReturn(admin);
        when(userRepository.findById(3L)).thenReturn(Optional.of(csUser));
        when(userService.revokeCustomerServiceRole(3L, 1L)).thenReturn(csUser);

        String view = controller.revoke(3L, ra);

        assertEquals("redirect:/admin/support/staff", view);
        verify(userService).revokeCustomerServiceRole(3L, 1L);
        verify(adminAuditService).record(eq(admin), eq("REVOKE_CS"), eq("USER"), eq(3L), anyString());
        assertNotNull(ra.getFlashAttributes().get("success"));
    }

    // ---------- 3. LOI NGHIEP VU TU SERVICE ----------

    @Test
    @DisplayName("grant: service nem BusinessException -> hien loi, khong crash")
    void grant_serviceThrows_errorShown() {
        when(currentUser.require()).thenReturn(admin);
        when(userRepository.findById(2L)).thenReturn(Optional.of(normalUser));
        when(userService.grantCustomerServiceRole(2L, 1L))
                .thenThrow(new BusinessException("Khong the cap quyen"));

        String view = controller.grant(2L, ra);

        assertEquals("redirect:/admin/support/staff", view);
        assertEquals("Khong the cap quyen", ra.getFlashAttributes().get("error"));
    }
}
