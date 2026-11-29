// ========================================
// BATCH DIALOG
// ========================================
const batchDialog = document.getElementById("batchDialog");
const closeDialog = document.getElementById("closeDialog");
const batchTableBody = document.getElementById("batchTableBody");

let selectedMedicineRow = null;
let selectedMedicineId = null;
let selectedBatchId = null;

async function getResponseData(response) {
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "The request failed.");
    return result;
}

async function loadBatches() {
    if (!selectedMedicineId) return;
    batchTableBody.innerHTML = `<tr><td colspan="7">Loading batches...</td></tr>`;

    try {
        const response = await fetch(`/admin/medicines/${selectedMedicineId}/batches`);
        const batches = await getResponseData(response);
        batchTableBody.innerHTML = "";

        if (batches.length === 0) {
            batchTableBody.innerHTML = `<tr><td colspan="7">No batches found.</td></tr>`;
        } else {
            batches.forEach(batch => {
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

        const today = new Date();
        const todayString = [
            today.getFullYear(),
            String(today.getMonth() + 1).padStart(2, "0"),
            String(today.getDate()).padStart(2, "0")
        ].join("-");

        const totalStock = batches
            .filter(batch => batch.quantityRemaining > 0 && batch.expiryDate >= todayString)
            .reduce((total, batch) => total + batch.quantityRemaining, 0);

        selectedMedicineRow.cells[5].textContent = `${totalStock} / ${selectedMedicineRow.dataset.minStock}`;
    } catch (error) {
        console.error("Error loading batches:", error);
        batchTableBody.innerHTML = `<tr><td colspan="7">Failed to load batches.</td></tr>`;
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
        try {
            const response = await fetch(`/admin/medicines/${selectedMedicineId}/batches`);
            const batches = await getResponseData(response);
            const batch = batches.find(item => String(item.batchId) === String(batchId));
            if (!batch) throw new Error("Batch not found.");
            openEditBatchDialog(batch);
        } catch (error) {
            console.error("Error retrieving batch:", error);
            alert(error.message);
        }
        return;
    }

    if (deleteButton) {
        if (!confirm("Are you sure you want to delete this batch?")) return;
        try {
            const response = await fetch(`/admin/medicines/${selectedMedicineId}/batches/${batchId}`, { method: "DELETE" });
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

        const response = await fetch(`/admin/medicines/${selectedMedicineId}/batches/${selectedBatchId}`, {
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

addMedicineBtn.addEventListener("click", () => addMedicineDialog.showModal());
closeMedicineDialog.addEventListener("click", () => addMedicineDialog.close());
cancelMedicineBtn.addEventListener("click", () => addMedicineDialog.close());
addMedicineDialog.addEventListener("click", event => {
    if (event.target === addMedicineDialog) addMedicineDialog.close();
});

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

        const response = await fetch(`/admin/medicines/${selectedMedicineId}/batches`, {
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
const rowsPerPage = 10;
let currentPage = 1;

const medicineTableBody = document.querySelector("#medicineTable tbody");
const pageNumbers = document.getElementById("pageNumbers");
const prevBtn = document.getElementById("prevBtn");
const nextBtn = document.getElementById("nextBtn");

function displayMedicines() {
    const rows = Array.from(medicineTableBody.querySelectorAll(".medicineRow"));
    const totalPages = Math.ceil(rows.length / rowsPerPage);
    currentPage = Math.max(1, Math.min(currentPage, totalPages || 1));

    const start = (currentPage - 1) * rowsPerPage;
    const end = start + rowsPerPage;

    rows.forEach((row, index) => {
        row.style.display = index >= start && index < end ? "" : "none";
    });

    updatePageButtons(totalPages);
}

function updatePageButtons(totalPages) {
    pageNumbers.innerHTML = "";

    for (let page = 1; page <= totalPages; page++) {
        const button = document.createElement("button");
        button.type = "button";
        button.textContent = page;
        if (page === currentPage) button.classList.add("active");
        button.addEventListener("click", () => {
            currentPage = page;
            displayMedicines();
        });
        pageNumbers.appendChild(button);
    }

    prevBtn.disabled = currentPage === 1;
    nextBtn.disabled = currentPage === totalPages || totalPages === 0;
}

prevBtn.addEventListener("click", () => {
    if (currentPage > 1) {
        currentPage--;
        displayMedicines();
    }
});

nextBtn.addEventListener("click", () => {
    const totalRows = medicineTableBody.querySelectorAll(".medicineRow").length;
    const totalPages = Math.ceil(totalRows / rowsPerPage);
    if (currentPage < totalPages) {
        currentPage++;
        displayMedicines();
    }
});

displayMedicines();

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

    const currentStock = row.cells[5].textContent.split("/")[0].trim();

    row.cells[0].textContent = medicine.genericMedicineName;
    row.cells[1].textContent = medicine.medicineBrand;
    row.cells[2].textContent = medicine.strength;
    row.cells[3].textContent = medicine.category;
    row.cells[4].textContent = "\u20B1" + Number(medicine.sellingPrice).toFixed(2);
    row.cells[5].textContent = `${currentStock} / ${medicine.minStockLevel}`;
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
        const response = await fetch(`/admin/medicines/${row.dataset.id}`, { method: "DELETE" });
        await getResponseData(response);
        row.remove();
        displayMedicines(); // re-run pagination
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

        const response = await fetch(`/admin/medicines/${editingMedicineRow.dataset.id}`, {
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

