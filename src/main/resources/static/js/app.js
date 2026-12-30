// Редовете с data-href се отварят с клик навсякъде по тях; линкът в реда остава за клавиатурата.
document.addEventListener('click', e => {
    const row = e.target.closest('tr[data-href]');
    if (!row || e.target.closest('a, button, input, select, label, form') || getSelection().toString()) return;
    if (e.ctrlKey || e.metaKey) window.open(row.dataset.href, '_blank');
    else location.href = row.dataset.href;
});

// Докато сървърът обработва форма, лентата под менюто се движи и бутонът не може да се натисне втори път.
document.addEventListener('submit', e => {
    if (e.defaultPrevented) return;
    document.body.classList.add('is-busy');
    const button = e.submitter;
    // след текущото събитие, за да не се изгуби стойността на бутона при изпращането
    if (button) setTimeout(() => { button.disabled = true; });
});

// При връщане назад браузърът може да покаже запазената страница - тя вече не чака нищо.
window.addEventListener('pageshow', e => {
    if (!e.persisted) return;
    document.body.classList.remove('is-busy');
    document.querySelectorAll('button[type=submit]:disabled').forEach(b => { b.disabled = false; });
});
