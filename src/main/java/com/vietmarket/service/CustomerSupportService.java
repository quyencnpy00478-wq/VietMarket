package com.vietmarket.service;

import com.vietmarket.dto.ComplaintForm;
import com.vietmarket.dto.TicketForm;
import com.vietmarket.entity.*;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.ForbiddenException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * CỔNG TỰ PHỤC VỤ CỦA KHÁCH HÀNG (self-service portal).
 *
 * BỔ SUNG: trước đây toàn bộ yêu cầu hỗ trợ / khiếu nại / chat chỉ tạo được từ
 * phía nhân viên CSKH (/cs/**) — khách hàng không có chỗ nào để tự gửi.
 * Module này KHÔNG tạo bảng mới: tái sử dụng support_tickets, complaints,
 * conversations, messages, ticket_messages, ticket_attachments sẵn có.
 *
 * Mọi phương thức đều kiểm tra quyền sở hữu: khách chỉ chạm được dữ liệu của mình
 * (chống IDOR), nhân viên CSKH/Admin được xem với vai trò hỗ trợ.
 */
@Service
@RequiredArgsConstructor
public class CustomerSupportService {

    private final SupportTicketService ticketService;
    private final ComplaintService complaintService;
    private final CsChatService chatService;
    private final SupportTicketRepository ticketRepository;
    private final ComplaintRepository complaintRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final TicketMessageRepository ticketMessageRepository;
    private final TicketAttachmentRepository attachmentRepository;
    private final UserRepository userRepository;

    // ==================== QUYỀN TRUY CẬP ====================

    /** Người dùng này có được xem dữ liệu hỗ trợ của chủ sở hữu kia không? */
    public boolean canAccess(User viewer, User owner) {
        if (viewer == null || owner == null) {
            return false;
        }
        if (viewer.getId().equals(owner.getId())) {
            return true;
        }
        return viewer.isCustomerService();
    }

    private void requireOwnerOrStaff(User viewer, User owner, String what) {
        if (!canAccess(viewer, owner)) {
            throw new ForbiddenException("Bạn không có quyền xem " + what + " này");
        }
    }

    // ==================== YÊU CẦU HỖ TRỢ ====================

    /** Khách tự gửi yêu cầu hỗ trợ. */
    @Transactional
    public SupportTicket createTicket(User customer, TicketForm form) {
        if (customer == null) {
            throw new BusinessException("Bạn cần đăng nhập để gửi yêu cầu hỗ trợ");
        }
        // Khách tự gửi thì không được chọn hộ khách khác
        form.setCustomerId(customer.getId());
        return ticketService.create(customer, form, customer);
    }

    /** Danh sách yêu cầu của chính khách. */
    public List<SupportTicket> myTickets(User customer) {
        return ticketRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
    }

    public SupportTicket myTicket(Long id, User customer) {
        SupportTicket t = ticketService.findById(id);
        requireOwnerOrStaff(customer, t.getCustomer(), "yêu cầu hỗ trợ");
        return t;
    }

    /** Trao đổi hiển thị cho khách: ẨN ghi chú nội bộ của CSKH. */
    public List<TicketMessage> visibleMessages(SupportTicket t, User viewer) {
        List<TicketMessage> all = ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(t.getId());
        List<TicketMessage> result = new ArrayList<>();
        for (TicketMessage m : all) {
            if (m.isInternalNote() && !viewer.isCustomerService()) {
                continue; // khách không được thấy ghi chú nội bộ
            }
            result.add(m);
        }
        return result;
    }

    public List<TicketAttachment> attachmentsOf(SupportTicket t) {
        return attachmentRepository.findByTicketIdOrderByCreatedAtAsc(t.getId());
    }

    /** Khách trả lời trong ticket của mình. */
    @Transactional
    public TicketMessage replyAsCustomer(Long ticketId, User customer, String content) {
        SupportTicket t = myTicket(ticketId, customer);
        if (t.getStatus().isFinished()) {
            throw new BusinessException("Yêu cầu này đã " + t.getStatus().getLabel()
                    + ", không thể gửi thêm phản hồi");
        }
        TicketMessage saved = ticketService.addMessage(ticketId, customer, content, false);
        // Khách phản hồi -> chuyển trạng thái về "đang xử lý" nếu đang chờ khách
        if (t.getStatus() == TicketStatus.WAITING_CUSTOMER) {
            ticketService.changeStatus(ticketId, TicketStatus.IN_PROGRESS, customer,
                    "Khách hàng đã phản hồi");
        }
        return saved;
    }

    /** Khách tự đóng yêu cầu khi đã giải quyết. */
    @Transactional
    public SupportTicket closeAsCustomer(Long ticketId, User customer) {
        SupportTicket t = myTicket(ticketId, customer);
        if (t.getStatus() == TicketStatus.CLOSED) {
            throw new BusinessException("Yêu cầu này đã đóng rồi");
        }
        return ticketService.changeStatus(ticketId, TicketStatus.CLOSED, customer,
                "Khách hàng đóng yêu cầu");
    }

    /** Khách chấm điểm chất lượng CSKH 1-5 sao + nhận xét. */
    @Transactional
    public SupportTicket rate(Long ticketId, User customer, Integer rating, String comment) {
        SupportTicket t = myTicket(ticketId, customer);
        if (rating == null || rating < 1 || rating > 5) {
            throw new BusinessException("Điểm đánh giá phải từ 1 đến 5 sao");
        }
        if (!t.getStatus().isFinished()) {
            throw new BusinessException("Chỉ đánh giá được khi yêu cầu đã giải quyết hoặc đã đóng");
        }
        t.setSatisfactionRating(rating);
        t.setSatisfactionComment(comment == null || comment.isBlank() ? null
                : (comment.trim().length() > 500 ? comment.trim().substring(0, 500) : comment.trim()));
        return ticketRepository.save(t);
    }

    // ==================== KHIẾU NẠI ====================

    /** Khách tự gửi khiếu nại. */
    @Transactional
    public Complaint createComplaint(User customer, ComplaintForm form) {
        if (customer == null) {
            throw new BusinessException("Bạn cần đăng nhập để gửi khiếu nại");
        }
        return complaintService.create(form, customer);
    }

    public List<Complaint> myComplaints(User customer) {
        return complaintRepository.findByComplainantIdOrderByCreatedAtDesc(customer.getId());
    }

    public Complaint myComplaint(Long id, User customer) {
        Complaint c = complaintService.findById(id);
        requireOwnerOrStaff(customer, c.getComplainant(), "khiếu nại");
        return c;
    }

    // ==================== CHAT VỚI CSKH ====================

    /** Nhân viên CSKH đang trực (dùng để mở cuộc trò chuyện). */
    public User supportAgent() {
        List<User> staff = userRepository.findByRoleName("CUSTOMER_SERVICE");
        if (staff.isEmpty()) {
            staff = userRepository.findByRoleName("ADMIN");
        }
        return staff.isEmpty() ? null : staff.get(0);
    }

    /** Mở (hoặc tạo) cuộc trò chuyện giữa khách và nhân viên hỗ trợ. */
    @Transactional
    public Conversation openSupportChat(User customer) {
        User staff = supportAgent();
        if (staff == null) {
            throw new BusinessException("Hiện chưa có nhân viên hỗ trợ nào. Vui lòng gửi yêu cầu hỗ trợ.");
        }
        if (staff.getId().equals(customer.getId())) {
            throw new BusinessException("Bạn đang là nhân viên hỗ trợ, hãy dùng trang quản trị CSKH");
        }
        return conversationRepository.findBetween(customer.getId(), staff.getId())
                .orElseGet(() -> {
                    Conversation c = new Conversation();
                    if (customer.getId() < staff.getId()) {
                        c.setUser1(customer);
                        c.setUser2(staff);
                    } else {
                        c.setUser1(staff);
                        c.setUser2(customer);
                    }
                    return conversationRepository.save(c);
                });
    }

    /** Cuộc trò chuyện của khách với bộ phận hỗ trợ. */
    public List<Conversation> mySupportChats(User customer) {
        List<Conversation> all = conversationRepository.findAllOfUser(customer.getId());
        List<Conversation> result = new ArrayList<>();
        for (Conversation c : all) {
            User other = c.otherUser(customer.getId());
            if (other != null && other.isCustomerService()) {
                result.add(c);
            }
        }
        return result;
    }

    public Conversation myChat(Long id, User customer) {
        Conversation c = conversationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cuộc trò chuyện không tồn tại"));
        if (!c.getUser1().getId().equals(customer.getId())
                && !c.getUser2().getId().equals(customer.getId())
                && !customer.isCustomerService()) {
            throw new ForbiddenException("Bạn không có quyền xem cuộc trò chuyện này");
        }
        return c;
    }

    /** Tin nhắn trong cuộc trò chuyện của khách (chỉ người trong cuộc mới đọc được). */
    public List<Message> chatMessages(Long conversationId, User customer) {
        myChat(conversationId, customer);
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    /** Khách gửi tin nhắn cho CSKH. */
    @Transactional
    public Message sendChat(Long conversationId, User customer, String content) {
        Conversation c = myChat(conversationId, customer);
        return chatService.send(conversationId, customer, content, c.otherUser(customer.getId()));
    }

    /** Đánh dấu đã đọc tin nhắn của phía bên kia. */
    @Transactional
    public void markChatRead(Long conversationId, User customer) {
        myChat(conversationId, customer);
        messageRepository.markRead(conversationId, customer.getId());
    }
}
