window.vietmarketCsrfHeaders = function (headers = {}) {
    const token = document.querySelector('meta[name="_csrf"]');
    const name = document.querySelector('meta[name="_csrf_header"]');
    return token && name ? { ...headers, [name.content]: token.content } : headers;
};

/* ============================================================
   VIETMARKET - JavaScript dùng chung cho mọi trang
   ============================================================ */

/* ---------- Hiện thông báo nhanh (toast) ---------- */
function vmToast(message, type) {
    var el = document.createElement('div');
    el.className = 'vm-toast ' + (type || '');
    el.textContent = message;
    document.body.appendChild(el);
    setTimeout(function () { el.classList.add('show'); }, 20);
    setTimeout(function () {
        el.classList.remove('show');
        setTimeout(function () { el.remove(); }, 320);
    }, 3000);
}

/* ---------- Menu mobile ---------- */
document.addEventListener('DOMContentLoaded', function () {
    var toggle = document.getElementById('vmMobileToggle');
    var menu = document.getElementById('vmMobileMenu');
    if (toggle && menu) {
        toggle.setAttribute('aria-expanded', 'false');
        toggle.addEventListener('click', function (e) {
            e.stopPropagation();
            var isOpen = menu.classList.toggle('open');
            toggle.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
        });
        document.addEventListener('click', function (e) {
            if (menu.classList.contains('open') && !menu.contains(e.target) && !toggle.contains(e.target)) {
                menu.classList.remove('open');
                toggle.setAttribute('aria-expanded', 'false');
            }
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && menu.classList.contains('open')) {
                menu.classList.remove('open');
                toggle.setAttribute('aria-expanded', 'false');
                toggle.focus();
            }
        });
    }

    document.querySelectorAll('.vm-phone-side-toggle').forEach(function (button) {
        var sidebar = button.closest('.vm-side');
        sidebar.classList.add('vm-phone-side-ready');
        button.setAttribute('aria-expanded', 'false');
        button.addEventListener('click', function () {
            var isOpen = sidebar.classList.toggle('vm-phone-side-open');
            button.setAttribute('aria-expanded', String(isOpen));
        });
    });

    /* ---------- Menu tài khoản dropdown trên header (hover + click/touch) ---------- */
    (function () {
        var menuWrap = document.getElementById('vmAccountMenu');
        var trigger = document.getElementById('vmAccountTrigger');
        var dropdown = document.getElementById('vmAccountDropdown');
        if (!menuWrap || !trigger || !dropdown) return;

        var closeTimer = null;
        var canHover = window.matchMedia && window.matchMedia('(hover: hover)').matches;

        function setOpen(open) {
            if (closeTimer) {
                clearTimeout(closeTimer);
                closeTimer = null;
            }
            menuWrap.classList.toggle('is-open', open);
            trigger.setAttribute('aria-expanded', open ? 'true' : 'false');
        }

        if (canHover) {
            menuWrap.addEventListener('mouseenter', function () {
                setOpen(true);
            });
            menuWrap.addEventListener('mouseleave', function () {
                closeTimer = setTimeout(function () {
                    setOpen(false);
                }, 160);
            });
        }

        trigger.addEventListener('click', function (e) {
            e.preventDefault();
            e.stopPropagation();
            setOpen(!menuWrap.classList.contains('is-open'));
        });

        document.addEventListener('click', function (e) {
            if (menuWrap.classList.contains('is-open') && !menuWrap.contains(e.target)) {
                setOpen(false);
            }
        });

        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && menuWrap.classList.contains('is-open')) {
                setOpen(false);
                trigger.focus();
            }
        });
    })();

    /* ---------- Menu thông báo dropdown trên icon chuông header ---------- */
    (function () {
        var notifWrap = document.getElementById('vmNotifMenu');
        var notifTrigger = document.getElementById('vmNotifTrigger');
        var notifList = document.getElementById('vmNotifList');
        if (!notifWrap || !notifTrigger) return;

        function escapeHtml(str) {
            var div = document.createElement('div');
            div.textContent = str || '';
            return div.innerHTML;
        }

        function renderRecentNotifications(items) {
            if (!notifList) return;
            var csrfParam = notifList.getAttribute('data-csrf-param') || '';
            var csrfToken = notifList.getAttribute('data-csrf-token') || '';
            if (!Array.isArray(items) || items.length === 0) {
                notifList.innerHTML = '<div class="vm-notif-empty"><i class="bi bi-bell-slash" aria-hidden="true"></i><span>Chưa có thông báo nào</span></div>';
                return;
            }
            notifList.innerHTML = items.map(function (n) {
                var csrfField = (csrfParam && csrfToken)
                    ? '<input type="hidden" name="' + escapeHtml(csrfParam) + '" value="' + escapeHtml(csrfToken) + '">'
                    : '';
                var dot = n.read ? '' : '<span class="vm-notif-dot" aria-hidden="true"></span>';
                var content = n.content ? '<small>' + escapeHtml(n.content) + '</small>' : '';
                return '<form action="/notifications/' + encodeURIComponent(n.id) + '/open" method="post" class="vm-notif-item-form">'
                    + csrfField
                    + '<button type="submit" class="vm-notif-item' + (n.read ? '' : ' is-unread') + '" role="menuitem">'
                    + dot
                    + '<span class="vm-notif-item-body">'
                    + '<strong>' + escapeHtml(n.title) + '</strong>'
                    + content
                    + '<span class="vm-notif-time">' + escapeHtml(n.createdAt) + '</span>'
                    + '</span>'
                    + '</button>'
                    + '</form>';
            }).join('');
        }

        function setNotifOpen(open) {
            notifWrap.classList.toggle('is-open', open);
            notifTrigger.setAttribute('aria-expanded', open ? 'true' : 'false');
            if (open) {
                fetch('/notifications/recent', {
                    headers: { Accept: 'application/json' },
                    cache: 'no-store'
                }).then(function (r) {
                    if (!r.ok || r.redirected) return null;
                    return r.json();
                }).then(function (data) {
                    if (!data) return;
                    renderRecentNotifications(data.items);
                    document.querySelectorAll('[data-vm-count="notifications"]').forEach(function (badge) {
                        var count = data.unreadCount || 0;
                        badge.hidden = count === 0;
                        badge.textContent = count > 99 ? '99+' : String(count);
                    });
                }).catch(function () { /* keep SSR content on transient errors */ });
            }
        }

        notifTrigger.addEventListener('click', function (e) {
            e.preventDefault();
            e.stopPropagation();
            var accountMenu = document.getElementById('vmAccountMenu');
            if (accountMenu) accountMenu.classList.remove('is-open');
            setNotifOpen(!notifWrap.classList.contains('is-open'));
        });

        document.addEventListener('click', function (e) {
            if (notifWrap.classList.contains('is-open') && !notifWrap.contains(e.target)) {
                setNotifOpen(false);
            }
        });

        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && notifWrap.classList.contains('is-open')) {
                setNotifOpen(false);
                notifTrigger.focus();
            }
        });
    })();

    /* ---------- Sidebar Accordion (thu gọn / mở rộng mượt mà, tự mở nhóm active) ---------- */
    (function () {
        var currentPath = window.location.pathname.replace(/\/$/, '') || '/';
        document.querySelectorAll('.vm-side[data-vm-sidebar]').forEach(function (sidebar) {
            var sideKey = 'vm_side_' + sidebar.getAttribute('data-vm-sidebar');
            var sections = Array.from(sidebar.querySelectorAll('.vm-side-section'));
            if (sections.length === 0) return;

            var links = Array.from(sidebar.querySelectorAll('.vm-side-group-inner a[href]'));
            var hasActive = links.some(function (a) { return a.classList.contains('active'); });
            if (!hasActive) {
                var bestMatch = null;
                var bestLen = -1;
                links.forEach(function (a) {
                    var linkPath = (a.pathname || '').replace(/\/$/, '') || '/';
                    if (currentPath === linkPath || (linkPath !== '/' && currentPath.startsWith(linkPath + '/'))) {
                        if (linkPath.length > bestLen) {
                            bestLen = linkPath.length;
                            bestMatch = a;
                        }
                    }
                });
                if (bestMatch) {
                    bestMatch.classList.add('active');
                }
            }

            var saved = {};
            try {
                saved = JSON.parse(sessionStorage.getItem(sideKey) || '{}') || {};
            } catch (err) {
                saved = {};
            }

            var anyOpened = false;
            sections.forEach(function (sec) {
                var groupId = sec.getAttribute('data-side-group') || '';
                var btn = sec.querySelector('.vm-side-group-btn');
                var containsActive = Boolean(sec.querySelector('a.active'));
                var isSellerSide = sidebar.getAttribute('data-vm-sidebar') === 'seller';
                var open = containsActive || (groupId && saved[groupId] === true) || (isSellerSide && saved[groupId] !== false);
                if (open) anyOpened = true;
                sec.classList.toggle('is-open', open);
                if (btn) btn.setAttribute('aria-expanded', open ? 'true' : 'false');
            });

            if (!anyOpened && sections.length > 0) {
                sections[0].classList.add('is-open');
                var firstBtn = sections[0].querySelector('.vm-side-group-btn');
                if (firstBtn) firstBtn.setAttribute('aria-expanded', 'true');
            }

            sections.forEach(function (sec) {
                var groupId = sec.getAttribute('data-side-group') || '';
                var btn = sec.querySelector('.vm-side-group-btn');
                if (!btn) return;
                btn.addEventListener('click', function () {
                    var nextOpen = !sec.classList.contains('is-open');
                    sec.classList.toggle('is-open', nextOpen);
                    btn.setAttribute('aria-expanded', nextOpen ? 'true' : 'false');
                    if (groupId) {
                        saved[groupId] = nextOpen;
                        try {
                            sessionStorage.setItem(sideKey, JSON.stringify(saved));
                        } catch (err) { /* ignore storage errors */ }
                    }
                });
            });
        });
    })();

    var path = window.location.pathname.replace(/\/$/, '') || '/';
    document.querySelectorAll('.vm-phone-nav a').forEach(function (link) {
        var destination = link.pathname;
        if (path === destination || (destination !== '/' && path.startsWith(destination + '/'))
            || (link.dataset.phoneSection === 'products' && /\/product\/[^/]+$/.test(path) && !path.endsWith('/new'))) {
            link.setAttribute('aria-current', path === destination ? 'page' : 'location');
        }
    });

    /* ---------- Hiện / ẩn mật khẩu (bàn phím & trình đọc màn hình) ---------- */
    document.querySelectorAll('.vm-pw-toggle[data-pw-target]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            var targetId = btn.getAttribute('data-pw-target');
            var input = document.getElementById(targetId);
            if (!input) return;
            var showing = input.type === 'text';
            input.type = showing ? 'password' : 'text';
            btn.setAttribute('aria-pressed', showing ? 'false' : 'true');
            btn.setAttribute('aria-label', showing ? 'Hiện mật khẩu' : 'Ẩn mật khẩu');
            var icon = btn.querySelector('.bi');
            if (icon) {
                icon.className = showing ? 'bi bi-eye' : 'bi bi-eye-slash';
            }
        });
    });

    /* ---------- Trạng thái đang xử lý khi gửi form & khôi phục khi Back ---------- */
    function resetSubmitButtons() {
        document.querySelectorAll('[data-vm-orig-html]').forEach(function (btn) {
            btn.innerHTML = btn.getAttribute('data-vm-orig-html');
            btn.disabled = false;
            btn.classList.remove('is-loading');
            btn.removeAttribute('aria-busy');
            if (btn.dataset && btn.dataset.submitting) {
                btn.dataset.submitting = 'false';
            }
        });
        var sellerBtn = document.getElementById('submitSellerAppBtn');
        if (sellerBtn && sellerBtn.disabled) {
            sellerBtn.disabled = false;
            if (sellerBtn.dataset) sellerBtn.dataset.submitting = 'false';
        }
        var orderBtn = document.getElementById('vmPlaceOrderBtn');
        if (orderBtn && orderBtn.disabled) {
            orderBtn.disabled = false;
            if (orderBtn.getAttribute('data-vm-orig-html')) {
                orderBtn.innerHTML = orderBtn.getAttribute('data-vm-orig-html');
            }
        }
    }

    document.querySelectorAll('form').forEach(function (form) {
        var btn = form.querySelector('button[type="submit"][data-loading-text]');
        if (!btn) return;
        if (!btn.getAttribute('data-vm-orig-html')) {
            btn.setAttribute('data-vm-orig-html', btn.innerHTML);
        }
        form.addEventListener('submit', function (e) {
            if (e.defaultPrevented) return;
            if (typeof form.checkValidity === 'function' && !form.checkValidity()) return;
            if (btn.classList.contains('is-loading') || btn.disabled) {
                e.preventDefault();
                return;
            }
            var label = btn.getAttribute('data-loading-text') || 'Đang xử lý…';
            btn.classList.add('is-loading');
            btn.disabled = true;
            btn.setAttribute('aria-busy', 'true');
            btn.innerHTML = '<span class="vm-spinner" aria-hidden="true"></span> <span>' + label + '</span>';
        });
    });

    var orderBtnInit = document.getElementById('vmPlaceOrderBtn');
    if (orderBtnInit && !orderBtnInit.getAttribute('data-vm-orig-html')) {
        orderBtnInit.setAttribute('data-vm-orig-html', orderBtnInit.innerHTML);
    }

    window.addEventListener('pageshow', function () {
        resetSubmitButtons();
    });

    /* ---------- Hiện section nhẹ một lần khi cuộn (an toàn khi không có JS) ---------- */
    var revealEls = document.querySelectorAll('[data-reveal]');
    var reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (revealEls.length > 0 && !reducedMotion && 'IntersectionObserver' in window) {
        var observer = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (!entry.isIntersecting) return;
                entry.target.classList.add('vm-reveal-visible');
                entry.target.classList.remove('vm-reveal-pending');
                observer.unobserve(entry.target);
            });
        }, { threshold: 0.08, rootMargin: '0px 0px -24px 0px' });

        revealEls.forEach(function (el) {
            var rect = el.getBoundingClientRect();
            if (rect.top > window.innerHeight * 0.92) {
                el.classList.add('vm-reveal-pending');
                observer.observe(el);
            }
        });
    }

    /* ---------- Slider banner tự chuyển ---------- */
    var slides = document.querySelectorAll('.vm-slide');
    var dots = document.querySelectorAll('.vm-dot');
    if (slides.length > 1) {
        var current = 0;
        var timer = null;

        function show(index) {
            slides.forEach(function (s, i) { s.classList.toggle('active', i === index); });
            dots.forEach(function (d, i) { d.classList.toggle('active', i === index); });
            current = index;
        }
        function next() { show((current + 1) % slides.length); }

        timer = setInterval(next, 5000);
        dots.forEach(function (d, i) {
            d.addEventListener('click', function () {
                clearInterval(timer);
                show(i);
                timer = setInterval(next, 5000);
            });
        });
        show(0);
    }

    /* ---------- Nút tăng/giảm số lượng ---------- */
    /*
     * SỬA LỖI: trước đây chỉ chặn khi bấm nút −/+, còn người dùng GÕ TAY số âm
     * (hoặc 0, hoặc chữ) vào ô input thì không ai kiểm tra -> gửi lên server
     * số lượng âm. Nay mọi thay đổi của ô input đều được chuẩn hoá về 1..max.
     */
    document.querySelectorAll('.vm-qty').forEach(function (box) {
        var input = box.querySelector('input');
        var minus = box.querySelector('.qty-minus');
        var plus = box.querySelector('.qty-plus');
        if (!input) return;

        function maxOf() {
            var m = parseInt(input.getAttribute('max') || '9999', 10);
            return isNaN(m) || m < 1 ? 9999 : m;
        }

        /* Đọc giá trị hiện tại, luôn trả về số nguyên trong 1..max */
        function readQty() {
            var v = parseInt(input.value, 10);
            if (isNaN(v) || v < 1) v = 1;
            var max = maxOf();
            if (v > max) v = max;
            return v;
        }

        function setQty(v, notify) {
            var max = maxOf();
            if (isNaN(v) || v < 1) v = 1;
            if (v > max) {
                v = max;
                if (notify) vmToast('Chỉ còn ' + max + ' sản phẩm trong kho', 'error');
            }
            input.value = v;
            input.dispatchEvent(new Event('change', { bubbles: true }));
        }

        if (minus) minus.addEventListener('click', function () {
            setQty(readQty() - 1, false);
        });
        if (plus) plus.addEventListener('click', function () {
            setQty(readQty() + 1, true);
        });

        /* Gõ tay: chuẩn hoá ngay khi rời ô và khi gõ */
        input.addEventListener('blur', function () { setQty(readQty(), true); });
        input.addEventListener('change', function () { setQty(readQty(), true); });
        input.addEventListener('input', function () {
            /* Chặn ký tự không phải số (dấu trừ, chữ, ký tự lạ) */
            var cleaned = input.value.replace(/[^0-9]/g, '');
            if (cleaned !== input.value) input.value = cleaned;
        });
        /* Chặn cuộn chuột vô tình làm đổi số lượng */
        input.addEventListener('wheel', function (e) { e.preventDefault(); }, { passive: false });
    });

    /* ---------- Trang chi tiết: đồng bộ ô số lượng với form thêm giỏ ---------- */
    (function () {
        var qtyInput = document.getElementById('detailQty');
        var hidden = document.getElementById('addToCartQty');
        var form = document.getElementById('addToCartForm');
        if (!qtyInput || !hidden) return;

        function sync() {
            var v = parseInt(qtyInput.value, 10);
            if (isNaN(v) || v < 1) v = 1;
            var max = parseInt(qtyInput.getAttribute('max') || '9999', 10);
            if (!isNaN(max) && v > max) v = max;
            qtyInput.value = v;
            hidden.value = v;
        }
        qtyInput.addEventListener('change', sync);
        qtyInput.addEventListener('input', sync);
        if (form) form.addEventListener('submit', sync);
        sync();
    })();

    /* ---------- Thêm nhanh vào giỏ (AJAX) ---------- */
    document.querySelectorAll('[data-quick-add]').forEach(function (btn) {
        btn.addEventListener('click', function (e) {
            e.preventDefault();
            e.stopPropagation();
            if (btn.disabled) return;
            var id = btn.getAttribute('data-quick-add');
            var origHtml = btn.innerHTML;
            btn.disabled = true;
            btn.innerHTML = '<span class="vm-spinner" aria-hidden="true"></span>';

            var body = new URLSearchParams();
            body.append('productId', id);
            body.append('quantity', '1');

            fetch('/cart/quick-add', {
                method: 'POST',
                headers: window.vietmarketCsrfHeaders({ 'Content-Type': 'application/x-www-form-urlencoded' }),
                body: body.toString()
            })
                .then(function (r) { return r.json(); })
                .then(function (data) {
                    vmToast(data.message, data.ok ? 'success' : 'error');
                    if (data.ok) {
                        var badge = document.getElementById('vmCartBadge');
                        if (badge) {
                            badge.textContent = data.count;
                            badge.style.display = 'flex';
                        }
                    }
                })
                .catch(function () { vmToast('Không kết nối được máy chủ', 'error'); })
                .finally(function () {
                    btn.disabled = false;
                    btn.innerHTML = origHtml;
                });
        });
    });

    /* ---------- Yêu thích (AJAX) ---------- */
    var favBtn = document.getElementById('vmFavBtn');
    if (favBtn) {
        favBtn.addEventListener('click', function () {
            if (favBtn.disabled) return;
            var id = favBtn.getAttribute('data-product-id');
            favBtn.disabled = true;
            fetch('/product/' + id + '/favorite', { method: 'POST', headers: window.vietmarketCsrfHeaders() })
                .then(function (r) { return r.json(); })
                .then(function (data) {
                    vmToast(data.message, data.ok ? 'success' : 'error');
                    if (data.ok) {
                        var icon = favBtn.querySelector('.bi');
                        if (icon) {
                            icon.className = data.favorite ? 'bi bi-heart-fill' : 'bi bi-heart';
                        }
                        favBtn.setAttribute('aria-pressed', data.favorite ? 'true' : 'false');
                    }
                })
                .catch(function () { vmToast('Không kết nối được máy chủ', 'error'); })
                .finally(function () { favBtn.disabled = false; });
        });
    }

    /* ---------- Gallery ảnh sản phẩm ---------- */
    var mainImg = document.getElementById('vmMainImage');
    if (mainImg) {
        document.querySelectorAll('.vm-gallery-thumbs img').forEach(function (thumb) {
            thumb.addEventListener('click', function () {
                mainImg.src = thumb.src;
                document.querySelectorAll('.vm-gallery-thumbs img').forEach(function (t) {
                    t.classList.remove('active');
                });
                thumb.classList.add('active');
            });
        });
    }

    /* ---------- Tự ẩn thông báo sau 5 giây ---------- */
    document.querySelectorAll('.vm-alert[data-auto-hide]').forEach(function (el) {
        setTimeout(function () {
            el.style.transition = 'opacity .4s';
            el.style.opacity = '0';
            setTimeout(function () { el.remove(); }, 420);
        }, 5000);
    });

    /* ---------- Xác nhận trước khi xóa ---------- */
    document.querySelectorAll('[data-confirm]').forEach(function (el) {
        el.addEventListener('click', function (e) {
            if (!confirm(el.getAttribute('data-confirm'))) {
                e.preventDefault();
            }
        });
    });
});

