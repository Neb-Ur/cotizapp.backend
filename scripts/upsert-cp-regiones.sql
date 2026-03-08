CREATE TABLE IF NOT EXISTS cp_region (
  id TEXT PRIMARY KEY,
  nombre TEXT
);

INSERT INTO cp_region (id, nombre)
VALUES
  ('15', 'Arica y Parinacota'),
  ('01', 'Tarapacá'),
  ('02', 'Antofagasta'),
  ('03', 'Atacama'),
  ('04', 'Coquimbo'),
  ('05', 'Valparaíso'),
  ('06', 'Libertador Bernardo O''Higgins'),
  ('07', 'Maule'),
  ('16', 'Ñuble'),
  ('08', 'Bío Bío'),
  ('09', 'La Araucanía'),
  ('14', 'Los Ríos'),
  ('10', 'Los Lagos'),
  ('11', 'Aysén'),
  ('12', 'Magallanes y la Antártica Chilena'),
  ('13', 'Metropolitana de Santiago')
ON CONFLICT (id) DO UPDATE SET nombre = EXCLUDED.nombre;
