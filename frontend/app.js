// Small, dependency-free UI. Backend remains the sole authority on validation and pricing.
const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
const money = (value, currency = 'EUR') => new Intl.NumberFormat('en-IE', { style: 'currency', currency }).format(value);
function element(tag, text, className) {
    const el = document.createElement(tag);
    if (text !== undefined)
        el.textContent = text;
    if (className)
        el.className = className;
    return el;
}
function button(text, action, className = 'secondary') {
    const el = element('button', text, className);
    el.type = 'button';
    el.addEventListener('click', () => run(el, action));
    return el;
}
function notice(text, error = false) {
    const el = $('#notice');
    el.textContent = text;
    el.classList.toggle('error', error);
    el.hidden = false;
}
async function api(path, options = {}) {
    const response = await fetch(path, { ...options, headers: options.body instanceof FormData ? options.headers : { 'Content-Type': 'application/json', ...options.headers } });
    if (!response.ok) {
        let detail;
        try {
            detail = (await response.json()).detail;
        }
        catch {
        }
        throw new Error(detail || `Request failed (${response.status})`);
    }
    return response.status === 204 ? null : response.json();
}
const post = (path, data) => api(path, { method: 'POST', body: JSON.stringify(data) });
async function run(control, action) {
    if (control.disabled)
        return;
    control.disabled = true;
    $('#notice').hidden = true;
    try {
        await action();
    }
    catch (e) {
        notice(e.message || 'Unexpected error', true);
    }
    finally {
        control.disabled = false;
    }
}
function onSubmit(id, action) {
    const form = $(id);
    form.addEventListener('submit', e => {
        e.preventDefault();
        run(form.querySelector('button[type=submit],button:not([type])'), () => action(new FormData(form), form));
    });
}
function show(page) {
    $$('main>section').forEach(el => el.hidden = el.id !== page);
    $$('nav button').forEach(el => {
        if (el.dataset.page === page)
            el.setAttribute('aria-current', 'page');
        else
            el.removeAttribute('aria-current');
    });
    if (page === 'rates')
        loadRates().catch(e => notice(e.message, true));
}
$$('nav button').forEach(el => el.addEventListener('click', () => show(el.dataset.page)));
const today = new Date().toISOString().slice(0, 10);
$('#compare-form [name=departure]').value = today;
$('#rate-form [name=validFrom]').value = today;
$('#rate-form [name=validTo]').value = '2030-12-31';
function tableRow(tbody, values) {
    const tr = element('tr');
    for (const value of values) {
        const td = element('td');
        if (value instanceof Node)
            td.append(value);
        else
            td.textContent = value;
        tr.append(td);
    }
    tbody.append(tr);
    return tr;
}
function quoteRequest(fd) {
    const eurRates = {};
    if (fd.get('usd'))
        eurRates.USD = Number(fd.get('usd'));
    if (fd.get('gbp'))
        eurRates.GBP = Number(fd.get('gbp'));
    return { origin: fd.get('origin'), destination: fd.get('destination'), equipment: fd.get('equipment'), departure: fd.get('departure'), containers: Number(fd.get('containers')), markupPercent: Number(fd.get('markup')), eurRates };
}
onSubmit('#compare-form', async (fd) => {
    const request = quoteRequest(fd);
    $('#breakdown').hidden = true;
    $('#comparison-table').hidden = true;
    $('#metrics').hidden = true;
    $('#comparison-empty').hidden = false;
    $('#comparison-empty').textContent = 'Loading…';
    $('#skipped').replaceChildren();
    let result;
    try {
        result = await post('/api/quotes/compare', request);
    }
    catch (e) {
        $('#comparison-empty').textContent = 'Comparison failed.';
        throw e;
    }
    const { offers, skipped } = result;
    const tbody = $('#comparison-table tbody');
    tbody.replaceChildren();
    $('#comparison-empty').hidden = offers.length > 0;
    $('#comparison-empty').textContent = 'No valid matching rates.';
    $('#comparison-table').hidden = !offers.length;
    $('#metrics').hidden = false;
    $('#match-count').textContent = offers.length;
    $('#lowest').textContent = offers.length ? money(offers[0].pricing.costEur) : '—';
    $('#fastest').textContent = offers.length ? `${Math.min(...offers.map(o => o.rate.draft.transitDays))} days` : '—';
    for (const offer of offers) {
        const d = offer.rate.draft;
        const actions = button('Details', async () => renderBreakdown(offer, request));
        const tr = tableRow(tbody, [d.carrier, `${d.transitDays} days`, money(offer.pricing.costEur), money(offer.pricing.sellingPriceEur), d.validTo, actions]);
        tr.children[2].classList.add('best');
    }
    for (const item of skipped)
        $('#skipped').append(element('li', `${item.carrier}: ${item.reason}`));
});
function renderPricing(panel, pricing) {
    for (const line of pricing.lines) {
        const row = element('div', undefined, 'detail-line');
        row.append(element('span', `${line.code}: ${line.units} × ${money(line.unitAmount, line.currency)} (EUR FX ${line.eurPerUnitCurrency})`), element('strong', money(line.totalEur)));
        panel.append(row);
    }
    panel.append(element('p', `Purchase cost: ${money(pricing.costEur)} · Markup: ${money(pricing.markupEur)}`), element('p', `Selling price: ${money(pricing.sellingPriceEur)}`, 'quote-total'));
}
function renderBreakdown(offer, request) {
    const panel = $('#breakdown');
    panel.replaceChildren(element('h2', `${offer.rate.draft.carrier} — cost breakdown`));
    renderPricing(panel, offer.pricing);
    panel.append(button('Save quotation', async () => {
        const q = await post('/api/quotes', { rateId: offer.rate.id, request });
        renderSaved(q);
        show('quotes');
        notice('Quotation saved.');
    }, 'primary'));
    panel.hidden = false;
    panel.scrollIntoView({ block: 'nearest' });
}
function renderSaved(q) {
    const panel = $('#saved-quote');
    panel.replaceChildren(element('h2', q.rate.draft.carrier), element('p', `Quotation ID: ${q.id}`), element('p', `${q.request.origin} → ${q.request.destination} · ${q.request.containers} container(s) · ${q.request.departure}`), element('p', `Created: ${q.createdAt}`, 'muted'));
    renderPricing(panel, q.pricing);
    panel.hidden = false;
    $('#quote-form [name=id]').value = q.id;
}
onSubmit('#quote-form', async (fd) => renderSaved(await api('/api/quotes/' + encodeURIComponent(fd.get('id').trim()))));
async function loadRates() {
    const rates = await api('/api/rates');
    const list = $('#rate-list');
    list.replaceChildren();
    for (const rate of rates) {
        const d = rate.draft;
        const carrier = element('div', d.carrier);
        carrier.append(element('small', `${d.origin} → ${d.destination} · ${d.externalReference || 'manual'}`));
        const status = element('span', rate.active ? 'Active' : 'Retired', rate.active ? 'status' : 'status inactive');
        const action = button('Retire', async () => {
            if (!confirm('Retire this rate? Existing quotations are unchanged.'))
                return;
            await post(`/api/rates/${rate.id}/retire`, {});
            await loadRates();
            notice('Rate retired.');
        });
        action.disabled = !rate.active;
        tableRow(list, [carrier, d.equipment, money(d.baseAmount, d.currency), d.validTo, status, action]);
    }
}
$('#refresh-rates').addEventListener('click', e => run(e.currentTarget, loadRates));
function chargeField(row, label, tag, name, values) {
    const wrap = element('label', label);
    const input = element(tag);
    input.name = name;
    input.required = true;
    if (values) {
        for (const value of values)
            input.append(element('option', value));
    }
    wrap.append(input);
    row.append(wrap);
    return input;
}
$('#add-charge').addEventListener('click', () => {
    const row = element('div', undefined, 'charge-row');
    chargeField(row, 'Code', 'input', 'code').maxLength = 40;
    const amount = chargeField(row, 'Amount', 'input', 'amount');
    amount.type = 'number';
    amount.min = '0';
    amount.max = '9999999999.99';
    amount.step = '0.01';
    chargeField(row, 'Currency', 'select', 'currency', ['USD', 'EUR', 'GBP']);
    chargeField(row, 'Basis', 'select', 'basis', ['PER_CONTAINER', 'PER_TEU', 'PER_SHIPMENT']);
    row.append(button('Remove', async () => row.remove()));
    $('#charge-rows').append(row);
});
onSubmit('#rate-form', async (fd, form) => {
    const charges = $$('.charge-row').map(row => ({ code: $('[name=code]', row).value, amount: Number($('[name=amount]', row).value), currency: $('[name=currency]', row).value, basis: $('[name=basis]', row).value }));
    const draft = { carrier: fd.get('carrier'), origin: fd.get('origin'), destination: fd.get('destination'), equipment: fd.get('equipment'), validFrom: fd.get('validFrom'), validTo: fd.get('validTo'), transitDays: Number(fd.get('transitDays')), baseAmount: Number(fd.get('baseAmount')), currency: form.querySelector('[name=currency]').value, externalReference: fd.get('externalReference').trim() || null, charges };
    await post('/api/rates', draft);
    await loadRates();
    notice('Rate saved.');
});
function renderPreview(data) {
    $('#preview-heading').textContent = `Import preview · ${data.source}`;
    const target = $('#preview');
    target.replaceChildren();
    if (!data.rows.length)
        target.append(element('p', 'No rates found.'));
    for (const row of data.rows) {
        const box = element('details', undefined, 'candidate');
        box.open = true;
        box.append(element('summary', `Row ${row.row}: ${row.draft?.carrier || 'Invalid row'}`));
        if (row.draft)
            box.append(element('pre', JSON.stringify(row.draft, null, 2)));
        if (row.errors.length) {
            const ul = element('ul');
            for (const error of row.errors)
                ul.append(element('li', error));
            box.append(ul);
        }
        else {
            const approve = button('Approve verified rate', async () => {
                if (!confirm('Have you verified all fields against the source?'))
                    return;
                const rate = await post('/api/rates', row.draft);
                approve.replaceWith(element('p', `Saved / existing rate: ${rate.id}`, 'status'));
                notice('Rate approved.');
            }, 'primary');
            box.append(approve);
        }
        target.append(box);
    }
}
onSubmit('#csv-form', async (fd) => renderPreview(await api('/api/imports/csv', { method: 'POST', body: fd })));
$('#carrier-import').addEventListener('click', e => run(e.currentTarget, async () => renderPreview(await api('/api/imports/carrier'))));
onSubmit('#ai-form', async (fd) => renderPreview(await post('/api/imports/ai', { text: fd.get('text') })));