/* ---------- Đếm ngược thời gian còn lại (dùng cho khuyến mãi) ---------- */
function vmCountdown(elementId, seconds) {
    var el = document.getElementById(elementId);
    if (!el) return;
    var left = seconds;
    var t = setInterval(function () {
        if (left <= 0) { clearInterval(t); el.textContent = '00:00:00'; return; }
        left--;
        var h = String(Math.floor(left / 3600)).padStart(2, '0');
        var m = String(Math.floor((left % 3600) / 60)).padStart(2, '0');
        var s = String(left % 60).padStart(2, '0');
        el.textContent = h + ':' + m + ':' + s;
    }, 1000);
}

document.querySelectorAll('.vm-category-picker').forEach((picker) => {
    const grid = picker.querySelector('.vm-cat-grid');
    const categories = Array.from(grid.children);
    const toggle = picker.querySelector('.vm-category-toggle');
    let expanded = false;

    const render = () => {
        const columns = Number(getComputedStyle(grid).getPropertyValue('--vm-category-columns'));
        const hasOverflow = categories.length > columns;
        categories.forEach((category, index) => {
            category.hidden = !expanded && index >= columns;
        });
        toggle.hidden = !hasOverflow;
        toggle.setAttribute('aria-expanded', String(expanded && hasOverflow));
        const label = expanded ? 'Thu gọn danh mục' : 'Xem thêm danh mục';
        toggle.setAttribute('aria-label', label);
        toggle.title = label;
    };

    toggle.addEventListener('click', () => {
        expanded = !expanded;
        render();
    });
    window.addEventListener('resize', render);
    render();
});

