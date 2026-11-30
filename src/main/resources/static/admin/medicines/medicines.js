// ========================================
// PAGINATION HELPER (shared by both tables)
// ========================================
function createPaginator({
    rowsPerPage,
    getTotal,
    showPage,
    prevBtn,
    nextBtn,
    numbersEl,
    container = null,
    hideWhenSinglePage = false
}) {
    let currentPage = 1;

    // Shows first, last, and current +/- 1; "…" fills larger gaps
    function getPageList(totalPages) {
        const shown = new Set([1, totalPages, currentPage - 1, currentPage, currentPage + 1]);
        const pages = [...shown]
            .filter(page => page >= 1 && page <= totalPages)
            .sort((a, b) => a - b);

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

        if (container) {
            container.style.display = hideWhenSinglePage && totalPages <= 1 ? "none" : "";
        }
    }

    prevBtn.addEventListener("click", () => goTo(currentPage - 1));
    nextBtn.addEventListener("click", () => goTo(currentPage + 1));

    return {
        render,
        reset() {
            currentPage = 1;
        }
    };
}

// ========================================
// BATCH DIALOG
// ========================================
const batchDialog = document.getElementById("batchDialog");
const closeDialog = document.getElementById("closeDialog");
const batchTableBody = document.getElementById("batchTableBody");
const batchPagination = document.getElementById("batchPagination");

const BATCH_ROWS_PER_PAGE = 5;

let selectedMedicineRow = null;
let selectedMedicineId = null;
let selectedBatchId = null;
let currentBatches = [];

async function getResponseData(response) {
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "The request failed.");
    return result;
}

// Today as yyyy-mm-dd, the same format as the batch dates
function getTodayString() {
    const today = new Date();
    return [
        today.getFullYear(),
        String(today.getMonth() + 1).padStart(2, "0"),
        String(today.getDate()).padStart(2, "0")
    ].join("-");
}

// Shows "stock / minimum" with a coloured status (same rules as medicines.html)
function setStock(row, stock) {
    const minimum = Number(row.dataset.minStock);
    const [status, label] = stock === 0 ? ["out", "Out of stock"]
        : stock <= minimum ? ["low", "Low stock"]
        : ["ok", "In stock"];

    row.dataset.stock = stock;
    row.querySelector(".stockCount").textContent = `${stock} / ${minimum}`;

    const badge = row.querySelector(".stockBadge");
    badge.className = `stockBadge ${status}`;
    badge.textContent = label;
}

// Draws only the batches for the current page
function renderBatchRows(start, end) {
    batchTableBody.innerHTML = "";

    if (currentBatches.length === 0) {
        batchTableBody.innerHTML = `<tr><td colspan="7">No batches found.</td></tr>`;
        return;
    }

    currentBatches.slice(start, end).forEach(batch => {
        const row = document.createElement("tr");
        [
            batch.batchNumber,
            batch.quantityReceived,
            batch.quantityRemaining,
            batch.supplier,
            batch.expiryDate,
            batch.dateReceived
        ].forEach(value => {
            const cell = document.createElement("td");
            cell.textContent = value;
            row.appendChild(cell);
        });

        // Expired batches aren't counted in the stock, so mark them
        if (batch.expiryDate < getTodayString()) {
            const badge = document.createElement("span");
            badge.className = "expiredBadge";
            badge.textContent = "Expired";
            row.cells[4].append(" ", badge);
        }

        const actionsCell = document.createElement("td");
        const editButton = document.createElement("button");
        editButton.type = "button";
        editButton.textContent = "Edit";
        editButton.classList.add("editBatchBtn");
        editButton.dataset.batchId = batch.batchId;

        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.textContent = "Delete";
        deleteButton.classList.add("deleteBatchBtn");
        deleteButton.dataset.batchId = batch.batchId;

        actionsCell.append(editButton, deleteButton);
        row.appendChild(actionsCell);
        batchTableBody.appendChild(row);
    });
}

const batchPaginator = createPaginator({
    rowsPerPage: BATCH_ROWS_PER_PAGE,
    getTotal: () => currentBatches.length,
    showPage: renderBatchRows,
    prevBtn: document.getElementById("batchPrevBtn"),
    nextBtn: document.getElementById("batchNextBtn"),
    numbersEl: document.getElementById("batchPageNumbers"),
    container: batchPagination,
    hideWhenSinglePage: true
});

