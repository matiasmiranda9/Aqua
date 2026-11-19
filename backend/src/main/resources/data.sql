INSERT INTO catalogo (tipo, id, nombre, centro_id, edad, detalle)
SELECT semilla.* FROM (VALUES
    ('sites', 'calbuco', 'Centro Calbuco', NULL, NULL, NULL),
    ('sites', 'quemchi', 'Centro Quemchi', NULL, NULL, NULL),
    ('sites', 'quinchao', 'Centro Quinchao', NULL, NULL, NULL),
    ('operations', 'fc-101', 'Inspección de fondeos', 'calbuco', NULL, NULL),
    ('operations', 'fq-202', 'Revisión de redes', 'quemchi', NULL, NULL),
    ('operations', 'fch-303', 'Mantención de líneas', 'quinchao', NULL, NULL),
    ('divers', 'bz-01', 'Alicia Rojas', NULL, 34, NULL),
    ('divers', 'bz-02', 'Martín Soto', NULL, 48, NULL),
    ('divers', 'bz-03', 'Daniela Lagos', NULL, 41, NULL),
    ('equipment', 'AIRE', 'Maleta de suministro de aire', NULL, NULL, 'Evidencia obligatoria'),
    ('equipment', 'FILTROS', 'Filtros del compresor', NULL, NULL, 'Evidencia obligatoria'),
    ('equipment', 'ALETAS', 'Aletas', NULL, NULL, 'Evidencia obligatoria'),
    ('equipment', 'CENSUS', 'Dispositivo de control Census', NULL, NULL, 'Evidencia obligatoria')
) AS semilla(tipo, id, nombre, centro_id, edad, detalle)
WHERE NOT EXISTS (SELECT 1 FROM catalogo WHERE tipo = semilla.tipo AND id = semilla.id);
