CREATE TABLE IF NOT EXISTS cp_familia (
  id TEXT PRIMARY KEY,
  subcategoria_id TEXT,
  nombre TEXT
);

WITH source_rows(categoria_nombre, subcategoria_nombre, nombre) AS (
  VALUES
    ('Construccion', 'Adhesivos', 'Adhesivo Ceramico'),
    ('Construccion', 'Adhesivos', 'Adhesivo de Montaje'),
    ('Construccion', 'Frague', 'Frague Flexible'),
    ('Construccion', 'Morteros', 'Mortero de Reparacion'),
    ('Pinturas', 'Pintura Exterior', 'Latex Exterior'),
    ('Pinturas', 'Pintura Exterior', 'Impermeabilizante'),
    ('Pinturas', 'Pintura Interior', 'Esmalte al Agua'),
    ('Pinturas', 'Pintura Interior', 'Latex Interior'),
    ('Pisos', 'Ceramica', 'Ceramica de Piso'),
    ('Pisos', 'Ceramica', 'Ceramica de Muro'),
    ('Pisos', 'Porcelanato', 'Porcelanato Pulido'),
    ('Pisos', 'Piedra', 'Piedra Decorativa'),
    ('Luces', 'Iluminacion Interior', 'Panel LED'),
    ('Luces', 'Iluminacion Exterior', 'Reflector LED'),
    ('Gasfiteria', 'Griferia', 'Llaves Monomando'),
    ('Gasfiteria', 'Griferia', 'Llaves de Lavaplatos'),
    ('Gasfiteria', 'Conexion y Desague', 'Sifones'),
    ('Electricidad', 'Interruptores y Enchufes', 'Interruptor Simple'),
    ('Electricidad', 'Interruptores y Enchufes', 'Enchufe Doble'),
    ('Electricidad', 'Canalizacion', 'Tubo Conduit PVC'),
    ('Seguridad y Acceso', 'Control de Acceso', 'Cerrojo Digital'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Candados'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Cerraduras de Sobreponer')
),
normalized AS (
  SELECT
    TRIM(categoria_nombre) AS categoria_nombre,
    TRIM(subcategoria_nombre) AS subcategoria_nombre,
    TRIM(nombre) AS nombre
  FROM source_rows
  WHERE TRIM(categoria_nombre) <> ''
    AND TRIM(subcategoria_nombre) <> ''
    AND TRIM(nombre) <> ''
),
resolved AS (
  SELECT
    s.id AS subcategoria_id,
    n.categoria_nombre,
    n.subcategoria_nombre,
    n.nombre
  FROM normalized n
  JOIN cp_categoria c
    ON LOWER(c.nombre) = LOWER(n.categoria_nombre)
  JOIN cp_subcategoria s
    ON s.categoria_id = c.id
   AND LOWER(s.nombre) = LOWER(n.subcategoria_nombre)
),
prepared AS (
  SELECT
    LOWER(
      SUBSTRING(md5('cp_familia:' || LOWER(subcategoria_id) || ':' || LOWER(nombre)) FROM 1 FOR 8) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(subcategoria_id) || ':' || LOWER(nombre)) FROM 9 FOR 4) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(subcategoria_id) || ':' || LOWER(nombre)) FROM 13 FOR 4) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(subcategoria_id) || ':' || LOWER(nombre)) FROM 17 FOR 4) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(subcategoria_id) || ':' || LOWER(nombre)) FROM 21 FOR 12)
    ) AS id,
    subcategoria_id,
    nombre
  FROM resolved
)
INSERT INTO cp_familia (id, subcategoria_id, nombre)
SELECT p.id, p.subcategoria_id, p.nombre
FROM prepared p
WHERE NOT EXISTS (
  SELECT 1
  FROM cp_familia f
  WHERE f.subcategoria_id = p.subcategoria_id
    AND LOWER(f.nombre) = LOWER(p.nombre)
);
