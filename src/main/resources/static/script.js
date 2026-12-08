// The page and the API are served by the same Spring Boot application,
// so relative paths are enough.
const EXPENSES_URL = "/api/expenses";
const CATEGORIES_URL = "/api/categories";
const CONNECTION_ERROR = "Cannot connect to the server. Check that the backend is running.";

const message = document.getElementById("message");

const expenseForm = document.getElementById("expense-form");
const formHeading = document.getElementById("form-heading");
const descriptionInput = document.getElementById("description");
const amountInput = document.getElementById("amount");
const dateInput = document.getElementById("date");
const categorySelect = document.getElementById("category");
const saveButton = document.getElementById("save-button");
const cancelButton = document.getElementById("cancel-button");

const categoryForm = document.getElementById("category-form");
const categoryNameInput = document.getElementById("category-name");
const categoriesEmpty = document.getElementById("categories-empty");
const categoryList = document.getElementById("category-list");

const totalAmount = document.getElementById("total-amount");
const expenseCount = document.getElementById("expense-count");
const chartEmpty = document.getElementById("chart-empty");
const chart = document.getElementById("chart");

const expensesEmpty = document.getElementById("expenses-empty");
const expenseTable = document.getElementById("expense-table");
const expenseRows = document.getElementById("expense-rows");

// Id of the expense that is being edited. null means that the form adds a new expense.
let editingId = null;

// ---------- Helpers ----------

function showMessage(text, isError) {
    message.textContent = text;
    message.className = isError ? "error" : "success";
}

// 2500 -> "2,500.00 ₸"
function formatAmount(amount) {
    return Number(amount).toLocaleString("en-US", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    }) + " ₸";
}

// Today's date in the format of <input type="date">, for example 2026-12-01
function today() {
    const now = new Date();
    const month = String(now.getMonth() + 1).padStart(2, "0");
    const day = String(now.getDate()).padStart(2, "0");
    return now.getFullYear() + "-" + month + "-" + day;
}

// textContent inserts the value as plain text, so HTML typed by a user is never executed
function addCell(row, text) {
    const cell = document.createElement("td");
    cell.textContent = text;
    row.append(cell);
    return cell;
}

// Reads the error text from a failed response (400, 404, 409, 500...)
async function getErrorText(response) {
    try {
        const data = await response.json();
        if (data.message) {
            return data.message + " (status " + response.status + ")";
        }
    } catch (error) {
        // The response has no JSON body
    }
    return "The request failed with status " + response.status + ".";
}

// Sends a request to the API. Returns the response, or null if the request failed.
// fetch does not throw an error for 400, 404 or 500, so response.ok is checked.
// fetch throws an error only when the server cannot be reached.
async function sendRequest(url, options) {
    try {
        const response = await fetch(url, options);
        if (!response.ok) {
            showMessage(await getErrorText(response), true);
            return null;
        }
        return response;
    } catch (error) {
        showMessage(CONNECTION_ERROR, true);
        return null;
    }
}

// ---------- Categories ----------

// GET /api/categories
async function loadCategories() {
    const response = await sendRequest(CATEGORIES_URL);
    if (response === null) {
        return;
    }
    showCategories(await response.json());
}

// Fills the select in the expense form and the list of categories
function showCategories(categories) {
    const selectedBefore = categorySelect.value;

    categorySelect.textContent = "";
    categoryList.textContent = "";
    categoriesEmpty.hidden = categories.length > 0;

    // The first option is only a hint
    const hint = document.createElement("option");
    hint.value = "";
    hint.textContent = "Choose a category";
    categorySelect.append(hint);

    for (const category of categories) {
        const option = document.createElement("option");
        option.value = category.id;
        option.textContent = category.name;
        categorySelect.append(option);

        categoryList.append(createCategoryItem(category));
    }

    // Keep the category that was chosen in the form before the list was rebuilt
    categorySelect.value = selectedBefore;
    if (categorySelect.selectedIndex === -1) {
        categorySelect.value = "";
    }
}

// Creates a small button with a click handler
function createButton(text, className, label, onClick) {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = text;
    button.className = className;
    button.setAttribute("aria-label", label);
    button.addEventListener("click", onClick);
    return button;
}

