CREATE TABLE IF NOT EXISTS cp_categoria (
  id TEXT PRIMARY KEY,
  nombre TEXT
);

WITH source_rows(nombre) AS (
  VALUES
    ('Construccion'),
    ('Pinturas'),
    ('Pisos'),
    ('Luces'),
    ('Gasfiteria'),
    ('Electricidad'),
    ('Seguridad y Acceso')
),
normalized AS (
  SELECT TRIM(nombre) AS nombre
  FROM source_rows
  WHERE TRIM(nombre) <> ''
),
prepared AS (
  SELECT
    LOWER(
      SUBSTRING(md5('cp_categoria:' || LOWER(nombre)) FROM 1 FOR 8) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(nombre)) FROM 9 FOR 4) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(nombre)) FROM 13 FOR 4) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(nombre)) FROM 17 FOR 4) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(nombre)) FROM 21 FOR 12)
    ) AS id,
    nombre
  FROM normalized
)
INSERT INTO cp_categoria (id, nombre)
SELECT p.id, p.nombre
FROM prepared p
WHERE NOT EXISTS (
  SELECT 1
  FROM cp_categoria c
  WHERE LOWER(c.nombre) = LOWER(p.nombre)
);