document.querySelectorAll('.vm-safety-banner').forEach((banner) => {
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)');
    const toggle = banner.querySelector('.vm-safety-toggle');
    const track = banner.querySelector('.vm-safety-track');
    const duplicate = track.firstElementChild.cloneNode(true);
    duplicate.setAttribute('aria-hidden', 'true');
    track.append(duplicate);
    let paused = false;

    const render = () => {
        toggle.hidden = motion.matches;
        banner.classList.toggle('vm-safety-ready', !motion.matches);
        banner.classList.toggle('vm-safety-paused', paused);
        const label = paused ? 'Tiếp tục chữ chạy' : 'Tạm dừng chữ chạy';
        toggle.setAttribute('aria-label', label);
        toggle.title = label;
        toggle.firstElementChild.className = paused ? 'bi bi-play-fill' : 'bi bi-pause-fill';
    };

    toggle.addEventListener('click', () => {
        paused = !paused;
        render();
    });
    motion.addEventListener('change', render);
    render();
});

document.querySelectorAll('.vm-market-ticker').forEach((banner) => {
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)');
    const toggle = banner.querySelector('.vm-market-ticker-toggle');
    const track = banner.querySelector('.vm-market-ticker-track');
    const duplicate = track.firstElementChild.cloneNode(true);
    duplicate.setAttribute('aria-hidden', 'true');
    track.append(duplicate);
    let paused = false;

    const render = () => {
        toggle.hidden = motion.matches;
        banner.classList.toggle('vm-market-ticker-paused', paused);
        const label = paused ? 'Tiếp tục thông báo chạy' : 'Tạm dừng thông báo chạy';
        toggle.setAttribute('aria-label', label);
        toggle.title = label;
        toggle.firstElementChild.className = paused ? 'bi bi-play-fill' : 'bi bi-pause-fill';
    };

    toggle.addEventListener('click', () => {
        paused = !paused;
        render();
    });
    motion.addEventListener('change', render);
    render();
});
