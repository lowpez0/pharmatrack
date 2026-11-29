// Loaded with "defer", so the page is ready when this runs
(() => {
    /* ---------- Name and username ---------- */
    const detailsForm = document.getElementById('detailsForm');
    const editable = detailsForm.querySelectorAll('.editable');
    const saveBtn = document.getElementById('saveBtn');
    const resetBtn = document.getElementById('resetBtn');

    // Save and Cancel only work once something differs from what's stored
    function refreshButtons() {
        const changed = [...editable].some(input => input.value !== input.dataset.saved);
        saveBtn.disabled = !changed;
        resetBtn.disabled = !changed;
    }

    editable.forEach(input => input.addEventListener('input', refreshButtons));

    resetBtn.addEventListener('click', () => {
        editable.forEach(input => input.value = input.dataset.saved);
        detailsForm.querySelector('.alert-error')?.remove();
        refreshButtons();
    });

    refreshButtons();

    /* ---------- Change password dialog ---------- */
    const dialog = document.getElementById('changePassword');
    const passwords = dialog.querySelectorAll('input[type="password"]');
    const showPass = document.getElementById('showPass');

    document.getElementById('changePassShowBtn')
        .addEventListener('click', () => dialog.showModal());

    dialog.querySelectorAll('[data-close]').forEach(button => {
        button.addEventListener('click', () => dialog.close());
    });

    showPass.addEventListener('change', () => {
        passwords.forEach(input => input.type = showPass.checked ? 'text' : 'password');
    });

    // Runs for the X button, Cancel, and the Esc key
    dialog.addEventListener('close', () => {
        passwords.forEach(input => {
            input.value = '';
            input.type = 'password';
        });
        showPass.checked = false;
        dialog.querySelector('.alert-error')?.remove();
    });

    // Reopen the dialog if the server rejected the last attempt
    if (dialog.dataset.open === 'true') {
        dialog.showModal();
    }
})();