(() => {
    const gallery = document.querySelector('[data-product-gallery]');
    if (gallery) {
        const mainImage = gallery.querySelector('[data-gallery-main]');
        const video = gallery.querySelector('[data-gallery-video]');
        const previews = gallery.querySelectorAll('[data-image], [data-video]');

        previews.forEach(preview => {
            preview.addEventListener('click', () => {
                const showVideo = preview.hasAttribute('data-video');
                if (video) {
                    if (!showVideo) video.pause();
                    video.hidden = !showVideo;
                }
                if (!showVideo) mainImage.src = preview.dataset.image;
                mainImage.hidden = showVideo;
                previews.forEach(button => button.setAttribute('aria-pressed', String(button === preview)));
            });
        });
    }

    const variants = document.getElementById('catalog-variant');
    if (!variants) return;

    const price = document.getElementById('catalog-price');
    const oldPrice = document.getElementById('catalog-old-price');
    const discount = document.getElementById('catalog-discount');
    const quantity = document.getElementById('catalog-quantity');
    const stock = document.getElementById('catalog-stock');
    const originalPrice = price.textContent.trim();
    const originalLimit = Number(quantity.max);

    const showSelection = () => {
        const selection = variants.selectedOptions[0];
        const available = selection?.dataset.stock;
        price.textContent = selection?.dataset.price || originalPrice;
        if (oldPrice) oldPrice.hidden = Boolean(available);
        if (discount) discount.hidden = Boolean(available);
        quantity.max = available ? Math.min(Number(available), originalLimit) : originalLimit;
        if (Number(quantity.value) > Number(quantity.max)) quantity.value = quantity.max;
        stock.textContent = available ? available + ' sản phẩm có sẵn' : '';
    };
    variants.addEventListener('change', showSelection);
    window.addEventListener('pageshow', showSelection);
    showSelection();
})();
