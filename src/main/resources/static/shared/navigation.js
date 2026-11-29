document.addEventListener("DOMContentLoaded", () => {
    const currentPath = window.location.pathname;

    document.querySelectorAll("#navcontainer a").forEach(link => {
        if (link.getAttribute("href") === currentPath) {
            link.classList.add("currentTab");
        } else {
            link.classList.remove("currentTab");
        }
    });
});