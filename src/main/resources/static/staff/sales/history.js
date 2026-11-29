(() => {
    'use strict';

    const API = '/api/sales/history';
    const PAGE_SIZE = 5;

    const peso = new Intl.NumberFormat('en-PH', { style: 'currency', currency: 'PHP' });
    const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    const $ = id => document.getElementById(id);

    const state = { period: 'all', page: 0, totalPages: 1, requestId: 0 };

    const trxLabel = id => 'TRX-' + String(id).padStart(3, '0');

    function formatDate(iso) {
        const d = new Date(iso);
        const time = d.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });
        return `${MONTHS[d.getMonth()]}, ${d.getDate()}, ${d.getFullYear()} ${time}`;
    }

    function messageRow(text) {
        const tr = document.createElement('tr');
        const td = document.createElement('td');
        td.colSpan = 4;
        td.textContent = text;
        tr.append(td);
        return tr;
    }

    function buildRow(row) {
        const tr = document.createElement('tr');
        [trxLabel(row.transactionId), formatDate(row.date), row.employeeName, peso.format(row.amount)]
            .forEach(value => {
                const td = document.createElement('td');
                td.textContent = value;
                tr.append(td);
            });
        return tr;
    }

    function renderRows(rows) {
        const body = $('transactionBody');
        body.replaceChildren();
        if (rows.length === 0) {
            body.append(messageRow('No transactions found for this period.'));
            return;
        }
        rows.forEach(row => body.append(buildRow(row)));
    }

    function renderSummary(data) {
        $('totalTransactionValue').textContent = data.totalElements.toLocaleString('en-PH');

        // These two cards aren't on the page for employees, and the server sends null for them
        const itemsSold = $('itemsSoldValue');
        if (itemsSold && data.itemsSold !== null) {
            itemsSold.textContent = Number(data.itemsSold).toLocaleString('en-PH');
        }
        const totalSales = $('totalSalesValue');
        if (totalSales && data.totalSales !== null) {
            totalSales.textContent = peso.format(data.totalSales);
        }
    }

    function renderPager() {
        $('currBtn').textContent = state.page + 1;
        $('pageTotal').textContent = `of ${state.totalPages}`;
        $('prevBtn').disabled = state.page <= 0;
        $('nextBtn').disabled = state.page >= state.totalPages - 1;
    }

    async function load(page = 0) {
        const requestId = ++state.requestId;
        $('transactionBody').replaceChildren(messageRow('Loading transactions...'));

        try {
            const params = new URLSearchParams({ period: state.period, page, size: PAGE_SIZE });
            const res = await fetch(`${API}?${params}`, { headers: { Accept: 'application/json' } });

            let data = null;
            try { data = await res.json(); } catch (_) { /* empty or non-JSON body */ }
            if (!res.ok) throw new Error(data?.message || data?.error || `Request failed (${res.status}).`);
            if (data === null) throw new Error('Unexpected response. Try logging in again.');
            if (requestId !== state.requestId) return; // a newer request replaced this one

            state.page = data.page;
            state.totalPages = Math.max(data.totalPages, 1);
            renderSummary(data);
            renderRows(data.content);
            renderPager();
        } catch (err) {
            if (requestId !== state.requestId) return;
            $('transactionBody').replaceChildren(messageRow(err.message));
        }
    }

    document.querySelectorAll('#dateBtn button').forEach(button => {
        button.addEventListener('click', () => {
            state.period = button.dataset.period;
            document.querySelectorAll('#dateBtn button')
                .forEach(b => b.classList.toggle('active', b === button));
            load(0);
        });
    });

    $('prevBtn').addEventListener('click', () => load(state.page - 1));
    $('nextBtn').addEventListener('click', () => load(state.page + 1));

    load(0);
})();