const roleButtons = document.querySelectorAll(".roles button[data-role]");
const roleInput = document.getElementById("roleInput");
const signInForm = document.querySelector(".signInForm");
const loginError = document.getElementById("loginError");

function selectRole(role) {
    roleInput.value = role;
    roleButtons.forEach(button => {
        button.classList.toggle("selected", button.dataset.role === role);
    });
}

roleButtons.forEach(button => {
    button.addEventListener("click", () => selectRole(button.dataset.role));
});

// keeps the chosen role highlighted after a failed login
if (roleInput.value) selectRole(roleInput.value);

signInForm.addEventListener("submit", event => {
    if (!roleInput.value) {
        event.preventDefault();
        loginError.textContent = "Please select a role first.";
        loginError.classList.add("show");
    }
});