async function loadBatches() {
    if (!selectedMedicineId) return;
    batchTableBody.innerHTML = `<tr><td colspan="7">Loading batches...</td></tr>`;
    batchPagination.style.display = "none";

    try {
        const response = await fetch(`/medicines/${selectedMedicineId}/batches`);
        currentBatches = await getResponseData(response);
        batchPaginator.render();

        const todayString = getTodayString();

        const totalStock = currentBatches
            .filter(batch => batch.quantityRemaining > 0 && batch.expiryDate >= todayString)
            .reduce((total, batch) => total + batch.quantityRemaining, 0);

        setStock(selectedMedicineRow, totalStock);
    } catch (error) {
        console.error("Error loading batches:", error);
        currentBatches = [];
        batchTableBody.innerHTML = `<tr><td colspan="7">Failed to load batches.</td></tr>`;
        batchPagination.style.display = "none";
    }
}

closeDialog.addEventListener("click", () => batchDialog.close());

document.querySelectorAll(".medicineRow").forEach(row => {
    row.addEventListener("click", async event => {
        if (event.target.closest("button")) return;
        selectedMedicineRow = row;
        selectedMedicineId = row.dataset.id;

        document.getElementById("dialogMedicineName").textContent = row.dataset.name;
        document.getElementById("dialogMedicineDetails").textContent = `${row.dataset.brand} | ${row.dataset.dosage} | ${row.dataset.category}`;

        batchPaginator.reset(); // always start at page 1 for a newly opened medicine
        batchDialog.showModal();
        await loadBatches();
    });
});

batchDialog.addEventListener("click", event => {
    if (event.target === batchDialog) batchDialog.close();
});

// ========================================
// ADD BATCH DIALOG
// ========================================
const addBatchDialog = document.getElementById("addBatchDialog");
const addBatchForm = document.getElementById("addBatchForm");
const addBatchBtn = document.getElementById("addBatchBtn");
const closeAddBatchDialog = document.getElementById("closeAddBatchDialog");
const cancelAddBatch = document.getElementById("cancelAddBatch");

addBatchBtn.addEventListener("click", () => {
    if (!selectedMedicineId) return;
    document.getElementById("addBatchMedicineName").textContent = selectedMedicineRow.dataset.name;
    batchDialog.close();
    addBatchDialog.showModal();
});

closeAddBatchDialog.addEventListener("click", () => addBatchDialog.close());
cancelAddBatch.addEventListener("click", () => addBatchDialog.close());
addBatchDialog.addEventListener("click", event => {
    if (event.target === addBatchDialog) addBatchDialog.close();
});

// ========================================
// EDIT BATCH DIALOG
// ========================================
const editBatchDialog = document.getElementById("editBatchDialog");
const editBatchForm = document.getElementById("editBatchForm");
const closeEditBatchDialog = document.getElementById("closeEditBatchDialog");
const cancelEditBatch = document.getElementById("cancelEditBatch");

function openEditBatchDialog(batch) {
    selectedBatchId = batch.batchId;
    document.getElementById("editBatchMedicineName").textContent = selectedMedicineRow.dataset.name;
    document.getElementById("editBatchNumber").value = batch.batchNumber;
    document.getElementById("editQuantityReceived").value = batch.quantityReceived;
    document.getElementById("editSupplier").value = batch.supplier;
    document.getElementById("editExpiryDate").value = batch.expiryDate;
    document.getElementById("editDateReceived").value = batch.dateReceived;
    batchDialog.close();
    editBatchDialog.showModal();
}

closeEditBatchDialog.addEventListener("click", () => editBatchDialog.close());
cancelEditBatch.addEventListener("click", () => editBatchDialog.close());
editBatchDialog.addEventListener("click", event => {
    if (event.target === editBatchDialog) editBatchDialog.close();
});

// ========================================
// EDIT AND DELETE BATCH ACTIONS
// ========================================
batchTableBody.addEventListener("click", async event => {
    const editButton = event.target.closest(".editBatchBtn");
    const deleteButton = event.target.closest(".deleteBatchBtn");
    if (!editButton && !deleteButton) return;

    const batchId = (editButton || deleteButton).dataset.batchId;

    if (editButton) {
        // The full list is already loaded, so no extra request is needed
        const batch = currentBatches.find(item => String(item.batchId) === String(batchId));
        if (!batch) {
            alert("Batch not found.");
            return;
        }
        openEditBatchDialog(batch);
        return;
    }

    if (deleteButton) {
        if (!confirm("Are you sure you want to delete this batch?")) return;
        try {
            const response = await fetch(`/medicines/${selectedMedicineId}/batches/${batchId}`, { method: "DELETE" });
            await getResponseData(response);
            alert("Batch deleted successfully!");
            await loadBatches();
        } catch (error) {
            console.error("Error deleting batch:", error);
            alert(error.message);
        }
    }
});

