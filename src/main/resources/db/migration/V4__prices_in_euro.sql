-- България е в еврозоната от 01.01.2026 - всички суми минават от лева в евро
-- по официалния фиксиран курс 1 EUR = 1.95583 BGN, закръглено до стотинка.

UPDATE mechanic_profile SET hourly_rate = ROUND(hourly_rate / 1.95583, 2);
UPDATE part SET unit_price = ROUND(unit_price / 1.95583, 2);
UPDATE part_delivery SET unit_cost = ROUND(unit_cost / 1.95583, 2);
UPDATE labor_entry SET hourly_rate = ROUND(hourly_rate / 1.95583, 2);
UPDATE order_part SET unit_price = ROUND(unit_price / 1.95583, 2);

-- общите суми се смятат наново от редовете, за да съвпадат с тях (както в RepairOrder.recalculateTotals)
UPDATE repair_order o SET
    labor_total = COALESCE((SELECT SUM(ROUND(l.hours * l.hourly_rate, 2)) FROM labor_entry l WHERE l.order_id = o.id), 0),
    parts_total = COALESCE((SELECT SUM(p.quantity * p.unit_price) FROM order_part p WHERE p.order_id = o.id), 0);
UPDATE repair_order SET total_amount = labor_total + parts_total;

-- старите известия за готов автомобил съдържат сумата като текст
UPDATE notification n
SET message = REGEXP_REPLACE(n.message, 'Сума: [0-9]+[.,][0-9]{2} лв', 'Сума: ' || o.total_amount || ' €')
FROM repair_order o
WHERE o.id = n.order_id AND n.message ~ 'Сума: [0-9]+[.,][0-9]{2} лв';
