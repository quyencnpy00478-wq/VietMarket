(() => {
    const header = document.querySelector('[data-vm-work-url]');
    if (!header) return;

    const badges = Array.from(document.querySelectorAll('[data-vm-count]'));
    let updating = false;

    async function refresh() {
        if (updating || document.hidden) return;
        updating = true;
        try {
            const response = await fetch(header.dataset.vmWorkUrl, {
                headers: { Accept: 'application/json' },
                cache: 'no-store'
            });
            if (!response.ok) return;
            const counts = response.redirected ? {} : await response.json();
            for (const badge of badges) {
                const count = counts[badge.dataset.vmCount] ?? 0;
                if (!Number.isSafeInteger(count) || count < 0) continue;
                badge.hidden = count === 0;
                badge.textContent = count > 99 ? '99+' : String(count);
                badge.title = String(count);
            }
        } catch {
            // Keep the last known counts when a refresh fails.
        } finally {
            updating = false;
        }
    }

    window.setInterval(refresh, 25000);
    window.addEventListener('focus', refresh);
    window.addEventListener('pageshow', event => {
        if (event.persisted) refresh();
    });
    document.addEventListener('visibilitychange', refresh);
})();

