package com.vietmarket.service;

import com.vietmarket.dto.FaqForm;
import com.vietmarket.entity.Faq;
import com.vietmarket.entity.User;
import com.vietmarket.exception.BusinessException;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.FaqRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Nghiệp vụ FAQ.
 * CSKH được tạo/sửa câu trả lời mẫu (PUBLISHED) và
 * gửi ĐỀ XUẤT câu hỏi mới (PROPOSED) để Admin duyệt.
 */
@Service
@RequiredArgsConstructor
public class FaqService {

    private final FaqRepository faqRepository;

    public List<Faq> all() {
        return faqRepository.findAllByOrderBySortOrderAsc();
    }

    public List<Faq> published() {
        return faqRepository.findByActiveTrueAndStatusOrderBySortOrderAsc(Faq.STATUS_PUBLISHED);
    }

    public List<Faq> search(String kw) {
        return faqRepository.search(kw == null || kw.isBlank() ? null : kw.trim());
    }

    public List<Faq> proposals() {
        return faqRepository.findByActiveTrueAndStatusOrderBySortOrderAsc(Faq.STATUS_PROPOSED);
    }

    public Faq findById(Long id) {
        return faqRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy câu hỏi"));
    }

    /** Tạo FAQ mới - CSKH tạo ra là PROPOSED, Admin duyệt thành PUBLISHED. */
    @Transactional
    public Faq create(FaqForm form, User actor, boolean publishDirectly) {
        Faq f = new Faq();
        applyForm(f, form);
        f.setCreatedBy(actor);
        f.setStatus(publishDirectly ? Faq.STATUS_PUBLISHED : Faq.STATUS_PROPOSED);
        return faqRepository.save(f);
    }

    @Transactional
    public Faq update(Long id, FaqForm form, User actor) {
        Faq f = findById(id);
        applyForm(f, form);
        return faqRepository.save(f);
    }

    /** Admin duyệt câu hỏi đề xuất -> đăng công khai. */
    @Transactional
    public Faq approve(Long id, User actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new BusinessException("Chỉ quản trị viên mới được duyệt câu hỏi đề xuất");
        }
        Faq f = findById(id);
        f.setStatus(Faq.STATUS_PUBLISHED);
        f.setActive(true);
        return faqRepository.save(f);
    }

    @Transactional
    public void delete(Long id) {
        Faq f = findById(id);
        faqRepository.delete(f);
    }

    private void applyForm(Faq f, FaqForm form) {
        if (form.getQuestion() == null || form.getQuestion().trim().length() < 5) {
            throw new BusinessException("Câu hỏi phải có ít nhất 5 ký tự");
        }
        if (form.getAnswer() == null || form.getAnswer().trim().length() < 5) {
            throw new BusinessException("Câu trả lời phải có ít nhất 5 ký tự");
        }
        f.setQuestion(form.getQuestion().trim());
        f.setAnswer(form.getAnswer().trim());
        f.setCategory(form.getCategory() == null || form.getCategory().isBlank()
                ? null : form.getCategory().trim());
        f.setSortOrder(form.getSortOrder() == null ? 0 : form.getSortOrder());
        f.setActive(form.isActive());
    }
}
