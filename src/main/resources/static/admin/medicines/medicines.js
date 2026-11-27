
// ========================================
// BATCH DIALOG
// ========================================

const batchDialog = document.getElementById("batchDialog");
const closeDialog = document.getElementById("closeDialog");

let selectedMedicineRow = null;
let selectedMedicineId = null;

// Close batch dialog
closeDialog.addEventListener("click", () => {
    batchDialog.close();
});

// Open batch dialog when clicking a medicine row
document.querySelectorAll(".medicineRow").forEach(row => {
    row.addEventListener("click", (event) => {

        // Prevent opening dialog when clicking an action button
        if (event.target.closest("button")) return;

        selectedMedicineRow = row;

        const medicineName = row.dataset.name;
        const brand = row.dataset.brand;
        const dosage = row.dataset.dosage;
        const category = row.dataset.category;

        document.getElementById("dialogMedicineName").textContent =
            medicineName;

        document.getElementById("dialogMedicineDetails").textContent =
            `${brand} | ${dosage} | ${category}`;

        batchDialog.showModal();
    });
});

// Close batch dialog when clicking outside
batchDialog.addEventListener("click", event => {
    if (event.target === batchDialog) {
        batchDialog.close();
    }
});


// ========================================
// ADD BATCH DIALOG
// ========================================

const addBatchDialog = document.getElementById("addBatchDialog");
const addBatchForm = document.getElementById("addBatchForm");

const addBatchBtn = document.getElementById("addBatchBtn");
const closeAddBatchDialog = document.getElementById("closeAddBatchDialog");
const cancelAddBatch = document.getElementById("cancelAddBatch");

// Open Add Batch dialog
addBatchBtn.addEventListener("click", () => {

    if (!selectedMedicineRow) return;

    selectedMedicineId = selectedMedicineRow.dataset.id;

    document.getElementById("addBatchMedicineName").textContent =
        selectedMedicineRow.dataset.name;

    batchDialog.close();
    addBatchDialog.showModal();
});

// Close Add Batch dialog
closeAddBatchDialog.addEventListener("click", () => {
    addBatchDialog.close();
});

cancelAddBatch.addEventListener("click", () => {
    addBatchDialog.close();
});

// Close Add Batch dialog when clicking outside
addBatchDialog.addEventListener("click", event => {
    if (event.target === addBatchDialog) {
        addBatchDialog.close();
    }
});


// ========================================
// ADD MEDICINE DIALOG
// ========================================

const addMedicineDialog = document.getElementById("addMedicineDialog");
const addMedicineBtn = document.getElementById("addMedicineBtn");

const closeMedicineDialog = document.getElementById("closeMedicineDialog");
const cancelMedicineBtn = document.getElementById("cancelMedicineBtn");

const addMedicineForm = document.getElementById("addMedicineForm");

// Open dialog
addMedicineBtn.addEventListener("click", () => {
    addMedicineDialog.showModal();
});

// Close dialog
closeMedicineDialog.addEventListener("click", () => {
    addMedicineDialog.close();
});

cancelMedicineBtn.addEventListener("click", () => {
    addMedicineDialog.close();
});

// Close when clicking outside
addMedicineDialog.addEventListener("click", event => {
    if (event.target === addMedicineDialog) {
        addMedicineDialog.close();
    }
});

// ========================================
// SAVE NEW BATCH
// ========================================

addBatchForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    if (!selectedMedicineId) {
        alert("Please select a medicine first.");
        return;
    }

    const formData = new FormData(addBatchForm);

    const batch = {
        batchNumber: formData.get("batchNumber"),
        quantityReceived: Number(formData.get("quantityReceived")),
        supplier: formData.get("supplier"),
        expiryDate: formData.get("expiryDate"),
        dateReceived: formData.get("dateReceived")
    };

    try {
        const response = await fetch(
            `/admin/medicines/${selectedMedicineId}/batches`,
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(batch)
            }
        );

        if (!response.ok) {
            throw new Error("Failed to save batch.");
        }

        alert("Batch added successfully!");

        addBatchForm.reset();
        addBatchDialog.close();

        // Reload page to update medicine stock
        location.reload();

    } catch (error) {
        console.error("Error saving batch:", error);
        alert(error.message);
    }
});


// ========================================
// MEDICINE TABLE PAGINATION
// ========================================

const rowsPerPage = 10;
let currentPage = 1;

const medicineTableBody = document.querySelector(
    "#medicineTable tbody"
);

const pageNumbers = document.getElementById("pageNumbers");
const prevBtn = document.getElementById("prevBtn");
const nextBtn = document.getElementById("nextBtn");

function displayMedicines() {

    const rows = Array.from(
        medicineTableBody.querySelectorAll(".medicineRow")
    );

    const totalPages = Math.ceil(rows.length / rowsPerPage);

    // Keep current page within valid range
    currentPage = Math.max(
        1,
        Math.min(currentPage, totalPages || 1)
    );

    const start = (currentPage - 1) * rowsPerPage;
    const end = start + rowsPerPage;

    // Show only medicines belonging to the current page
    rows.forEach((row, index) => {
        row.style.display =
            index >= start && index < end ? "" : "none";
    });

    updatePageButtons(totalPages);
}


// Generate numbered page buttons
function updatePageButtons(totalPages) {

    pageNumbers.innerHTML = "";

    for (let page = 1; page <= totalPages; page++) {

        const button = document.createElement("button");

        button.type = "button";
        button.textContent = page;

        if (page === currentPage) {
            button.classList.add("active");
        }

        button.addEventListener("click", () => {
            currentPage = page;
            displayMedicines();
        });

        pageNumbers.appendChild(button);
    }

    prevBtn.disabled = currentPage === 1;
    nextBtn.disabled = currentPage === totalPages || totalPages === 0;
}


// Previous page
prevBtn.addEventListener("click", () => {

    if (currentPage > 1) {
        currentPage--;
        displayMedicines();
    }

});


// Next page
nextBtn.addEventListener("click", () => {

    const totalRows = medicineTableBody.querySelectorAll(
        ".medicineRow"
    ).length;

    const totalPages = Math.ceil(totalRows / rowsPerPage);

    if (currentPage < totalPages) {
        currentPage++;
        displayMedicines();
    }

});

// Initial pagination
displayMedicines();


//error msg if duplicate medicine
const hasMedicineError =
    document.querySelector("#addMedicineForm .errorMessage");

if (hasMedicineError) {
    addMedicineDialog.showModal();
}


