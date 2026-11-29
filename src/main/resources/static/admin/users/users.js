// Wrapped in a function so these names can't clash with navigation.js
(() => {
    const dialog = document.getElementById('addUserDialog');
    const form = document.getElementById('addUserForm');
    const password = document.getElementById('password');
    const toggle = document.getElementById('togglePassword');

    function showPassword(visible) {
        password.type = visible ? 'text' : 'password';
        toggle.setAttribute('aria-pressed', String(visible));
        toggle.setAttribute('aria-label', visible ? 'Hide password' : 'Show password');
        toggle.querySelector('i').className = visible ? 'fas fa-eye-slash' : 'fas fa-eye';
    }

    document.getElementById('addAcc').addEventListener('click', () => dialog.showModal());

    dialog.querySelectorAll('[data-close]').forEach(button => {
        button.addEventListener('click', () => dialog.close());
    });

    toggle.addEventListener('click', () => showPassword(password.type === 'password'));

    // Runs for the X button, Cancel, and the Esc key
    dialog.addEventListener('close', () => {
        // form.reset() would bring back the values of a rejected submission, so clear them.
        // Hidden inputs are skipped to keep Spring's CSRF token.
        form.querySelectorAll('input:not([type="hidden"]), select')
            .forEach(field => field.value = '');
        showPassword(false);
        dialog.querySelector('.alert-error')?.remove();
    });

    // Reopen the dialog if the server rejected the last submission
    if (dialog.dataset.open === 'true') {
        dialog.showModal();
    }
})();