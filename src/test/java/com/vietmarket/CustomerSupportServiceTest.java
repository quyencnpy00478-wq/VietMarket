package com.vietmarket;

import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.repository.*;
import com.vietmarket.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Kiem thu don vi cho CustomerSupportService - cong ho tro KHACH HANG.
 * Dung Mockito thuan, KHONG can database.
 * Tap trung vao: phan quyen (chong IDOR), an ghi chu noi bo, kiem tra diem danh gia.
 */
@ExtendWith(MockitoExtension.class)
class CustomerSupportServiceTest {

    @Mock private SupportTicketService ticketService;
    @Mock private ComplaintService complaintService;
    @Mock private CsChatService chatService;
    @Mock private SupportTicketRepository ticketRepository;
    @Mock private ComplaintRepository complaintRepository;
    @Mock private ConversationRepository conversationRepository;
    @Mock private MessageRepository messageRepository;
    @Mock private TicketMessageRepository ticketMessageRepository;
    @Mock private TicketAttachmentRepository attachmentRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private CustomerSupportService service;

    private User customer1;
    private User customer2;
    private User staff;

    @BeforeEach
    void setUp() {
        customer1 = new User();
        customer1.setId(1L);
        customer1.setEmail("customer1@example.com");

        customer2 = new User();
        customer2.setId(2L);
        customer2.setEmail("customer2@example.com");

        staff = new User();
        staff.setId(3L);
        staff.setEmail("support@example.com");
        staff.setRole(new Role("CUSTOMER_SERVICE", "Nhan vien cham soc khach hang"));
    }

    // ---------- 1. PHAN QUYEN ----------

    @Test
    @DisplayName("canAccess: chu so huu xem duoc du lieu cua chinh minh")
    void canAccess_owner_true() {
        assertTrue(service.canAccess(customer1, customer1));
    }

    @Test
    @DisplayName("canAccess: khach khac KHONG xem duoc du lieu nguoi khac (chong IDOR)")
    void canAccess_otherCustomer_false() {
        assertFalse(service.canAccess(customer2, customer1));
    }

    @Test
    @DisplayName("canAccess: nhan vien CSKH xem duoc du lieu cua khach")
    void canAccess_staff_true() {
        assertTrue(service.canAccess(staff, customer1));
    }

    @Test
    @DisplayName("canAccess: null tra ve false, khong nem loi")
    void canAccess_null_false() {
        assertFalse(service.canAccess(null, customer1));
        assertFalse(service.canAccess(customer1, null));
    }

    @Test
    @DisplayName("myTicket: khach khac mo ticket -> nem ForbiddenException")
    void myTicket_otherCustomer_forbidden() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        when(ticketService.findById(10L)).thenReturn(t);

