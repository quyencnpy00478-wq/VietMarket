package com.vietmarket.controller;

import com.vietmarket.entity.AccountStatus;
import com.vietmarket.entity.ProductReport;
import com.vietmarket.exception.NotFoundException;
import com.vietmarket.repository.ProductReportRepository;
import com.vietmarket.security.CurrentUser;
import com.vietmarket.service.AdminAuditService;
import com.vietmarket.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class ProductReportController {
    private final ProductReportRepository reports;
    private final ProductService products;
    private final CurrentUser currentUser;
    private final AdminAuditService audit;

    @PostMapping("/product/{id}/report")
    public String submit(@PathVariable Long id, @RequestParam String reason, RedirectAttributes redirect) {
        var reporter = currentUser.require();
        var product = products.findById(id);
        String clean = reason.strip();
        if (!"CUSTOMER".equals(reporter.getRole().getName()) || reporter.getEffectiveAccountStatus() != AccountStatus.APPROVED
                || !product.getStatus().isPublic() || product.getSeller().getId().equals(reporter.getId())
                || clean.isBlank() || clean.length() > 450) {
            redirect.addFlashAttribute("errorMessage", "Hãy chọn sản phẩm công khai của người bán khác và nhập lý do từ 1 đến 450 ký tự.");
            return "redirect:/product/" + id;
        }
        var report = new ProductReport();
        report.setProductId(id);
        report.setReporterId(reporter.getId());
        report.setProductName(product.getName());
        report.setReason(clean);
        try {
            reports.saveAndFlush(report);
            redirect.addFlashAttribute("successMessage", "Đã gửi báo cáo sản phẩm.");
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("errorMessage", "Bạn đã báo cáo sản phẩm này.");
        }
        return "redirect:/product/" + id;
    }

    @GetMapping({"/admin/product-reports", "/cs/product-reports"})
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        boolean admin = currentUser.require().isAdmin();
        model.addAttribute("admin", admin);
        model.addAttribute("reportPath", admin ? "/admin/product-reports" : "/cs/product-reports");
        model.addAttribute("reports", reports.findAll(PageRequest.of(Math.max(0, page), 20,
                Sort.by(Sort.Direction.DESC, "createdAt", "id"))));
        return "admin/product-reports";
    }

    @Transactional
    @PostMapping("/admin/product-reports/{id}/resolve")
    public String resolve(@PathVariable Long id, @RequestParam String resolution, RedirectAttributes redirect) {
        var report = reports.findForResolution(id).orElseThrow(() -> new NotFoundException("Không tìm thấy báo cáo."));
        if (report.getResolvedAt() != null || resolution.isBlank() || resolution.strip().length() > 450) {
            redirect.addFlashAttribute("errorMessage", "Báo cáo phải chưa được xử lý và kết quả cần từ 1 đến 450 ký tự.");
        } else {
            var admin = currentUser.require();
            report.setResolution(resolution.strip());
            report.setResolvedBy(admin.getId());
            report.setResolvedAt(java.time.LocalDateTime.now());
            audit.record(admin, "RESOLVE_PRODUCT_REPORT", "PRODUCT", report.getProductId(), resolution.strip());
            redirect.addFlashAttribute("successMessage", "Đã lưu kết quả xử lý.");
        }
        return "redirect:/admin/product-reports";
    }
}
