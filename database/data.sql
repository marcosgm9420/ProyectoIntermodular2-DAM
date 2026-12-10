-- =====================================================================
-- VulnFollowUp · data.sql
-- Carga inicial (CU1): roles, usuarios de prueba, activos y proveedores TIC
--
-- Contraseña de TODOS los usuarios de demo: Demo1234!
-- Es una contraseña SOLO de demostración. Se guarda como hash BCrypt
-- ($2a$, coste 10), que Spring Security (BCryptPasswordEncoder) acepta.
-- También se cargan los activos y proveedores TIC iniciales.
-- Las vulnerabilidades NO van aquí: entran con el importador JSON
-- (data/vulnerabilities.json) para probar la importación transaccional.
-- =====================================================================

INSERT INTO role (name) VALUES
    ('ADMIN'),
    ('ANALYST'),
    ('VIEWER');

INSERT INTO app_user (username, password_hash, full_name, email, role_id) VALUES
    ('admin',    '$2a$10$BenyYh4D.McGaxhnJcqQ1Os9m9RcgOOWm3i.XZxq6Q0EASdbX6Rte', 'Administrador Demo', 'admin@vulnfollowup.example',
        (SELECT id FROM role WHERE name = 'ADMIN')),
    ('analyst1', '$2a$10$BenyYh4D.McGaxhnJcqQ1Os9m9RcgOOWm3i.XZxq6Q0EASdbX6Rte', 'Analista Uno',       'analyst1@vulnfollowup.example',
        (SELECT id FROM role WHERE name = 'ANALYST')),
    ('analyst2', '$2a$10$BenyYh4D.McGaxhnJcqQ1Os9m9RcgOOWm3i.XZxq6Q0EASdbX6Rte', 'Analista Dos',       'analyst2@vulnfollowup.example',
        (SELECT id FROM role WHERE name = 'ANALYST')),
    ('viewer',   '$2a$10$BenyYh4D.McGaxhnJcqQ1Os9m9RcgOOWm3i.XZxq6Q0EASdbX6Rte', 'Cliente Consulta',   'viewer@vulnfollowup.example',
        (SELECT id FROM role WHERE name = 'VIEWER'));


-- ---------------------------------------------------------------------
-- Activos (el responsable se busca por username)
-- ---------------------------------------------------------------------
INSERT INTO asset (code, name, type, owner_id, environment) VALUES
    ('AST-001', 'API de pagos',             'API',         (SELECT id FROM app_user WHERE username = 'analyst1'), 'PRODUCTION'),
    ('AST-002', 'Servidor de aplicaciones', 'SERVER',      (SELECT id FROM app_user WHERE username = 'analyst2'), 'PRODUCTION'),
    ('AST-003', 'API de clientes',          'API',         (SELECT id FROM app_user WHERE username = 'analyst1'), 'PRODUCTION'),
    ('AST-004', 'API de facturación',       'API',         (SELECT id FROM app_user WHERE username = 'analyst2'), 'PRODUCTION'),
    ('AST-005', 'Base de datos de pruebas', 'DATABASE',    (SELECT id FROM app_user WHERE username = 'analyst1'), 'STAGING'),
    ('AST-006', 'API de informes',          'API',         (SELECT id FROM app_user WHERE username = 'analyst2'), 'PRODUCTION'),
    ('AST-007', 'Portal de clientes',       'APPLICATION', (SELECT id FROM app_user WHERE username = 'analyst1'), 'PRODUCTION'),
    ('AST-008', 'API de administración',    'API',         (SELECT id FROM app_user WHERE username = 'analyst2'), 'PRODUCTION');

-- ---------------------------------------------------------------------
-- Proveedores TIC (DORA). PRV-002 tiene la revisión vencida a propósito
-- para probar la regla "proveedor en riesgo".
-- ---------------------------------------------------------------------
INSERT INTO ict_provider (code, name, service_provided, criticality, contract_ref, contract_start, contract_end,
                          next_review_date, contact_name, contact_email) VALUES
    ('PRV-001', 'HostingSur S.L.',      'Alojamiento e infraestructura de servidores', 'CRITICAL', 'CT-2025-014', '2025-03-01', '2027-02-28',
        '2027-03-01', 'Laura Méndez', 'soporte@hostingsur.example'),
    ('PRV-002', 'CloudData Ibérica',    'Base de datos gestionada en la nube',          'HIGH',     'CT-2024-031', '2024-06-01', NULL,
        '2026-11-30', 'Javier Ortiz', 'cuentas@clouddata.example'),
    ('PRV-003', 'SecurePay Gateway',    'Pasarela de pagos con tarjeta',                'CRITICAL', 'CT-2025-002', '2025-01-15', '2027-01-14',
        '2027-06-30', 'Marta Ruiz',   'partners@securepay.example'),
    ('PRV-004', 'SoporteTIC Levante',   'Soporte y mantenimiento de aplicaciones',      'MEDIUM',   'CT-2026-007', '2026-02-01', '2027-01-31',
        '2027-02-01', 'Daniel Sanz',  'soporte@soportetic.example');

-- Activos que dependen de cada proveedor (N:M)
INSERT INTO provider_asset (provider_id, asset_id)
SELECT p.id, a.id
FROM (VALUES
        ('PRV-001', 'AST-001'), ('PRV-001', 'AST-002'), ('PRV-001', 'AST-004'),
        ('PRV-002', 'AST-003'), ('PRV-002', 'AST-005'),
        ('PRV-003', 'AST-001'),
        ('PRV-004', 'AST-006'), ('PRV-004', 'AST-007'), ('PRV-004', 'AST-008')
     ) AS v(provider_code, asset_code)
JOIN ict_provider p ON p.code = v.provider_code
JOIN asset a        ON a.code = v.asset_code;