// One row of the category list: the name and the "Rename" and "Delete" buttons
function createCategoryItem(category) {
    const item = document.createElement("li");

    const name = document.createElement("span");
    name.textContent = category.name;

    const renameButton = createButton("Rename", "secondary small", "Rename category " + category.name,
        function () {
            startRenaming(item, category);
        });
    const deleteButton = createButton("Delete", "danger small", "Delete category " + category.name,
        function () {
            deleteCategory(category);
        });

    const actions = document.createElement("div");
    actions.className = "category-actions";
    actions.append(renameButton, deleteButton);

    item.append(name, actions);
    return item;
}

// Replaces the row with a text field for the new name and the "Save" and "Cancel" buttons
function startRenaming(item, category) {
    const nameInput = document.createElement("input");
    nameInput.type = "text";
    nameInput.maxLength = 50;
    nameInput.value = category.name;
    nameInput.setAttribute("aria-label", "New name for category " + category.name);

    function save() {
        renameCategory(item, category, nameInput.value);
    }

    function cancel() {
        item.replaceWith(createCategoryItem(category));
    }

    // Enter saves, Escape cancels
    nameInput.addEventListener("keydown", function (keyEvent) {
        if (keyEvent.key === "Enter") {
            keyEvent.preventDefault();
            save();
        } else if (keyEvent.key === "Escape") {
            cancel();
        }
    });

    const actions = document.createElement("div");
    actions.className = "category-actions";
    actions.append(
        createButton("Save", "small", "Save the new name of category " + category.name, save),
        createButton("Cancel", "secondary small", "Cancel renaming category " + category.name, cancel)
    );

    item.textContent = "";
    item.append(nameInput, actions);
    nameInput.focus();
    nameInput.select();
}

// PUT /api/categories/{id}
async function renameCategory(item, category, newName) {
    const name = newName.trim();
    if (name === "") {
        showMessage("Please enter a category name.", true);
        return;
    }
    if (name === category.name) {
        // Nothing changed: just close the text field
        item.replaceWith(createCategoryItem(category));
        return;
    }

    const url = CATEGORIES_URL + "/" + encodeURIComponent(category.id);
    const response = await sendRequest(url, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: name })
    });
    if (response === null) {
        return; // the text field stays open, so the name can be corrected
    }

    showMessage("Category renamed.", false);
    // The table and the chart also show category names, so they are loaded again
    await loadCategories();
    await loadExpenses();
    await loadSummary();
}

// POST /api/categories
categoryForm.addEventListener("submit", async function (submitEvent) {
    submitEvent.preventDefault();

    const name = categoryNameInput.value.trim();
    if (name === "") {
        showMessage("Please enter a category name.", true);
        return;
    }

    const response = await sendRequest(CATEGORIES_URL, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: name })
    });
    if (response === null) {
        return;
    }

    categoryForm.reset();
    showMessage("Category added.", false);
    await loadCategories();
});

// DELETE /api/categories/{id}
async function deleteCategory(category) {
    if (!confirm('Delete the category "' + category.name + '"?')) {
        return;
    }

    const url = CATEGORIES_URL + "/" + encodeURIComponent(category.id);
    const response = await sendRequest(url, { method: "DELETE" });
    if (response === null) {
        return;
    }

    // 204 No Content: the response has no body, so response.json() is not called
    showMessage("Category deleted.", false);
    await loadCategories();
}

// ---------- Expenses ----------

// GET /api/expenses
async function loadExpenses() {
    const response = await sendRequest(EXPENSES_URL);
    if (response === null) {
        return;
    }
    showExpenses(await response.json());
}

// Builds the table rows
function showExpenses(expenses) {
    expenseRows.textContent = ""; // remove the old rows

    expensesEmpty.hidden = expenses.length > 0;
    expenseTable.hidden = expenses.length === 0;
    expenseCount.textContent = expenses.length;

    for (const expense of expenses) {
        const row = document.createElement("tr");
        addCell(row, expense.date);
        addCell(row, expense.description);
        addCell(row, expense.category.name);
        addCell(row, formatAmount(expense.amount)).className = "amount";

        const editButton = document.createElement("button");
        editButton.textContent = "Edit";
        editButton.className = "secondary small";
        editButton.setAttribute("aria-label", "Edit " + expense.description);
        editButton.addEventListener("click", function () {
            startEditing(expense);
        });

        const deleteButton = document.createElement("button");
        deleteButton.textContent = "Delete";
        deleteButton.className = "danger small";
        deleteButton.setAttribute("aria-label", "Delete " + expense.description);
        deleteButton.addEventListener("click", function () {
            deleteExpense(expense);
        });

        const actions = addCell(row, "");
        actions.className = "actions";
        actions.append(editButton, deleteButton);

        expenseRows.append(row);
    }
}

