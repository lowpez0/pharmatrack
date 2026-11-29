// ========================================
// SHARED HELPERS
// ========================================
async function getResponseData(response) {
    let result = null;
    try {
        result = await response.json();
    } catch (error) {
        // response had no JSON body
    }
    if (!response.ok) throw new Error((result && result.error) || "The request failed.");
    return result;
}

function formatPeso(amount) {
    return "\u20B1" + Number(amount).toLocaleString("en-US", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

// "2026-11-30" -> "Nov 30, 2026", the same format the table uses
function formatDate(value) {
    const [year, month, day] = value.slice(0, 10).split("-").map(Number);
    return new Date(year, month - 1, day).toLocaleDateString("en-US", {
        month: "short", day: "numeric", year: "numeric"
    });
}

function closeOnBackdrop(dialog) {
    dialog.addEventListener("click", event => {
        if (event.target === dialog) dialog.close();
    });
}

const STATUS_LABELS = { PENDING: "Pending", RECEIVED: "Received", CANCELLED: "Cancelled" };

// ========================================
// PAGINATION HELPER (same as medicines.js)
// ========================================
function createPaginator({ rowsPerPage, getTotal, showPage, prevBtn, nextBtn, numbersEl }) {
    let currentPage = 1;

    function getPageList(totalPages) {
        const shown = new Set([1, totalPages, currentPage - 1, currentPage, currentPage + 1]);
        const pages = [...shown].filter(p => p >= 1 && p <= totalPages).sort((a, b) => a - b);
        const result = [];
        pages.forEach((page, index) => {
            if (index > 0) {
                const gap = page - pages[index - 1];
                if (gap === 2) result.push(page - 1);
                else if (gap > 2) result.push("…");
            }
            result.push(page);
        });
        return result;
    }

    function goTo(page) {
        currentPage = page;
        render();
    }

    function render() {
        const totalPages = Math.max(1, Math.ceil(getTotal() / rowsPerPage));
        currentPage = Math.min(Math.max(currentPage, 1), totalPages);

        const start = (currentPage - 1) * rowsPerPage;
        showPage(start, start + rowsPerPage);

        numbersEl.innerHTML = "";
        getPageList(totalPages).forEach(page => {
            if (page === "…") {
                const gap = document.createElement("span");
                gap.className = "pageEllipsis";
                gap.textContent = "…";
                numbersEl.appendChild(gap);
                return;
            }
            const button = document.createElement("button");
            button.type = "button";
            button.textContent = page;
            if (page === currentPage) button.classList.add("active");
            button.addEventListener("click", () => goTo(page));
            numbersEl.appendChild(button);
        });

        prevBtn.disabled = currentPage === 1;
        nextBtn.disabled = currentPage === totalPages;
    }

    prevBtn.addEventListener("click", () => goTo(currentPage - 1));
    nextBtn.addEventListener("click", () => goTo(currentPage + 1));

    return { render };
}

// ========================================
// ORDERS TABLE + PAGINATION
// ========================================
const ordersTableBody = document.getElementById("ordersTableBody");

const orderPaginator = createPaginator({
    rowsPerPage: 6,
    getTotal: () => ordersTableBody.querySelectorAll(".orderRow").length,
    showPage: (start, end) => {
        ordersTableBody.querySelectorAll(".orderRow").forEach((row, index) => {
            row.style.display = index >= start && index < end ? "" : "none";
        });
    },
    prevBtn: document.getElementById("prevBtn"),
    nextBtn: document.getElementById("nextBtn"),
    numbersEl: document.getElementById("pageNumbers")
});

orderPaginator.render();

// Row click opens the items; the edit icon opens the status dialog
ordersTableBody.addEventListener("click", event => {
    const row = event.target.closest(".orderRow");
    if (!row) return;

    if (event.target.closest(".editStatusBtn")) {
        openStatusDialog(row);
    } else {
        openOrderItems(row);
    }
});

// ========================================
// ORDER ITEMS DIALOG
// ========================================
const orderItemsDialog = document.getElementById("orderItemsDialog");
const orderItemsTableBody = document.getElementById("orderItemsTableBody");
let selectedOrderRow = null;

document.getElementById("closeItemsDialog").addEventListener("click", () => orderItemsDialog.close());
closeOnBackdrop(orderItemsDialog);

async function openOrderItems(row) {
    selectedOrderRow = row;
    document.getElementById("itemsDialogTitle").textContent = row.cells[0].textContent;
    document.getElementById("itemsDialogDetails").textContent =
        `${row.dataset.supplier} | ${STATUS_LABELS[row.dataset.status]}`;
    document.getElementById("itemsDialogTotal").textContent = row.cells[2].textContent;
    orderItemsTableBody.innerHTML = `<tr><td colspan="3">Loading items...</td></tr>`;
    orderItemsDialog.showModal();

    try {
        const response = await fetch(`/orders/${row.dataset.id}/items`);
        const items = await getResponseData(response);
        if (selectedOrderRow !== row) return; // another order was opened meanwhile

        // Add up the items themselves, so this total always matches the list
        const cents = items.reduce((sum, item) => sum + Math.round(Number(item.itemPrice) * 100), 0);
        document.getElementById("itemsDialogTotal").textContent = formatPeso(cents / 100);

        orderItemsTableBody.innerHTML = "";
        if (items.length === 0) {
            orderItemsTableBody.innerHTML = `<tr><td colspan="3">No items found.</td></tr>`;
            return;
        }

        items.forEach(item => {
            const tr = document.createElement("tr");
            [
                item.itemDetails,
                item.itemQuantity,
                formatPeso(item.itemPrice)
            ].forEach((value, index) => {
                const td = document.createElement("td");
                td.textContent = value;
                if (index > 0) td.classList.add("numeric");
                tr.appendChild(td);
            });
            orderItemsTableBody.appendChild(tr);
        });
    } catch (error) {
        console.error("Error loading order items:", error);
        orderItemsTableBody.innerHTML = `<tr><td colspan="3">Failed to load items.</td></tr>`;
    }
}

// ========================================
// UPDATE STATUS DIALOG
// ========================================
const statusDialog = document.getElementById("statusDialog");
const statusForm = document.getElementById("statusForm");
const orderStatusSelect = document.getElementById("orderStatusSelect");
let editingOrderRow = null;

document.getElementById("closeStatusDialog").addEventListener("click", () => statusDialog.close());
document.getElementById("cancelStatus").addEventListener("click", () => statusDialog.close());
closeOnBackdrop(statusDialog);

function openStatusDialog(row) {
    editingOrderRow = row;
    document.getElementById("statusDialogOrder").textContent =
        `${row.cells[0].textContent} | ${row.dataset.supplier}`;
    orderStatusSelect.value = row.dataset.status;
    statusDialog.showModal();
}

function updateOrderRow(row, order) {
    const label = STATUS_LABELS[order.orderStatus];
    row.dataset.status = order.orderStatus;
    row.cells[4].textContent = order.dateReceived ? formatDate(order.dateReceived) : "\u2014";

    const badge = row.cells[5].querySelector(".statusBadge");
    badge.textContent = label;
    badge.className = `statusBadge status${label}`;

    // only pending orders can be edited
    if (order.orderStatus !== "PENDING") {
        const editButton = row.querySelector(".editStatusBtn");
        if (editButton) editButton.remove();
    }
}

statusForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!editingOrderRow) return;

    const submitButton = statusForm.querySelector('button[type="submit"]');

    try {
        submitButton.disabled = true;
        submitButton.textContent = "Updating...";

        const response = await fetch(`/orders/${editingOrderRow.dataset.id}/status`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ status: orderStatusSelect.value })
        });

        const updated = await getResponseData(response);
        updateOrderRow(editingOrderRow, updated);
        statusDialog.close();
        editingOrderRow = null;
        alert("Order status updated successfully!");
    } catch (error) {
        console.error("Error updating status:", error);
        alert(error.message);
    } finally {
        submitButton.disabled = false;
        submitButton.textContent = "Update Status";
    }
});

