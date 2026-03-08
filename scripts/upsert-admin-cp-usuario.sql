ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS ciudad TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS comuna TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS correo TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS creado_en TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS direccion TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS estado_cuenta TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS nombre TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS password_hash TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS plan_suscripcion TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS rol TEXT;
ALTER TABLE public.cp_usuario ADD COLUMN IF NOT EXISTS telefono TEXT;

DO $$
DECLARE
  v_usuario_id TEXT;
BEGIN
  SELECT id
  INTO v_usuario_id
  FROM public.cp_usuario
  WHERE LOWER(correo) = LOWER('rubenandres462@gmail.com')
  LIMIT 1;

  IF v_usuario_id IS NULL THEN
    INSERT INTO public.cp_usuario (
      id,
      rol,
      nombre,
      correo,
      password_hash,
      telefono,
      ciudad,
      comuna,
      direccion,
      plan_suscripcion,
      estado_cuenta,
      creado_en
    )
    VALUES (
      'admin-rubenandres462',
      'admin',
      'Ruben Andres Admin',
      'rubenandres462@gmail.com',
      'Admin123!',
      '+56911111111',
      'Santiago',
      'Santiago',
      'Av. Admin 462',
      'premium',
      'activo',
      CURRENT_TIMESTAMP::TEXT
    );
  ELSE
    UPDATE public.cp_usuario
    SET rol = 'admin',
        nombre = 'Ruben Andres Admin',
        correo = 'rubenandres462@gmail.com',
        password_hash = 'Admin123!',
        telefono = '+56911111111',
        ciudad = 'Santiago',
        comuna = 'Santiago',
        direccion = 'Av. Admin 462',
        plan_suscripcion = 'premium',
        estado_cuenta = 'activo'
    WHERE id = v_usuario_id;
  END IF;
END $$;
