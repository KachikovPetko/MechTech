-- 3D изглед на колата: кои части са проблемни, вид на каросерията и личен линк за собственика
ALTER TABLE repair_order
    ADD COLUMN problem_zones VARCHAR(500),                            -- NULL: определят се автоматично от описанието
    ADD COLUMN track_token   UUID NOT NULL DEFAULT gen_random_uuid(); -- всяка стара поръчка получава свой

ALTER TABLE repair_order
    ADD CONSTRAINT uq_repair_order_track_token UNIQUE (track_token);

ALTER TABLE car
    ADD COLUMN body_style VARCHAR(20);                                -- NULL: определя се по марката и модела
