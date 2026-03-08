CREATE SCHEMA IF NOT EXISTS public;

CREATE TABLE IF NOT EXISTS public.cp_usuario (
  id TEXT PRIMARY KEY,
  rol TEXT,
  nombre TEXT,
  correo TEXT,
  password_hash TEXT,
  telefono TEXT,
  telefono_secundario TEXT,
  ciudad TEXT,
  comuna TEXT,
  region TEXT,
  direccion TEXT,
  nombre_comercial TEXT,
  rut TEXT,
  contacto_emergencia_nombre TEXT,
  contacto_emergencia_telefono TEXT,
  especialidad TEXT,
  anos_experiencia INTEGER,
  metodo_contacto_preferido TEXT,
  plan_suscripcion TEXT,
  estado_cuenta TEXT,
  creado_en TEXT
);

ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS rol TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS nombre TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS correo TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS password_hash TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS telefono TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS telefono_secundario TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS ciudad TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS comuna TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS region TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS direccion TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS nombre_comercial TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS rut TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS contacto_emergencia_nombre TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS contacto_emergencia_telefono TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS especialidad TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS anos_experiencia INTEGER;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS metodo_contacto_preferido TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS plan_suscripcion TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS estado_cuenta TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS creado_en TEXT;

CREATE TABLE IF NOT EXISTS public.cp_ferreteria (
  id TEXT PRIMARY KEY,
  usuario_dueno_id TEXT,
  nombre_comercial TEXT,
  rut TEXT,
  estado TEXT,
  creado_en TEXT
);

ALTER TABLE public.cp_ferreteria ADD COLUMN IF NOT EXISTS usuario_dueno_id TEXT;
ALTER TABLE public.cp_ferreteria ADD COLUMN IF NOT EXISTS nombre_comercial TEXT;
ALTER TABLE public.cp_ferreteria ADD COLUMN IF NOT EXISTS rut TEXT;
ALTER TABLE public.cp_ferreteria ADD COLUMN IF NOT EXISTS estado TEXT;
ALTER TABLE public.cp_ferreteria ADD COLUMN IF NOT EXISTS creado_en TEXT;