        assertThrows(ForbiddenException.class, () -> service.myTicket(10L, customer2));
    }

    @Test
    @DisplayName("myTicket: chu so huu mo ticket -> tra ve binh thuong")
    void myTicket_owner_ok() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        when(ticketService.findById(10L)).thenReturn(t);

        assertSame(t, service.myTicket(10L, customer1));
    }

    // ---------- 2. AN GHI CHU NOI BO ----------

    @Test
    @DisplayName("visibleMessages: khach KHONG thay ghi chu noi bo cua CSKH")
    void visibleMessages_hidesInternalNoteFromCustomer() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);

        TicketMessage publicMsg = new TicketMessage();
        publicMsg.setContent("Phan hoi cho khach");
        publicMsg.setInternalNote(false);

        TicketMessage internal = new TicketMessage();
        internal.setContent("Ghi chu noi bo - khong cho khach thay");
        internal.setInternalNote(true);

        when(ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(10L))
                .thenReturn(List.of(publicMsg, internal));

        List<TicketMessage> seen = service.visibleMessages(t, customer1);

        assertEquals(1, seen.size());
        assertEquals("Phan hoi cho khach", seen.get(0).getContent());
    }

    @Test
    @DisplayName("visibleMessages: nhan vien CSKH THAY ca ghi chu noi bo")
    void visibleMessages_staffSeesInternalNote() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);

        TicketMessage publicMsg = new TicketMessage();
        publicMsg.setInternalNote(false);
        TicketMessage internal = new TicketMessage();
        internal.setInternalNote(true);

        when(ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(10L))
                .thenReturn(List.of(publicMsg, internal));

        assertEquals(2, service.visibleMessages(t, staff).size());
    }

    // ---------- 3. DANH GIA 1-5 SAO ----------

    @Test
    @DisplayName("rate: diem 0 -> nem BusinessException")
    void rate_zero_throws() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        when(ticketService.findById(10L)).thenReturn(t);

        assertThrows(BusinessException.class, () -> service.rate(10L, customer1, 0, "te"));
    }

    @Test
    @DisplayName("rate: diem 6 -> nem BusinessException")
    void rate_six_throws() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        when(ticketService.findById(10L)).thenReturn(t);

        assertThrows(BusinessException.class, () -> service.rate(10L, customer1, 6, "tot"));
    }

    @Test
    @DisplayName("rate: diem null -> nem BusinessException")
    void rate_null_throws() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        when(ticketService.findById(10L)).thenReturn(t);

        assertThrows(BusinessException.class, () -> service.rate(10L, customer1, null, null));
    }

    @Test
    @DisplayName("rate: ticket chua giai quyet -> nem BusinessException")
    void rate_notFinished_throws() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        t.setStatus(TicketStatus.IN_PROGRESS);
        when(ticketService.findById(10L)).thenReturn(t);

        assertThrows(BusinessException.class, () -> service.rate(10L, customer1, 5, "ok"));
    }

    @Test
    @DisplayName("rate: ticket da dong + diem 5 -> luu thanh cong")
    void rate_closed_saves() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        t.setStatus(TicketStatus.CLOSED);
        when(ticketService.findById(10L)).thenReturn(t);
        when(ticketRepository.save(any(SupportTicket.class))).thenAnswer(i -> i.getArgument(0));

        SupportTicket saved = service.rate(10L, customer1, 5, "  Rat tot  ");

        assertEquals(5, saved.getSatisfactionRating());
        assertEquals("Rat tot", saved.getSatisfactionComment());
        verify(ticketRepository).save(t);
    }

    @Test
    @DisplayName("rate: nhan xet dai hon 500 ky tu bi cat con 500")
    void rate_longComment_truncated() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        t.setStatus(TicketStatus.RESOLVED);
        when(ticketService.findById(10L)).thenReturn(t);
        when(ticketRepository.save(any(SupportTicket.class))).thenAnswer(i -> i.getArgument(0));

        String longText = "x".repeat(800);
        SupportTicket saved = service.rate(10L, customer1, 4, longText);

        assertEquals(500, saved.getSatisfactionComment().length());
    }

    // ---------- 4. DONG YEU CAU ----------

    @Test
    @DisplayName("closeAsCustomer: ticket da dong -> nem BusinessException")
    void close_alreadyClosed_throws() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        t.setStatus(TicketStatus.CLOSED);
        when(ticketService.findById(10L)).thenReturn(t);

        assertThrows(BusinessException.class, () -> service.closeAsCustomer(10L, customer1));
    }

    @Test
    @DisplayName("closeAsCustomer: khach khac dong ho -> ForbiddenException")
    void close_otherCustomer_forbidden() {
        SupportTicket t = new SupportTicket();
        t.setId(10L);
        t.setCustomer(customer1);
        when(ticketService.findById(10L)).thenReturn(t);

        assertThrows(ForbiddenException.class, () -> service.closeAsCustomer(10L, customer2));
    }

    // ---------- 5. TAO YEU CAU ----------

    @Test
    @DisplayName("createTicket: chua dang nhap -> nem BusinessException")
    void createTicket_nullUser_throws() {
        assertThrows(BusinessException.class,
                () -> service.createTicket(null, new com.vietmarket.dto.TicketForm()));
    }

    @Test
    @DisplayName("createTicket: khach gui -> customerId bi ghi de bang chinh khach (khong gia mao duoc)")
    void createTicket_forcesOwnCustomerId() {
        com.vietmarket.dto.TicketForm form = new com.vietmarket.dto.TicketForm();
        form.setCustomerId(999L); // co tinh gia mao
        SupportTicket created = new SupportTicket();
        when(ticketService.create(any(), any(), any())).thenReturn(created);

        service.createTicket(customer1, form);

        assertEquals(1L, form.getCustomerId(), "customerId phai bi ghi de thanh id cua nguoi gui");
    }
}
