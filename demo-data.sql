DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM companies) THEN
        RAISE NOTICE 'Bazėje jau yra įmonių. Demonstraciniai duomenys nepridėti.';
        RETURN;
END IF;

INSERT INTO companies (id, name)
VALUES (1, 'Baltic PC'), (2, 'Nordic Systems');

INSERT INTO motherboards (name, price, socket, memory_type, company_id)
SELECT 'MSI PRO B760M-A DDR4', 150, 'LGA1700', 'DDR4', id FROM companies;

INSERT INTO motherboard_storage_types (motherboard_id, storage_type)
SELECT id, 'M2_2280_PCIE' FROM motherboards;

INSERT INTO processors (name, price, socket, power_consumptionw, company_id)
SELECT 'Intel Core i5-12400F', 160, 'LGA1700', 100, id FROM companies;

INSERT INTO memory_modules (name, price, memory_type, capacity_gb, company_id)
SELECT 'Kingston FURY Beast 16 GB', 50, 'DDR4', 16, id FROM companies;

INSERT INTO storage_drives (name, price, interface_type, capacity_gb, company_id)
SELECT 'WD Blue SN580', 70, 'M2_2280_PCIE', 1000, id FROM companies;

INSERT INTO computer_cases (name, price, max_gpu_length_mm, max_cooler_height_mm, company_id)
SELECT 'Corsair 4000D Airflow', 90, 360, 170, id FROM companies;

INSERT INTO coolers (name, price, height_mm, company_id)
SELECT 'DeepCool AK400', 35, 155, id FROM companies;

INSERT INTO cooler_sockets (cooler_id, socket)
SELECT id, 'LGA1700' FROM coolers;

INSERT INTO power_supplies (name, price, wattage, company_id)
SELECT 'Demo 500 W', 75, 500, id FROM companies;

INSERT INTO graphics_card (name, price, length_mm, power_consumptionw, published, company_id)
SELECT 'GeForce RTX 3060', 250, 240, 170, true, id FROM companies;

INSERT INTO graphics_card (name, price, length_mm, power_consumptionw, published, company_id)
VALUES
    ('Baltic demonstracinis juodraštis', 200, 220, 130, false, 1),
    ('Nordic demonstracinis juodraštis', 210, 220, 130, false, 2);

PERFORM setval(pg_get_serial_sequence('companies', 'id'), 2);
END;
$$;

UPDATE motherboards SET name = 'Nordic B760 DDR4'
WHERE company_id = 2 AND name = 'MSI PRO B760M-A DDR4';

UPDATE processors SET name = 'Nordic Core i5'
WHERE company_id = 2 AND name = 'Intel Core i5-12400F';

UPDATE memory_modules SET name = 'Nordic DDR4 16 GB'
WHERE company_id = 2 AND name = 'Kingston FURY Beast 16 GB';

UPDATE storage_drives SET name = 'Nordic NVMe 1 TB'
WHERE company_id = 2 AND name = 'WD Blue SN580';

UPDATE computer_cases SET name = 'Nordic Airflow'
WHERE company_id = 2 AND name = 'Corsair 4000D Airflow';

UPDATE coolers SET name = 'Nordic Tower'
WHERE company_id = 2 AND name = 'DeepCool AK400';

UPDATE power_supplies SET name = 'Nordic 500 W'
WHERE company_id = 2 AND name = 'Demo 500 W';

UPDATE graphics_card SET name = 'Nordic RTX 3060'
WHERE company_id = 2 AND name = 'GeForce RTX 3060';

SELECT id, name FROM companies ORDER BY id;

INSERT INTO company_users (username, password_hash, role, company_id)
VALUES
    ('baltic.employee', '$2y$12$SVhwJEafLMth3CJgwaHBMeczw9DYLQrRKoAGvn26yH2Ppesfmr0VS', 'EMPLOYEE', 1),
    ('baltic.admin', '$2y$12$va/qLexKN1TKKTCTO4Zbre4i5GOk4vhbDfqaQR2YCOkmJQ.5b3X7a', 'ADMIN', 1),
    ('nordic.admin', '$2y$12$Jxbv/Iu2ixk9IGywjEv/m.Z/2dgEoxYutoXzA0C/CO0Uf55gFpAsG', 'ADMIN', 2)
    ON CONFLICT (username) DO NOTHING;