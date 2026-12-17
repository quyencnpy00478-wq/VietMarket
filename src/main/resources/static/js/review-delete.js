(() => {
    const dialog = document.querySelector('#vmReviewDeleteDialog');
    let pendingForm;

    document.querySelectorAll('[data-review-delete-open]').forEach(button => {
        button.addEventListener('click', () => {
            pendingForm = button.form;
            dialog.returnValue = 'cancel';
            dialog.showModal();
        });
    });
    dialog.addEventListener('close', () => {
        if (dialog.returnValue === 'delete') pendingForm.requestSubmit();
        pendingForm = null;
    });
})();