// ========================================
// SAVE UPDATED BATCH
// ========================================
editBatchForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!selectedMedicineId || !selectedBatchId) {
        alert("No batch selected.");
        return;
    }

    const formData = new FormData(editBatchForm);
    const batch = {
        batchNumber: formData.get("batchNumber"),
        quantityReceived: Number(formData.get("quantityReceived")),
        supplier: formData.get("supplier"),
        expiryDate: formData.get("expiryDate"),
        dateReceived: formData.get("dateReceived")
    };

    const updateButton = editBatchForm.querySelector('button[type="submit"]');

    try {
        updateButton.disabled = true;
        updateButton.textContent = "Updating...";

        const response = await fetch(`/medicines/${selectedMedicineId}/batches/${selectedBatchId}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(batch)
        });

        await getResponseData(response);
        alert("Batch updated successfully!");
        editBatchForm.reset();
        editBatchDialog.close();
        selectedBatchId = null;
        batchDialog.showModal();
        await loadBatches();
    } catch (error) {
        console.error("Error updating batch:", error);
        alert(error.message);
    } finally {
        updateButton.disabled = false;
        updateButton.textContent = "Update Batch";
    }
});

// ========================================
// ADD MEDICINE DIALOG
// ========================================
const addMedicineDialog = document.getElementById("addMedicineDialog");
const addMedicineBtn = document.getElementById("addMedicineBtn");
const closeMedicineDialog = document.getElementById("closeMedicineDialog");
const cancelMedicineBtn = document.getElementById("cancelMedicineBtn");

if (addMedicineDialog && addMedicineBtn) {
    addMedicineBtn.addEventListener("click", () => addMedicineDialog.showModal());

    closeMedicineDialog.addEventListener("click", () => addMedicineDialog.close());
    cancelMedicineBtn.addEventListener("click", () => addMedicineDialog.close());

    addMedicineDialog.addEventListener("click", event => {
        if (event.target === addMedicineDialog) addMedicineDialog.close();
    });
}

// ========================================
// SAVE NEW BATCH
// ========================================
addBatchForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!selectedMedicineId) {
        alert("Please select a medicine first.");
        return;
    }

    const saveBatchBtn = document.getElementById("saveBatchBtn");
    const formData = new FormData(addBatchForm);
    const batch = {
        batchNumber: formData.get("batchNumber"),
        quantityReceived: Number(formData.get("quantityReceived")),
        supplier: formData.get("supplier"),
        expiryDate: formData.get("expiryDate"),
        dateReceived: formData.get("dateReceived")
    };

    try {
        saveBatchBtn.disabled = true;
        saveBatchBtn.textContent = "Saving...";

        const response = await fetch(`/medicines/${selectedMedicineId}/batches`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(batch)
        });

        await getResponseData(response);
        alert("New stock added successfully!");
        addBatchForm.reset();
        addBatchDialog.close();
        batchDialog.showModal();
        await loadBatches();
    } catch (error) {
        console.error("Error saving batch:", error);
        alert(error.message);
    } finally {
        saveBatchBtn.disabled = false;
        saveBatchBtn.textContent = "Save Batch";
    }
});

// ========================================
// MEDICINE TABLE PAGINATION
// ========================================
const medicineTableBody = document.querySelector("#medicineTable tbody");

const medicinePaginator = createPaginator({
    rowsPerPage: 9,
    getTotal: () => medicineTableBody.querySelectorAll(".medicineRow").length,
    showPage: (start, end) => {
        const rows = medicineTableBody.querySelectorAll(".medicineRow");
        rows.forEach((row, index) => {
            row.style.display = index >= start && index < end ? "" : "none";
        });
        document.getElementById("medicineCount").textContent = rows.length;
        document.getElementById("emptyRow").hidden = rows.length > 0;
    },
    prevBtn: document.getElementById("prevBtn"),
    nextBtn: document.getElementById("nextBtn"),
    numbersEl: document.getElementById("pageNumbers")
});

medicinePaginator.render();

// ========================================
// DUPLICATE MEDICINE ERROR
// ========================================
const hasMedicineError = document.querySelector("#addMedicineForm .errorMessage");
if (hasMedicineError) {
    addMedicineDialog.showModal();
}

// ========================================
// EDIT AND DELETE MEDICINE
// ========================================
const editMedicineDialog = document.getElementById("editMedicineDialog");
const editMedicineForm = document.getElementById("editMedicineForm");
const closeEditMedicineDialog = document.getElementById("closeEditMedicineDialog");
const cancelEditMedicine = document.getElementById("cancelEditMedicine");

let editingMedicineRow = null;

closeEditMedicineDialog.addEventListener("click", () => editMedicineDialog.close());
cancelEditMedicine.addEventListener("click", () => editMedicineDialog.close());
editMedicineDialog.addEventListener("click", event => {
    if (event.target === editMedicineDialog) editMedicineDialog.close();
});

function openEditMedicineDialog(row) {
    editingMedicineRow = row;
    document.getElementById("editGenericMedicineName").value = row.dataset.name;
    document.getElementById("editMedicineBrand").value = row.dataset.brand;
    document.getElementById("editDosageForm").value = row.dataset.dosageForm;
    document.getElementById("editStrength").value = row.dataset.dosage;
    document.getElementById("editCategory").value = row.dataset.category;
    document.getElementById("editSellingPrice").value = row.dataset.price;
    document.getElementById("editMinStockLevel").value = row.dataset.minStock;
    editMedicineDialog.showModal();
}

function updateMedicineRow(row, medicine) {
    row.dataset.name = medicine.genericMedicineName;
    row.dataset.brand = medicine.medicineBrand;
    row.dataset.dosageForm = medicine.dosageForm;
    row.dataset.dosage = medicine.strength;
    row.dataset.category = medicine.category;
    row.dataset.price = medicine.sellingPrice;
    row.dataset.minStock = medicine.minStockLevel;

    row.cells[0].textContent = medicine.genericMedicineName;
    row.cells[1].textContent = medicine.medicineBrand;
    row.cells[2].textContent = medicine.strength;
    row.cells[3].querySelector(".categoryBadge").textContent = medicine.category;
    row.cells[4].textContent = "\u20B1" + Number(medicine.sellingPrice).toFixed(2);
    setStock(row, Number(row.dataset.stock));
}

// Edit and delete buttons (event delegation on the table body)
medicineTableBody.addEventListener("click", async event => {
    const editButton = event.target.closest(".editMedicineBtn");
    const deleteButton = event.target.closest(".deleteMedicineBtn");
    if (!editButton && !deleteButton) return;

    const row = (editButton || deleteButton).closest(".medicineRow");

    if (editButton) {
        openEditMedicineDialog(row);
        return;
    }

    const label = `${row.dataset.name} (${row.dataset.brand}, ${row.dataset.dosage})`;
    if (!confirm(`Delete ${label}? This cannot be undone.`)) return;

    try {
        const response = await fetch(`/medicines/${row.dataset.id}`, { method: "DELETE" });
        await getResponseData(response);
        row.remove();
        medicinePaginator.render(); // stays on the current page, steps back if it became empty
        alert("Medicine deleted successfully!");
    } catch (error) {
        console.error("Error deleting medicine:", error);
        alert(error.message);
    }
});

// Save edited medicine
editMedicineForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!editingMedicineRow) return;

    const formData = new FormData(editMedicineForm);
    const medicine = {
        genericMedicineName: formData.get("genericMedicineName"),
        medicineBrand: formData.get("medicineBrand"),
        dosageForm: formData.get("dosageForm"),
        strength: formData.get("strength"),
        category: formData.get("category"),
        sellingPrice: Number(formData.get("sellingPrice")),
        minStockLevel: Number(formData.get("minStockLevel"))
    };

    const updateButton = editMedicineForm.querySelector('button[type="submit"]');

    try {
        updateButton.disabled = true;
        updateButton.textContent = "Updating...";

        const response = await fetch(`/medicines/${editingMedicineRow.dataset.id}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(medicine)
        });

        const updated = await getResponseData(response);
        updateMedicineRow(editingMedicineRow, updated);
        editMedicineDialog.close();
        editingMedicineRow = null;
        alert("Medicine updated successfully!");
    } catch (error) {
        console.error("Error updating medicine:", error);
        alert(error.message);
    } finally {
        updateButton.disabled = false;
        updateButton.textContent = "Update Medicine";
    }
});