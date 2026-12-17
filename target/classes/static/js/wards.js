const wardLists = document.querySelectorAll('select[data-ward-for]');
fetch(document.currentScript.dataset.url)
    .then(response => {
        if (!response.ok) throw new Error('Không tải được danh mục địa chỉ');
        return response.json();
    })
    .then(wards => {
        for (const select of wardLists) {
            const province = document.getElementById(select.dataset.wardFor);
            function refresh() {
                const selected = select.dataset.selected || '';
                delete select.dataset.selected;
                select.replaceChildren(new Option('Chọn phường, xã hoặc đặc khu', ''));
                if (Object.hasOwn(wards, province.value)) {
                    for (const ward of wards[province.value]) {
                        select.add(new Option(ward, ward, false, ward === selected));
                    }
                }
            }
            province.addEventListener('change', refresh);
            refresh();
        }
    })
    .catch(() => {
        for (const select of wardLists) {
            select.options[0].text = 'Không tải được danh mục. Vui lòng tải lại trang.';
        }
    });
