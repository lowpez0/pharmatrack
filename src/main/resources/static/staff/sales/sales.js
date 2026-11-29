(() => {
    'use strict';

    const API = '/api/sales';
    const PAGE_SIZE = 12; // 3 columns x 4 rows

    const peso = new Intl.NumberFormat('en-PH', { style: 'currency', currency: 'PHP' });
    const money = cents => peso.format(cents / 100);
    const toCents = value => Math.round(Number(value) * 100);
    const trxLabel = id => 'TRX-' + String(id).padStart(3, '0');

    const $ = id => document.getElementById(id);
    const el = (tag, className, text) => {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined) node.textContent = text;
        return node;
    };

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    const state = {
        page: 0,
        totalPages: 1,
        query: '',
        requestId: 0,
        busy: false,
        cart: new Map(),     // medicineId -> { ...medicine, qty }
        lastReceipt: null
    };

    /* ---------- helpers ---------- */

    async function api(path, options = {}) {
        const headers = { Accept: 'application/json', ...(options.headers || {}) };
        if (options.body) headers['Content-Type'] = 'application/json';
        if (csrfToken && csrfHeader) headers[csrfHeader] = csrfToken;

        const res = await fetch(API + path, { ...options, headers });
        let data = null;
        try { data = await res.json(); } catch (_) { /* empty or non-JSON body */ }

        if (!res.ok) throw new Error(data?.message || `Request failed (${res.status}).`);
        if (data === null) throw new Error('Unexpected response. Try logging in again.');
        return data;
    }

    function setModal(modal, open) {
        modal.classList.toggle('hideContent', !open);
        modal.classList.toggle('confirmPrompt', open);
    }

    const notify = message => { $('orderNotice').textContent = message; };
    const clearNotice = () => notify('');

    /* ---------- medicine grid ---------- */

    function buildCell(med) {
        const cell = el('button', 'medCell');
        cell.type = 'button';
        cell.dataset.id = med.medicineId;
        cell.append(
            el('span', 'medName', `${med.genericName} ${med.strength}`),
            el('span', 'medBrand', med.brand),
            el('span', 'medPrice', peso.format(med.price))
        );
        cell.addEventListener('click', () => addToCart(med));
        return cell;
    }

    function renderGrid(items) {
        const grid = $('medGrid');
        grid.replaceChildren();
        if (items.length === 0) {
            grid.append(el('p', 'gridMessage',
                state.query ? 'No medicines match your search.' : 'No medicines are available for sale.'));
            return;
        }
        items.forEach(med => grid.append(buildCell(med)));
    }

    function refreshBadges() {
        document.querySelectorAll('#medGrid .medCell').forEach(cell => {
            const item = state.cart.get(Number(cell.dataset.id));
            let badge = cell.querySelector('.medQty');
            cell.classList.toggle('inOrder', Boolean(item));
            if (item) {
                if (!badge) {
                    badge = el('span', 'medQty');
                    cell.append(badge);
                }
                badge.textContent = '×' + item.qty;
            } else if (badge) {
                badge.remove();
            }
        });
    }

    function renderPager() {
        $('medPageNow').textContent = state.page + 1;
        $('medPageTotal').textContent = `of ${state.totalPages}`;
        $('medPrevBtn').disabled = state.page <= 0;
        $('medNextBtn').disabled = state.page >= state.totalPages - 1;
    }

    async function loadMedicines(page = 0) {
        const requestId = ++state.requestId;
        try {
            const params = new URLSearchParams({ q: state.query, page, size: PAGE_SIZE });
            const data = await api(`/medicines?${params}`);
            if (requestId !== state.requestId) return; // a newer request replaced this one

            if (data.content.length === 0 && page > 0 && data.totalPages > 0) {
                return loadMedicines(data.totalPages - 1); // page vanished (e.g. stock sold out)
            }
            state.page = data.page;
            state.totalPages = Math.max(data.totalPages, 1);
            renderGrid(data.content);
            refreshBadges();
            renderPager();
        } catch (err) {
            if (requestId !== state.requestId) return;
            $('medGrid').replaceChildren(el('p', 'gridMessage', err.message));
        }
    }

    /* ---------- order panel ---------- */

    function addToCart(med) {
        const item = state.cart.get(med.medicineId);
        if (item) {
            if (item.qty >= item.stock) {
                notify(`Only ${item.stock} in stock for ${med.genericName} ${med.strength}.`);
                return;
            }
            item.qty++;
        } else {
            state.cart.set(med.medicineId, { ...med, qty: 1 });
        }
        clearNotice();
        renderCart();
    }

    function textButton(className, action, label, title) {
        const btn = el('button', className, label);
        btn.type = 'button';
        btn.dataset.act = action;
        if (title) btn.title = title;
        return btn;
    }

    function buildOrderRow(item) {
        const row = el('div', 'orderItem');
        row.dataset.id = item.medicineId;

        const info = el('div', 'orderItemInfo');
        info.append(
            el('span', 'orderItemName', `${item.genericName} ${item.strength}`),
            el('span', 'orderItemMeta', `${item.brand} · ${peso.format(item.price)}`)
        );

        const remove = textButton('removeBtn', 'remove', '', 'Remove from order');
        remove.innerHTML = '<i class="fas fa-xmark"></i>';

        const qty = el('div', 'orderItemQty');
        qty.append(
            textButton('qtyBtn', 'dec', '-', 'Decrease quantity'),
            el('span', '', String(item.qty)),
            textButton('qtyBtn', 'inc', '+', 'Increase quantity')
        );

        const controls = el('div', 'orderItemRow');
        controls.append(qty, el('span', 'orderItemTotal', money(toCents(item.price) * item.qty)));

        row.append(info, remove, controls);
        return row;
    }

    function totalCents() {
        let total = 0;
        state.cart.forEach(item => { total += toCents(item.price) * item.qty; });
        return total;
    }

    function updateTotals() {
        const total = totalCents();
        const raw = $('amountPaid').value;
        const paid = raw === '' ? null : toCents(raw);
        const changeRow = $('changeRow');
        let canConfirm = false;

        $('orderTotal').textContent = money(total);

        if (paid === null || state.cart.size === 0) {
            $('changeLabel').textContent = 'Change';
            $('orderChange').textContent = money(0);
            changeRow.classList.remove('short');
        } else if (paid < total) {
            $('changeLabel').textContent = 'Short by';
            $('orderChange').textContent = money(total - paid);
            changeRow.classList.add('short');
        } else {
            $('changeLabel').textContent = 'Change';
            $('orderChange').textContent = money(paid - total);
            changeRow.classList.remove('short');
            canConfirm = true;
        }

        $('receiptBtn').disabled = !canConfirm || state.busy;
    }

    function renderCart() {
        const list = $('orderItems');
        list.replaceChildren();
        if (state.cart.size === 0) {
            list.append(el('p', 'orderEmpty', 'Click a medicine to add it to the order.'));
        }
        state.cart.forEach(item => list.append(buildOrderRow(item)));
        refreshBadges();
        updateTotals();
    }

    function resetOrder() {
        state.cart.clear();
        $('amountPaid').value = '';
        clearNotice();
        renderCart();
    }

    $('orderItems').addEventListener('click', event => {
        const btn = event.target.closest('button[data-act]');
        if (!btn) return;

        const id = Number(btn.closest('.orderItem').dataset.id);
        const item = state.cart.get(id);
        if (!item) return;

        if (btn.dataset.act === 'inc') {
            if (item.qty >= item.stock) {
                notify(`Only ${item.stock} in stock for ${item.genericName} ${item.strength}.`);
                return;
            }
            item.qty++;
        } else if (btn.dataset.act === 'dec') {
            if (item.qty > 1) item.qty--;
        } else {
            state.cart.delete(id);
        }
        clearNotice();
        renderCart();
    });

    /* ---------- checkout + receipt ---------- */

    async function confirmPurchase() {
        if (state.busy) return;
        state.busy = true;
        clearNotice();
        updateTotals();

        try {
            const receipt = await api('/checkout', {
                method: 'POST',
                body: JSON.stringify({
                    items: [...state.cart.values()].map(i => ({ medicineId: i.medicineId, quantity: i.qty })),
                    amountPaid: Number($('amountPaid').value)
                })
            });
            showReceipt(receipt);
            resetOrder();
            loadMedicines(state.page); // stock changed
        } catch (err) {
            notify(err.message);
        } finally {
            state.busy = false;
            updateTotals();
        }
    }

    function showReceipt(r) {
        state.lastReceipt = r;
        $('receiptMeta').textContent =
            `${trxLabel(r.transactionId)} · ${new Date(r.date).toLocaleString('en-PH')} · ${r.staffName}`;

        const lines = $('receiptLines');
        lines.replaceChildren();
        r.items.forEach(line => {
            const li = el('li');
            li.append(el('span', '', `${line.name} × ${line.quantity}`), el('span', '', peso.format(line.lineTotal)));
            lines.append(li);
        });

        $('receiptTotal').textContent = peso.format(r.total);
        $('receiptPaid').textContent = peso.format(r.amountPaid);
        $('receiptChange').textContent = peso.format(r.change);
        setModal($('receiptModal'), true);
    }

    function printReceipt() {
        const r = state.lastReceipt;
        if (!r) return;

        const esc = s => String(s).replace(/[&<>"']/g,
            c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
        const rows = r.items.map(i =>
            `<tr><td>${esc(i.name)} × ${i.quantity}</td><td class="r">${esc(peso.format(i.lineTotal))}</td></tr>`
        ).join('');

        const win = window.open('', '_blank', 'width=380,height=640');
        if (!win) {
            alert('Allow pop-ups for this site to print the receipt.');
            return;
        }
        win.document.write(`<!DOCTYPE html><html><head><meta charset="UTF-8"><title>Receipt</title>
<style>
body{font-family:monospace;font-size:13px;margin:16px}
h1{font-size:16px;text-align:center;margin:0 0 4px}
p{margin:2px 0;text-align:center}
table{width:100%;border-collapse:collapse;margin-top:10px}
td{padding:2px 0}
.r{text-align:right}
.sep td{border-top:1px dashed #000;padding-top:6px}
</style></head><body>
<h1>PharmaTrack</h1>
<p>${esc(trxLabel(r.transactionId))}</p>
<p>${esc(new Date(r.date).toLocaleString('en-PH'))}</p>
<p>Handled by: ${esc(r.staffName)}</p>
<table>${rows}
<tr class="sep"><td>Total</td><td class="r">${esc(peso.format(r.total))}</td></tr>
<tr><td>Amount Paid</td><td class="r">${esc(peso.format(r.amountPaid))}</td></tr>
<tr><td>Change</td><td class="r">${esc(peso.format(r.change))}</td></tr>
</table>
<p style="margin-top:14px">Thank you!</p>
</body></html>`);
        win.document.close();
        win.focus();
        win.print();
    }

    /* ---------- tabs and modals used by inline onclick handlers ---------- */

    function delOrder() {
        const modal = $('delOrder');
        const opening = modal.classList.contains('hideContent');
        if (opening && state.cart.size === 0) return; // nothing to clear
        setModal(modal, opening);
    }

    // #content1 / #content2 swap the "content" and "hideContent" classes
    function salesHistoryShow() {
        const sales = $('content1');
        const history = $('content2');
        const showingSales = sales.classList.contains('content');
        const [toShow, toHide] = showingSales ? [history, sales] : [sales, history];

        toShow.classList.remove('hideContent');
        toShow.classList.add('content');
        toHide.classList.remove('content');
        toHide.classList.add('hideContent');
    }

    window.delOrder = delOrder;
    window.salesHistoryShow = salesHistoryShow;

    /* ---------- wiring ---------- */

    let searchTimer;
    $('medSearch').addEventListener('input', event => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => {
            state.query = event.target.value.trim();
            loadMedicines(0);
        }, 300);
    });

    $('medPrevBtn').addEventListener('click', () => loadMedicines(state.page - 1));
    $('medNextBtn').addEventListener('click', () => loadMedicines(state.page + 1));

    $('amountPaid').addEventListener('input', () => { clearNotice(); updateTotals(); });
    $('amountPaid').addEventListener('keydown', event => {
        if (event.key === 'Enter' && !$('receiptBtn').disabled) confirmPurchase();
    });
    $('receiptBtn').addEventListener('click', confirmPurchase);

    $('confirmDelBtn').addEventListener('click', () => {
        resetOrder();
        setModal($('delOrder'), false);
    });

    $('printReceiptBtn').addEventListener('click', printReceipt);
    $('newSaleBtn').addEventListener('click', () => setModal($('receiptModal'), false));

    async function init() {
        $('saleDate').textContent = new Date().toLocaleDateString('en-CA'); // yyyy-mm-dd
        renderCart();
        loadMedicines(0);
        try {
            const me = await api('/me');
            $('staffName').textContent = me.fullName;
        } catch (_) {
            $('staffName').textContent = 'Not signed in';
        }
    }

    init();
})();