WITH seed_users AS (
  SELECT
    'maestro'::text AS rol,
    'Maestro Test'::text AS nombre,
    'test@gmail.com'::text AS correo,
    'Test123!'::text AS password_hash,
    '+56911111111'::text AS telefono,
    NULL::text AS telefono_secundario,
    'Santiago'::text AS ciudad,
    'Maipu'::text AS comuna,
    'Region Metropolitana de Santiago'::text AS region,
    'Av. Pajaritos 1500'::text AS direccion,
    NULL::text AS nombre_comercial,
    '11.111.111-1'::text AS rut,
    NULL::text AS contacto_emergencia_nombre,
    NULL::text AS contacto_emergencia_telefono,
    'Albanileria general'::text AS especialidad,
    8::integer AS anos_experiencia,
    'whatsapp'::text AS metodo_contacto_preferido,
    'pro'::text AS plan_suscripcion,
    'activo'::text AS estado_cuenta,
    NOW()::text AS creado_en
  UNION ALL
  SELECT
    'ferreteria',
    'Ferreteria Test',
    'test1@gmail.com',
    'Test123!',
    '+56922222222',
    NULL,
    'Santiago',
    'Quinta Normal',
    'Region Metropolitana de Santiago',
    'Av. San Pablo 3200',
    'Ferreteria Test Centro',
    '76.543.210-9',
    NULL,
    NULL,
    NULL,
    NULL,
    NULL,
    'premium',
    'activo',
    NOW()::text
),
updated_users AS (
  UPDATE public.cp_usuario target
     SET rol = seed.rol,
         nombre = seed.nombre,
         password_hash = seed.password_hash,
         telefono = seed.telefono,
         telefono_secundario = seed.telefono_secundario,
         ciudad = seed.ciudad,
         comuna = seed.comuna,
         region = seed.region,
         direccion = seed.direccion,
         nombre_comercial = seed.nombre_comercial,
         rut = seed.rut,
         contacto_emergencia_nombre = seed.contacto_emergencia_nombre,
         contacto_emergencia_telefono = seed.contacto_emergencia_telefono,
         especialidad = seed.especialidad,
         anos_experiencia = seed.anos_experiencia,
         metodo_contacto_preferido = seed.metodo_contacto_preferido,
         plan_suscripcion = seed.plan_suscripcion,
         estado_cuenta = seed.estado_cuenta
    FROM seed_users seed
   WHERE LOWER(target.correo) = LOWER(seed.correo)
  RETURNING LOWER(target.correo) AS correo
)
INSERT INTO public.cp_usuario (
  id,
  rol,
  nombre,
  correo,
  password_hash,
  telefono,
  telefono_secundario,
  ciudad,
  comuna,
  region,
  direccion,
  nombre_comercial,
  rut,
  contacto_emergencia_nombre,
  contacto_emergencia_telefono,
  especialidad,
  anos_experiencia,
  metodo_contacto_preferido,
  plan_suscripcion,
  estado_cuenta,
  creado_en
)
SELECT
  SUBSTRING(MD5('cp_usuario:' || seed.correo) FROM 1 FOR 8)
    || '-'
    || SUBSTRING(MD5('cp_usuario:' || seed.correo) FROM 9 FOR 4)
    || '-'
    || SUBSTRING(MD5('cp_usuario:' || seed.correo) FROM 13 FOR 4)
    || '-'
    || SUBSTRING(MD5('cp_usuario:' || seed.correo) FROM 17 FOR 4)
    || '-'
    || SUBSTRING(MD5('cp_usuario:' || seed.correo) FROM 21 FOR 12) AS id,
  seed.rol,
  seed.nombre,
  seed.correo,
  seed.password_hash,
  seed.telefono,
  seed.telefono_secundario,
  seed.ciudad,
  seed.comuna,
  seed.region,
  seed.direccion,
  seed.nombre_comercial,
  seed.rut,
  seed.contacto_emergencia_nombre,
  seed.contacto_emergencia_telefono,
  seed.especialidad,
  seed.anos_experiencia,
  seed.metodo_contacto_preferido,
  seed.plan_suscripcion,
  seed.estado_cuenta,
  seed.creado_en
FROM seed_users seed
WHERE NOT EXISTS (
  SELECT 1
  FROM public.cp_usuario existing
  WHERE LOWER(existing.correo) = LOWER(seed.correo)
);

WITH ferreteria_owner AS (
  SELECT id
  FROM public.cp_usuario
  WHERE LOWER(correo) = LOWER('test1@gmail.com')
  LIMIT 1
),
updated_ferreteria AS (
  UPDATE public.cp_ferreteria target
     SET nombre_comercial = 'Ferreteria Test Centro',
         rut = '76.543.210-9',
         estado = 'activo'
    FROM ferreteria_owner owner
   WHERE target.usuario_dueno_id = owner.id
  RETURNING target.id
)
INSERT INTO public.cp_ferreteria (
  id,
  usuario_dueno_id,
  nombre_comercial,
  rut,
  estado,
  creado_en
)
SELECT
  SUBSTRING(MD5('cp_ferreteria:test1@gmail.com') FROM 1 FOR 8)
    || '-'
    || SUBSTRING(MD5('cp_ferreteria:test1@gmail.com') FROM 9 FOR 4)
    || '-'
    || SUBSTRING(MD5('cp_ferreteria:test1@gmail.com') FROM 13 FOR 4)
    || '-'
    || SUBSTRING(MD5('cp_ferreteria:test1@gmail.com') FROM 17 FOR 4)
    || '-'
    || SUBSTRING(MD5('cp_ferreteria:test1@gmail.com') FROM 21 FOR 12) AS id,
  owner.id,
  'Ferreteria Test Centro',
  '76.543.210-9',
  'activo',
  NOW()::text
FROM ferreteria_owner owner
WHERE NOT EXISTS (
  SELECT 1
  FROM public.cp_ferreteria existing
  WHERE existing.usuario_dueno_id = owner.id
);