// Puts the chosen expense into the form
function startEditing(expense) {
    editingId = expense.id;
    descriptionInput.value = expense.description;
    amountInput.value = expense.amount;
    dateInput.value = expense.date;
    categorySelect.value = expense.category.id;
    formHeading.textContent = "Edit expense #" + expense.id;
    saveButton.textContent = "Save changes";
    cancelButton.hidden = false;
    showMessage("", false);
    descriptionInput.focus();
}

// Returns the form to the "add expense" state
function resetExpenseForm() {
    editingId = null;
    expenseForm.reset();
    dateInput.value = today();
    formHeading.textContent = "Add expense";
    saveButton.textContent = "Add expense";
    cancelButton.hidden = true;
}

// The form sends POST for a new expense and PUT for an edited expense
expenseForm.addEventListener("submit", async function (submitEvent) {
    submitEvent.preventDefault();

    const description = descriptionInput.value.trim();
    const amount = Number(amountInput.value);
    const date = dateInput.value;
    const categoryId = categorySelect.value;

    // Check the input before sending the request
    if (description === "") {
        showMessage("Please enter a description.", true);
        return;
    }
    if (amountInput.value === "" || amount <= 0) {
        showMessage("Amount must be a number greater than 0.", true);
        return;
    }
    if (date === "") {
        showMessage("Please choose a date.", true);
        return;
    }
    if (categoryId === "") {
        showMessage("Please choose a category.", true);
        return;
    }

    let url = EXPENSES_URL;
    let method = "POST";
    let successText = "Expense added.";
    if (editingId !== null) {
        url = EXPENSES_URL + "/" + encodeURIComponent(editingId);
        method = "PUT";
        successText = "Expense updated.";
    }

    const response = await sendRequest(url, {
        method: method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
            description: description,
            amount: amount,
            date: date,
            categoryId: Number(categoryId)
        })
    });
    if (response === null) {
        return;
    }

    resetExpenseForm();
    showMessage(successText, false);
    await loadExpenses();
    await loadSummary();
});

// DELETE /api/expenses/{id}
async function deleteExpense(expense) {
    if (!confirm('Delete the expense "' + expense.description + '"?')) {
        return;
    }

    const url = EXPENSES_URL + "/" + encodeURIComponent(expense.id);
    const response = await sendRequest(url, { method: "DELETE" });
    if (response === null) {
        return;
    }

    // 204 No Content: the response has no body, so response.json() is not called
    if (editingId === expense.id) {
        resetExpenseForm();
    }
    showMessage("Expense deleted.", false);
    await loadExpenses();
    await loadSummary();
}

cancelButton.addEventListener("click", function () {
    resetExpenseForm();
    showMessage("", false);
});

// ---------- Summary ----------

// GET /api/expenses/summary - the server calculates the total amount for each category
async function loadSummary() {
    const response = await sendRequest(EXPENSES_URL + "/summary");
    if (response === null) {
        return;
    }
    showSummary(await response.json());
}

// totals is a list like [{ category: "Food", total: 9900.25 }, ...]
function showSummary(totals) {
    chart.textContent = "";
    chartEmpty.hidden = totals.length > 0;

    // Total of all categories
    let total = 0;
    for (const item of totals) {
        total += item.total;
    }
    totalAmount.textContent = formatAmount(total);

    // One bar for each category
    for (const item of totals) {
        // Share of this category in the total spending
        const percent = item.total / total * 100;

        const name = document.createElement("span");
        name.textContent = item.category;

        const bar = document.createElement("div");
        bar.className = "bar";
        bar.style.width = percent + "%";

        const track = document.createElement("div");
        track.className = "bar-track";
        track.append(bar);

        const value = document.createElement("span");
        value.className = "value";
        value.textContent = formatAmount(item.total) + " (" + Math.round(percent) + "%)";

        const row = document.createElement("li");
        row.append(name, track, value);
        chart.append(row);
    }
}

// ---------- Start ----------

resetExpenseForm(); // sets the date to today
loadCategories();
loadExpenses();
loadSummary();