// ========================================
// ADD ORDER DIALOG
// ========================================
const addOrderDialog = document.getElementById("addOrderDialog");
const addOrderForm = document.getElementById("addOrderForm");
const orderSupplier = document.getElementById("orderSupplier");
const itemRowsEl = document.getElementById("orderItemRows");
const itemTemplate = document.getElementById("orderItemTemplate");
const orderTotalEl = document.getElementById("orderTotal");
const addOrderError = document.getElementById("addOrderError");
const saveOrderBtn = document.getElementById("saveOrderBtn");

document.getElementById("addOrder").addEventListener("click", () => addOrderDialog.showModal());
document.getElementById("closeAddOrderDialog").addEventListener("click", () => addOrderDialog.close());
document.getElementById("cancelAddOrder").addEventListener("click", () => addOrderDialog.close());
// no backdrop-close here, so a stray click doesn't throw away a half-filled order

function showError(message) {
    addOrderError.textContent = message;
    addOrderError.hidden = false;
}

function updateTotal() {
    let cents = 0;
    itemRowsEl.querySelectorAll(".orderItemRow").forEach(row => {
        const price = parseFloat(row.querySelector(".itemPrice").value);
        if (price >= 0) cents += Math.round(price * 100);
    });
    orderTotalEl.textContent = formatPeso(cents / 100);
}

