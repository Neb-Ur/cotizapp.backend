CREATE TABLE IF NOT EXISTS cp_subcategoria (
  id TEXT PRIMARY KEY,
  categoria_id TEXT,
  nombre TEXT
);

WITH source_rows(categoria_nombre, nombre) AS (
  VALUES
    ('Construccion', 'Adhesivos'),
    ('Construccion', 'Frague'),
    ('Construccion', 'Morteros'),
    ('Pinturas', 'Pintura Exterior'),
    ('Pinturas', 'Pintura Interior'),
    ('Pisos', 'Ceramica'),
    ('Pisos', 'Porcelanato'),
    ('Pisos', 'Piedra'),
    ('Luces', 'Iluminacion Interior'),
    ('Luces', 'Iluminacion Exterior'),
    ('Gasfiteria', 'Griferia'),
    ('Gasfiteria', 'Conexion y Desague'),
    ('Electricidad', 'Interruptores y Enchufes'),
    ('Electricidad', 'Canalizacion'),
    ('Seguridad y Acceso', 'Control de Acceso'),
    ('Seguridad y Acceso', 'Candados y Cerraduras')
),
normalized AS (
  SELECT TRIM(categoria_nombre) AS categoria_nombre, TRIM(nombre) AS nombre
  FROM source_rows
  WHERE TRIM(categoria_nombre) <> ''
    AND TRIM(nombre) <> ''
),
resolved AS (
  SELECT
    c.id AS categoria_id,
    n.categoria_nombre,
    n.nombre
  FROM normalized n
  JOIN cp_categoria c
    ON LOWER(c.nombre) = LOWER(n.categoria_nombre)
),
prepared AS (
  SELECT
    LOWER(
      SUBSTRING(md5('cp_subcategoria:' || LOWER(categoria_id) || ':' || LOWER(nombre)) FROM 1 FOR 8) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(categoria_id) || ':' || LOWER(nombre)) FROM 9 FOR 4) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(categoria_id) || ':' || LOWER(nombre)) FROM 13 FOR 4) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(categoria_id) || ':' || LOWER(nombre)) FROM 17 FOR 4) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(categoria_id) || ':' || LOWER(nombre)) FROM 21 FOR 12)
    ) AS id,
    categoria_id,
    nombre
  FROM resolved
)
INSERT INTO cp_subcategoria (id, categoria_id, nombre)
SELECT p.id, p.categoria_id, p.nombre
FROM prepared p
WHERE NOT EXISTS (
  SELECT 1
  FROM cp_subcategoria s
  WHERE s.categoria_id = p.categoria_id
    AND LOWER(s.nombre) = LOWER(p.nombre)
);
