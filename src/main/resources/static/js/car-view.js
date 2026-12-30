// Закача 3D колата към страницата: бутоните, плъзгача, отметките с частите и списъка.
const stage = document.querySelector('[data-car]');
const zonesOf = el => (el.dataset.zone ?? el.querySelector('input')?.value ?? '').split(',');
const all = s => [...document.querySelectorAll(s)];

async function start() {
    const labels = Object.fromEntries(stage.dataset.labels.split('|').map(x => x.split(':')));
    const together = stage.dataset.together.split('|').map(x => x.split(':')).map(([label, zones]) => ({ label, zones: zones.split(',') }));
    const form = document.querySelector('[data-car-form]');
    const boxes = form ? [...form.querySelectorAll('input[name=zones]')] : [];
    const chosen = () => boxes.filter(b => b.checked).map(b => b.value);

    const { mountCar } = await import('./car3d.js?v=4');
    const car = await mountCar(stage, {
        model: stage.dataset.model, labels, together, fixed: stage.dataset.fixed === 'true',
        zones: stage.dataset.zones.split(',').filter(Boolean), zoom: !stage.closest('.is-bare'),
        onPick: form && (zone => {
            const box = boxes.find(b => b.value === zone);
            box.checked = !box.checked;
            box.closest('details').open = true;
            box.closest('label').scrollIntoView({ block: 'nearest' });
            car.setZones(chosen());
        }),
        onHover: zone => {
            stage.dataset.hover = zone ? labels[zone] : '';
            all('.zone, .zone-list li').forEach(el => el.classList.toggle('is-hot', !!zone && zonesOf(el).includes(zone)));
        },
    });
    stage.querySelector('.car-wait')?.remove();
    stage.classList.add('is-ready');

    boxes.forEach(b => b.addEventListener('change', () => car.setZones(chosen())));
    all('.zone').forEach(el => {
        el.addEventListener('pointerenter', () => car.hover(zonesOf(el)[0]));
        el.addEventListener('pointerleave', () => car.hover(null));
    });
    all('[data-car-mode]').forEach(b => b.addEventListener('click', () => {
        all('[data-car-mode]').forEach(o => o.setAttribute('aria-pressed', o === b));
        car.setMode(b.dataset.carMode);
    }));
    all('[data-car-xray]').forEach(b => b.addEventListener('click', () => {
        const on = b.getAttribute('aria-pressed') !== 'true';
        b.setAttribute('aria-pressed', on);
        car.setXray(on);
    }));
    all('[data-car-explode]').forEach(r => r.addEventListener('input', () => car.explode(+r.value)));
    all('[data-car-turn]').forEach(b => b.addEventListener('click', () => car.turn(+b.dataset.carTurn)));
    all('[data-car-zoom]').forEach(b => b.addEventListener('click', () => car.zoom(+b.dataset.carZoom)));
    all('[data-car-reset]').forEach(b => b.addEventListener('click', () => {
        all('[data-car-explode]').forEach(r => { r.value = 0; });
        car.explode(0);
        car.reset();
    }));
    stage.car = car;
}

if (stage) start().catch(e => {
    console.error(e);
    const note = stage.querySelector('.car-wait') ?? stage.appendChild(Object.assign(document.createElement('p'), { className: 'car-wait' }));
    note.textContent = '3D моделът не може да се покаже на това устройство. Частите са изброени на страницата.';
});