function updateRemoveButtons() {
    const rows = itemRowsEl.querySelectorAll(".orderItemRow");
    rows.forEach(row => {
        row.querySelector(".removeItemBtn").disabled = rows.length === 1;
    });
}

function addItemRow(focus = true) {
    itemRowsEl.appendChild(itemTemplate.content.cloneNode(true));
    updateRemoveButtons();
    if (focus) itemRowsEl.lastElementChild.querySelector(".itemDetails").focus();
}

function resetAddOrderForm() {
    addOrderForm.reset();
    itemRowsEl.innerHTML = "";
    addItemRow(false);
    addOrderError.hidden = true;
    updateTotal();
}

document.getElementById("addItemRowBtn").addEventListener("click", () => addItemRow());

itemRowsEl.addEventListener("click", event => {
    const removeButton = event.target.closest(".removeItemBtn");
    if (!removeButton) return;
    removeButton.closest(".orderItemRow").remove();
    updateRemoveButtons();
    updateTotal();
});

itemRowsEl.addEventListener("input", updateTotal);

// Starts every time with a blank form and one empty item row (also covers Esc / X / Cancel)
addOrderDialog.addEventListener("close", resetAddOrderForm);
resetAddOrderForm();

addOrderForm.addEventListener("submit", async event => {
    event.preventDefault();
    addOrderError.hidden = true;

    const order = {
        supplier: orderSupplier.value.trim(),
        items: [...itemRowsEl.querySelectorAll(".orderItemRow")].map(row => ({
            itemDetails: row.querySelector(".itemDetails").value.trim(),
            itemQuantity: Number(row.querySelector(".itemQuantity").value),
            itemPrice: Number(row.querySelector(".itemPrice").value)
        }))
    };

    try {
        saveOrderBtn.disabled = true;
        saveOrderBtn.textContent = "Saving...";

        const response = await fetch("/orders", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(order)
        });

        await getResponseData(response);
        alert("Order added successfully!");
        window.location.reload(); // newest orders are first, so the new one shows on page 1
    } catch (error) {
        console.error("Error saving order:", error);
        showError(error.message);
    } finally {
        saveOrderBtn.disabled = false;
        saveOrderBtn.textContent = "Save Order";
    }
});