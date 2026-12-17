(() => {
    const files = document.querySelector('#imageFiles');
    const urls = document.querySelector('#imageUrls');
    const previews = document.querySelector('#vm-gallery-previews');
    const order = document.querySelector('#imageOrder');
    const error = document.querySelector('#vm-gallery-error');
    let items = urls.value.split(/\r?\n/).map(url => url.trim()).filter(Boolean).map(url => ({url}));

    function control(label, action, disabled) {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'vm-btn vm-btn-sm vm-btn-gray';
        button.textContent = label;
        button.disabled = !!disabled;
        button.addEventListener('click', action);
        return button;
    }

    function move(from, to) {
        const [item] = items.splice(from, 1);
        items.splice(to, 0, item);
        render();
    }

    function render() {
        previews.replaceChildren();
        let saved = 0;
        const selected = new DataTransfer();
        order.value = items.map(item => {
            if (!item.file) return 's' + saved++;
            const token = 'n' + selected.items.length;
            selected.items.add(item.file);
            return token;
        }).join(',');
        files.files = selected.files;
        urls.value = items.filter(item => !item.file).map(item => item.url).join('\n');
        document.querySelector('#vm-gallery-count').textContent = items.length + '/8 ảnh';
        items.forEach((item, index) => {
            const row = document.createElement('li');
            const img = document.createElement('img');
            img.src = item.url;
            img.alt = item.file ? item.file.name : 'Ảnh ' + (index + 1);
            const description = document.createElement('span');
            description.textContent = index === 0 ? 'Ảnh đại diện' : 'Ảnh ' + (index + 1);
            const actions = document.createElement('div');
            actions.append(
                control('Đặt làm ảnh đại diện', () => move(index, 0), index === 0),
                control('Lên', () => move(index, index - 1), index === 0),
                control('Xuống', () => move(index, index + 1), index === items.length - 1),
                control('Xóa ảnh', () => {
                    if (item.file) URL.revokeObjectURL(item.url);
                    items.splice(index, 1);
                    error.textContent = '';
                    render();
                })
            );
            row.append(img, description, actions);
            previews.append(row);
        });
    }

    if (typeof DataTransfer !== 'function') return;

    files.addEventListener('change', () => {
        let total = items.reduce((sum, item) => sum + (item.file?.size || 0), 0);
        const messages = [];
        for (const file of Array.from(files.files)) {
            if (!/\.(jpe?g|png|gif|webp)$/i.test(file.name) || file.size === 0
                || file.size > 10 * 1024 * 1024 || total + file.size > 28 * 1024 * 1024 || items.length >= 8) {
                messages.push(file.name);
                continue;
            }
            if (items.some(item => item.file && item.file.name === file.name && item.file.size === file.size
                    && item.file.lastModified === file.lastModified)) continue;
            items.push({ file, url: URL.createObjectURL(file) });
            total += file.size;
        }
        error.textContent = messages.length ? 'Không thêm được các tệp sau. Kiểm tra định dạng và giới hạn ảnh: ' + messages.join(', ') : '';
        render();
    });
    const urlInput = document.querySelector('[data-gallery-url-input]');
    urlInput.hidden = true;
    urls.addEventListener('change', () => {
        const incoming = urls.value.split(/\r?\n/).map(url => url.trim()).filter(url => url && !items.some(item => item.url === url));
        for (const url of incoming) {
            if (items.length === 8) {
                error.textContent = 'Mỗi sản phẩm có tối đa 8 ảnh.';
                break;
            }
            if (!/^(https?:\/\/|\/images\/|\/uploads\/products\/)/i.test(url)) {
                error.textContent = 'Đường dẫn ảnh không hợp lệ.';
                continue;
            }
            items.push({url});
        }
        render();
    });
    document.querySelector('#vm-gallery-add-url').addEventListener('click', () => {
        urlInput.hidden = false;
        urls.focus();
    });
    document.querySelector('#vm-gallery-editor').hidden = false;
    render();
})();
