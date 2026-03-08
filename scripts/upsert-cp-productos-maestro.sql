CREATE TABLE IF NOT EXISTS cp_categoria (
  id TEXT PRIMARY KEY,
  nombre TEXT
);

CREATE TABLE IF NOT EXISTS cp_subcategoria (
  id TEXT PRIMARY KEY,
  categoria_id TEXT,
  nombre TEXT
);

CREATE TABLE IF NOT EXISTS cp_familia (
  id TEXT PRIMARY KEY,
  subcategoria_id TEXT,
  nombre TEXT
);

CREATE TABLE IF NOT EXISTS cp_producto_maestro (
  id TEXT PRIMARY KEY,
  categoria_id TEXT,
  subcategoria_id TEXT,
  familia_id TEXT,
  nombre TEXT,
  marca TEXT,
  descripcion_corta TEXT,
  descripcion_larga TEXT,
  imagen_principal_url TEXT,
  galeria_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  variables_logisticas_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  estado TEXT,
  creado_en TEXT
);

ALTER TABLE cp_producto_maestro
  ADD COLUMN IF NOT EXISTS variables_logisticas_json JSONB NOT NULL DEFAULT '{}'::jsonb;

DROP TABLE IF EXISTS tmp_cp_producto_maestro_seed;

CREATE TEMP TABLE tmp_cp_producto_maestro_seed AS
WITH source_rows(categoria_nombre, subcategoria_nombre, familia_nombre, nombre, marca, descripcion_corta, descripcion_larga, imagen_principal_url, estado) AS (
  VALUES
    ('Construccion', 'Adhesivos', 'Adhesivo Ceramico', 'Adhesivo Ceramico AC25 Gris 25kg', 'GenBuild', 'Adhesivo cementicio para ceramica y gres.', 'Adhesivo ceramico de uso interior para instalacion de palmetas y revestimientos con buena adherencia y tiempo abierto controlado.', 'https://via.placeholder.com/600x420?text=Adhesivo+Ceramico+AC25', 'activo'),
    ('Construccion', 'Adhesivos', 'Adhesivo Ceramico', 'Adhesivo Ceramico Flexible Blanco 25kg', 'ProFix', 'Adhesivo flexible para porcelanato y ceramica.', 'Adhesivo ceramico flexible de color blanco recomendado para piezas de baja absorcion, muros y pisos interiores.', 'https://via.placeholder.com/600x420?text=Adhesivo+Flexible+Blanco', 'activo'),
    ('Construccion', 'Adhesivos', 'Adhesivo de Montaje', 'Adhesivo de Montaje Multiuso 300ml', 'FixAll', 'Pegado rapido para molduras y accesorios.', 'Adhesivo de montaje en cartucho para fijacion de paneles, molduras y elementos livianos en madera, metal y hormigon.', 'https://via.placeholder.com/600x420?text=Adhesivo+Montaje+300ml', 'activo'),
    ('Construccion', 'Adhesivos', 'Adhesivo de Montaje', 'Adhesivo de Montaje Alta Resistencia 350ml', 'ObraPro', 'Adhesivo de alto agarre inicial.', 'Adhesivo de montaje de alta resistencia con agarre inicial elevado para proyectos de interior y terminaciones constructivas.', 'https://via.placeholder.com/600x420?text=Adhesivo+Montaje+Alta+Resistencia', 'activo'),
    ('Construccion', 'Frague', 'Frague Flexible', 'Frague Flexible Gris Perla 5kg', 'GenBuild', 'Frague flexible para juntas de revestimiento.', 'Frague flexible para sellado de juntas en ceramicas y porcelanatos, con color uniforme y buena resistencia a la humedad.', 'https://via.placeholder.com/600x420?text=Frague+Flexible+Gris', 'activo'),
    ('Construccion', 'Frague', 'Frague Flexible', 'Frague Flexible Blanco 5kg', 'ProFix', 'Frague para terminaciones limpias en muro y piso.', 'Frague flexible color blanco para juntas finas y medianas en banos, cocinas y recintos interiores de alto uso.', 'https://via.placeholder.com/600x420?text=Frague+Flexible+Blanco', 'activo'),
    ('Construccion', 'Morteros', 'Mortero de Reparacion', 'Mortero de Reparacion Rapida 25kg', 'CemPro', 'Mortero cementicio de fraguado rapido.', 'Mortero de reparacion de base cementicia para resanes, bordes y parches en superficies de hormigon con puesta en servicio acelerada.', 'https://via.placeholder.com/600x420?text=Mortero+Reparacion+Rapida', 'activo'),
    ('Construccion', 'Morteros', 'Mortero de Reparacion', 'Mortero Cementicio Estructural 25kg', 'Estructa', 'Mortero de alta resistencia para reparaciones.', 'Mortero de reparacion estructural con fibras para intervenciones en pilares, vigas, bordes y elementos de hormigon expuestos.', 'https://via.placeholder.com/600x420?text=Mortero+Cementicio+25kg', 'activo'),
    ('Pinturas', 'Pintura Exterior', 'Latex Exterior', 'Latex Exterior Mate Blanco 1 Galon', 'ColorMax', 'Pintura exterior de buena cobertura.', 'Latex exterior mate color blanco para fachadas y muros perimetrales, con buena cubricion y resistencia a la intemperie.', 'https://via.placeholder.com/600x420?text=Latex+Exterior+Blanco', 'activo'),
    ('Pinturas', 'Pintura Exterior', 'Latex Exterior', 'Latex Exterior Lavable Arena 1 Galon', 'PintaPro', 'Latex exterior lavable para muros.', 'Pintura latex exterior lavable de terminacion mate recomendada para superficies nuevas y repintado de muros exteriores.', 'https://via.placeholder.com/600x420?text=Latex+Exterior+Arena', 'activo'),
    ('Pinturas', 'Pintura Exterior', 'Impermeabilizante', 'Impermeabilizante Elastomerico Blanco 20kg', 'SealTech', 'Impermeabilizante para techos y losas.', 'Recubrimiento elastomerico impermeabilizante para techumbres, losas y muros expuestos a lluvia y radiacion solar.', 'https://via.placeholder.com/600x420?text=Impermeabilizante+20kg', 'activo'),
    ('Pinturas', 'Pintura Exterior', 'Impermeabilizante', 'Impermeabilizante Fibra Techos 4kg', 'AquaShield', 'Membrana liquida con fibra para cubiertas.', 'Impermeabilizante de aplicacion liquida reforzado con fibra para sellado preventivo de techos, canaletas y encuentros.', 'https://via.placeholder.com/600x420?text=Impermeabilizante+Fibra', 'activo'),
    ('Pinturas', 'Pintura Interior', 'Esmalte al Agua', 'Esmalte al Agua Semibrillo Blanco 1 Galon', 'ColorMax', 'Esmalte al agua para muros y maderas.', 'Esmalte al agua semibrillo de baja olor, facil limpieza y terminacion uniforme para puertas, marcos y muros interiores.', 'https://via.placeholder.com/600x420?text=Esmalte+al+Agua+Blanco', 'activo'),
    ('Pinturas', 'Pintura Interior', 'Esmalte al Agua', 'Esmalte al Agua Satinado Grafito 1 Galon', 'PintaPro', 'Esmalte decorativo interior de alta lavabilidad.', 'Esmalte al agua satinado color grafito para proyectos interiores que requieren terminacion decorativa y resistencia al lavado.', 'https://via.placeholder.com/600x420?text=Esmalte+Satinado+Grafito', 'activo'),
    ('Pinturas', 'Pintura Interior', 'Latex Interior', 'Latex Interior Mate Blanco 1 Galon', 'ColorMax', 'Latex interior para cielos y muros.', 'Latex interior mate de alto rendimiento para cielos, dormitorios y espacios interiores con acabado uniforme.', 'https://via.placeholder.com/600x420?text=Latex+Interior+Blanco', 'activo'),
    ('Pinturas', 'Pintura Interior', 'Latex Interior', 'Latex Interior Lavable Crema 1 Galon', 'CasaNova', 'Latex interior lavable de terminacion suave.', 'Pintura latex interior lavable en tono crema, recomendada para living, comedor y muros interiores de alto trafico.', 'https://via.placeholder.com/600x420?text=Latex+Interior+Crema', 'activo'),
    ('Pisos', 'Ceramica', 'Ceramica de Piso', 'Ceramica de Piso Beige 45x45 cm', 'TerraStone', 'Ceramica para piso de transito residencial.', 'Ceramica de piso color beige en formato 45x45 cm con superficie facil de limpiar para espacios interiores.', 'https://via.placeholder.com/600x420?text=Ceramica+Piso+45x45', 'activo'),
    ('Pisos', 'Ceramica', 'Ceramica de Piso', 'Ceramica de Piso Grafito 60x60 cm', 'PisoSur', 'Ceramica moderna para living y cocina.', 'Ceramica de piso grafito 60x60 cm para zonas comunes con look contemporaneo y buena resistencia al desgaste.', 'https://via.placeholder.com/600x420?text=Ceramica+Piso+60x60', 'activo'),
    ('Pisos', 'Ceramica', 'Ceramica de Muro', 'Ceramica de Muro Blanca 30x60 cm', 'TerraStone', 'Revestimiento ceramico liso para muro.', 'Ceramica blanca brillante 30x60 cm pensada para muros de cocina y bano con facil mantencion.', 'https://via.placeholder.com/600x420?text=Ceramica+Muro+30x60', 'activo'),
    ('Pisos', 'Ceramica', 'Ceramica de Muro', 'Ceramica de Muro Decorada 25x40 cm', 'DecoWall', 'Ceramica decorativa para muro interior.', 'Ceramica decorativa 25x40 cm para muros interiores, ideal para acentos y composiciones en recintos humedos.', 'https://via.placeholder.com/600x420?text=Ceramica+Muro+Decorada', 'activo'),
    ('Pisos', 'Porcelanato', 'Porcelanato Pulido', 'Porcelanato Pulido Marfil 60x60 cm', 'PisoSur', 'Porcelanato pulido de tono neutro.', 'Porcelanato pulido color marfil 60x60 cm con terminacion brillante para proyectos residenciales y comerciales.', 'https://via.placeholder.com/600x420?text=Porcelanato+Marfil', 'activo'),
    ('Pisos', 'Porcelanato', 'Porcelanato Pulido', 'Porcelanato Pulido Gris 80x80 cm', 'TerraStone', 'Porcelanato rectificado de gran formato.', 'Porcelanato pulido gris 80x80 cm para espacios amplios con junta reducida y apariencia continua.', 'https://via.placeholder.com/600x420?text=Porcelanato+Gris+80x80', 'activo'),
    ('Pisos', 'Piedra', 'Piedra Decorativa', 'Piedra Decorativa Pizarra Negra', 'StoneLab', 'Piedra para enchape de muro.', 'Piedra decorativa tipo pizarra negra para revestimiento de muros interiores y exteriores con terminacion natural.', 'https://via.placeholder.com/600x420?text=Piedra+Pizarra+Negra', 'activo'),
    ('Pisos', 'Piedra', 'Piedra Decorativa', 'Piedra Decorativa Rustica Beige', 'StoneLab', 'Piedra ornamental para muros y pilares.', 'Piedra decorativa de tono beige para fachadas, quinchos y proyectos de ambientacion con textura rustica.', 'https://via.placeholder.com/600x420?text=Piedra+Rustica+Beige', 'activo'),
    ('Luces', 'Iluminacion Interior', 'Panel LED', 'Panel LED Embutido 18W Luz Fria', 'LumiPro', 'Panel LED para cielo falso.', 'Panel LED embutido de 18W con luz fria para oficinas, cocinas y espacios interiores que requieren iluminacion uniforme.', 'https://via.placeholder.com/600x420?text=Panel+LED+18W', 'activo'),
    ('Luces', 'Iluminacion Interior', 'Panel LED', 'Panel LED Sobrepuesto 24W Luz Neutra', 'BrightHome', 'Panel LED de superficie para interior.', 'Panel LED sobrepuesto de 24W con tono neutro para renovacion de cielos sin perforacion de estructura.', 'https://via.placeholder.com/600x420?text=Panel+LED+24W', 'activo'),
    ('Luces', 'Iluminacion Exterior', 'Reflector LED', 'Reflector LED Exterior 50W IP65', 'LumiPro', 'Reflector LED para patios y accesos.', 'Reflector LED de 50W con proteccion IP65 para exterior, ideal para patios, fachadas y zonas de carga.', 'https://via.placeholder.com/600x420?text=Reflector+LED+50W', 'activo'),
    ('Luces', 'Iluminacion Exterior', 'Reflector LED', 'Reflector LED Exterior 100W IP65', 'BrightHome', 'Reflector LED de alto flujo luminoso.', 'Reflector LED exterior 100W para areas amplias, estacionamientos y zonas perimetrales con alta demanda de luz.', 'https://via.placeholder.com/600x420?text=Reflector+LED+100W', 'activo'),
    ('Gasfiteria', 'Griferia', 'Llaves Monomando', 'Llave Monomando Lavamanos Cromo', 'AquaFlow', 'Monomando compacto para bano.', 'Llave monomando para lavamanos con terminacion cromada, cartucho ceramico y accionamiento suave.', 'https://via.placeholder.com/600x420?text=Monomando+Lavamanos', 'activo'),
    ('Gasfiteria', 'Griferia', 'Llaves Monomando', 'Llave Monomando Tina Ducha Cromo', 'HydraMix', 'Monomando mural para ducha y tina.', 'Juego monomando para tina ducha con desviador integrado y acabado cromado de uso residencial.', 'https://via.placeholder.com/600x420?text=Monomando+Tina+Ducha', 'activo'),
    ('Gasfiteria', 'Griferia', 'Llaves de Lavaplatos', 'Llave Lavaplatos Cuello Flexible Negra', 'AquaFlow', 'Griferia flexible para cocina.', 'Llave monomando para lavaplatos con cuello flexible color negro, ideal para cocinas de uso intensivo.', 'https://via.placeholder.com/600x420?text=Llave+Lavaplatos+Flexible', 'activo'),
    ('Gasfiteria', 'Griferia', 'Llaves de Lavaplatos', 'Llave Lavaplatos Monomando Cromo', 'HydraMix', 'Llave para cocina de acabado cromado.', 'Llave monomando cromada para lavaplatos con cuello alto y accionamiento lateral para cocinas residenciales.', 'https://via.placeholder.com/600x420?text=Llave+Lavaplatos+Cromo', 'activo'),
    ('Gasfiteria', 'Conexion y Desague', 'Sifones', 'Sifon Lavaplatos PVC 1 1/2"', 'FlowKit', 'Sifon para desague de cocina.', 'Sifon corrugado de PVC para lavaplatos con conexion estandar de 1 1/2 pulgadas, facil de instalar.', 'https://via.placeholder.com/600x420?text=Sifon+PVC+Lavaplatos', 'activo'),
    ('Gasfiteria', 'Conexion y Desague', 'Sifones', 'Sifon Lavamanos Cromado', 'FlowKit', 'Sifon metalico para lavamanos.', 'Sifon cromado tipo botella para lavamanos de bano con buena terminacion visual y conexion estandar.', 'https://via.placeholder.com/600x420?text=Sifon+Lavamanos+Cromado', 'activo'),
    ('Electricidad', 'Interruptores y Enchufes', 'Interruptor Simple', 'Interruptor Simple Blanco 10A', 'ElectroPlus', 'Interruptor embutido de uso residencial.', 'Interruptor simple color blanco de 10A para instalacion embutida en viviendas y pequenos proyectos comerciales.', 'https://via.placeholder.com/600x420?text=Interruptor+Simple+Blanco', 'activo'),
    ('Electricidad', 'Interruptores y Enchufes', 'Interruptor Simple', 'Interruptor Simple Grafito 10A', 'LineaOne', 'Interruptor decorativo de terminacion grafito.', 'Interruptor simple color grafito con placa decorativa y conexion rapida para renovacion de espacios interiores.', 'https://via.placeholder.com/600x420?text=Interruptor+Simple+Grafito', 'activo'),
    ('Electricidad', 'Interruptores y Enchufes', 'Enchufe Doble', 'Enchufe Doble Blanco 10A', 'ElectroPlus', 'Tomacorriente doble para uso interior.', 'Enchufe doble color blanco de 10A para instalacion embutida en recintos residenciales y oficinas.', 'https://via.placeholder.com/600x420?text=Enchufe+Doble+Blanco', 'activo'),
    ('Electricidad', 'Interruptores y Enchufes', 'Enchufe Doble', 'Enchufe Doble USB Blanco', 'LineaOne', 'Enchufe doble con puerto USB integrado.', 'Enchufe doble con cargador USB incorporado para dormitorios, escritorios y zonas de apoyo tecnologico.', 'https://via.placeholder.com/600x420?text=Enchufe+Doble+USB', 'activo'),
    ('Electricidad', 'Canalizacion', 'Tubo Conduit PVC', 'Tubo Conduit PVC 20mm x 3m', 'ElectroPlus', 'Canalizacion rigida para instalaciones electricas.', 'Tubo conduit PVC de 20 mm y 3 metros para canalizacion electrica en obra nueva o remodelacion.', 'https://via.placeholder.com/600x420?text=Tubo+Conduit+20mm', 'activo'),
    ('Electricidad', 'Canalizacion', 'Tubo Conduit PVC', 'Tubo Conduit PVC 25mm x 3m', 'ElectroPlus', 'Tubo de mayor diametro para canalizacion.', 'Tubo conduit PVC de 25 mm y 3 metros para canalizaciones con mayor numero de conductores.', 'https://via.placeholder.com/600x420?text=Tubo+Conduit+25mm', 'activo'),
    ('Seguridad y Acceso', 'Control de Acceso', 'Cerrojo Digital', 'Cerrojo Digital Huella Smart', 'SecureTech', 'Cerrojo digital con lector biometrico.', 'Cerrojo digital para acceso residencial con huella, codigo y llave de respaldo para puertas principales.', 'https://via.placeholder.com/600x420?text=Cerrojo+Digital+Huella', 'activo'),
    ('Seguridad y Acceso', 'Control de Acceso', 'Cerrojo Digital', 'Cerrojo Digital Teclado WiFi', 'SafeHome', 'Cerrojo inteligente con apertura remota.', 'Cerrojo digital con teclado y conectividad WiFi para gestion remota de accesos en vivienda u oficina.', 'https://via.placeholder.com/600x420?text=Cerrojo+Digital+WiFi', 'activo'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Candados', 'Candado Acero Laminado 40mm', 'LockPro', 'Candado de uso general para portones y bodegas.', 'Candado de acero laminado de 40 mm con arco endurecido para uso general en portones, lockers y bodegas.', 'https://via.placeholder.com/600x420?text=Candado+40mm', 'activo'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Candados', 'Candado Intemperie 50mm', 'LockPro', 'Candado reforzado para exterior.', 'Candado de 50 mm con recubrimiento anticorrosivo pensado para cadenas, rejas y ambientes expuestos.', 'https://via.placeholder.com/600x420?text=Candado+50mm', 'activo'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Cerraduras de Sobreponer', 'Cerradura de Sobreponer Derecha', 'SafeHome', 'Cerradura mecanica para puerta principal.', 'Cerradura de sobreponer para mano derecha con cilindro exterior y kit de instalacion para puertas de acceso.', 'https://via.placeholder.com/600x420?text=Cerradura+Derecha', 'activo'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Cerraduras de Sobreponer', 'Cerradura de Sobreponer Izquierda', 'SafeHome', 'Cerradura de sobreponer para mano izquierda.', 'Cerradura de sobreponer para mano izquierda con pestillo reforzado y uso en puertas metalicas o de madera.', 'https://via.placeholder.com/600x420?text=Cerradura+Izquierda', 'activo'),
    ('Construccion', 'Adhesivos', 'Adhesivo Ceramico', 'Adhesivo Ceramico Porcelanato Premium 25kg', 'MasterBond', 'Adhesivo reforzado para porcelanato.', 'Adhesivo ceramico premium para porcelanato y piezas de gran formato con buena adherencia y deslizamiento controlado.', 'https://via.placeholder.com/600x420?text=Adhesivo+Porcelanato+25kg', 'activo'),
    ('Construccion', 'Adhesivos', 'Adhesivo de Montaje', 'Adhesivo de Montaje Transparente 290ml', 'FixAll', 'Adhesivo de montaje de terminacion limpia.', 'Adhesivo de montaje transparente para fijaciones interiores donde se requiere terminacion discreta sobre vidrio, aluminio o PVC.', 'https://via.placeholder.com/600x420?text=Adhesivo+Montaje+Transparente', 'activo'),
    ('Construccion', 'Frague', 'Frague Flexible', 'Frague Flexible Beige 5kg', 'MasterBond', 'Frague de color para terminaciones decorativas.', 'Frague flexible color beige para juntas en ceramicas y porcelanatos con buena trabajabilidad y uniformidad tonal.', 'https://via.placeholder.com/600x420?text=Frague+Flexible+Beige', 'activo'),
    ('Construccion', 'Morteros', 'Mortero de Reparacion', 'Mortero Reparacion Vertical 25kg', 'ObraMix', 'Mortero tixotropico para muros y pilares.', 'Mortero de reparacion para aplicaciones verticales y sobre cabeza con alta adherencia en hormigon y albanileria.', 'https://via.placeholder.com/600x420?text=Mortero+Vertical+25kg', 'activo'),
    ('Pinturas', 'Pintura Exterior', 'Latex Exterior', 'Latex Exterior Texturizado Blanco 25kg', 'PintaPro', 'Latex exterior para fachadas texturadas.', 'Pintura latex exterior de alto espesor para fachadas texturadas y superficies con pequenas imperfecciones.', 'https://via.placeholder.com/600x420?text=Latex+Exterior+Texturizado', 'activo'),
    ('Pinturas', 'Pintura Exterior', 'Impermeabilizante', 'Impermeabilizante Muros Transparente 1 Galon', 'SealTech', 'Proteccion hidrorrepelente para muros.', 'Impermeabilizante transparente para muros exteriores que reduce absorcion de agua sin alterar el color del sustrato.', 'https://via.placeholder.com/600x420?text=Impermeabilizante+Transparente', 'activo'),
    ('Pinturas', 'Pintura Interior', 'Esmalte al Agua', 'Esmalte al Agua Blanco Hueso 1 Galon', 'CasaNova', 'Esmalte interior de tono calido.', 'Esmalte al agua color blanco hueso para interior, de secado rapido y lavado frecuente en superficies expuestas.', 'https://via.placeholder.com/600x420?text=Esmalte+Blanco+Hueso', 'activo'),
    ('Pinturas', 'Pintura Interior', 'Latex Interior', 'Latex Interior Cielos Blanco 1 Galon', 'CasaNova', 'Latex formulado para cielos y yeso.', 'Latex interior especialmente formulado para cielos, volcanita y yeso con buena blancura y cubrimiento uniforme.', 'https://via.placeholder.com/600x420?text=Latex+Interior+Cielos', 'activo'),
    ('Pisos', 'Ceramica', 'Ceramica de Piso', 'Ceramica de Piso Madera 20x120 cm', 'DecoFloor', 'Ceramica tipo madera para piso interior.', 'Ceramica de piso formato tabla con apariencia madera, ideal para living, dormitorios y espacios residenciales.', 'https://via.placeholder.com/600x420?text=Ceramica+Madera+20x120', 'activo'),
    ('Pisos', 'Ceramica', 'Ceramica de Muro', 'Ceramica de Muro Subway Blanca 10x20 cm', 'DecoWall', 'Ceramica biselada para cocinas y banos.', 'Ceramica de muro tipo subway blanca de 10x20 cm para proyectos decorativos con juntas visibles y estilo clasico.', 'https://via.placeholder.com/600x420?text=Ceramica+Subway+10x20', 'activo'),
    ('Pisos', 'Porcelanato', 'Porcelanato Pulido', 'Porcelanato Pulido Arena 60x120 cm', 'DecoFloor', 'Porcelanato de gran formato para alto trafico.', 'Porcelanato pulido color arena en formato 60x120 cm para espacios amplios con look continuo y elegante.', 'https://via.placeholder.com/600x420?text=Porcelanato+60x120', 'activo'),
    ('Pisos', 'Piedra', 'Piedra Decorativa', 'Piedra Decorativa Cuarcita Mix', 'StoneLab', 'Piedra natural para muros decorativos.', 'Piedra decorativa tipo cuarcita mix para enchape de muros, chimeneas y pilares con apariencia natural.', 'https://via.placeholder.com/600x420?text=Piedra+Cuarcita+Mix', 'activo'),
    ('Luces', 'Iluminacion Interior', 'Panel LED', 'Panel LED 36W 60x60 Luz Fria', 'LumiPro', 'Panel LED para oficinas y comercio.', 'Panel LED de 36W formato 60x60 para oficinas, locales comerciales y espacios interiores con iluminacion uniforme.', 'https://via.placeholder.com/600x420?text=Panel+LED+36W+60x60', 'activo'),
    ('Luces', 'Iluminacion Exterior', 'Reflector LED', 'Reflector LED Sensor Movimiento 30W', 'BrightHome', 'Reflector LED con sensor para accesos.', 'Reflector LED de 30W con sensor de movimiento para accesos, patios y zonas de seguridad residencial.', 'https://via.placeholder.com/600x420?text=Reflector+Sensor+30W', 'activo'),
    ('Gasfiteria', 'Griferia', 'Llaves Monomando', 'Llave Monomando Lavaplatos Extraible', 'HydraMix', 'Monomando con ducha extraible para cocina.', 'Llave monomando para cocina con flexible extraible y doble chorro para lavado comodo de ollas y vajilla.', 'https://via.placeholder.com/600x420?text=Monomando+Extraible', 'activo'),
    ('Gasfiteria', 'Griferia', 'Llaves de Lavaplatos', 'Llave Lavaplatos Mural Cromo', 'AquaFlow', 'Griferia mural para cocina tradicional.', 'Llave para lavaplatos de instalacion mural con terminacion cromada para cocinas residenciales y comerciales.', 'https://via.placeholder.com/600x420?text=Llave+Lavaplatos+Mural', 'activo'),
    ('Gasfiteria', 'Conexion y Desague', 'Sifones', 'Sifon Doble Lavaplatos PVC', 'FlowKit', 'Sifon doble para lavaplatos de dos cubetas.', 'Sifon doble de PVC para lavaplatos de dos cubetas, con salida central y facil conexion a desague.', 'https://via.placeholder.com/600x420?text=Sifon+Doble+PVC', 'activo'),
    ('Electricidad', 'Interruptores y Enchufes', 'Interruptor Simple', 'Interruptor Simple Sobrepuesto Blanco', 'ElectroPlus', 'Interruptor para instalaciones a la vista.', 'Interruptor simple sobrepuesto color blanco para instalaciones visibles en talleres, bodegas y ampliaciones.', 'https://via.placeholder.com/600x420?text=Interruptor+Sobrepuesto', 'activo'),
    ('Electricidad', 'Interruptores y Enchufes', 'Enchufe Doble', 'Enchufe Doble Sobrepuesto 10A', 'ElectroPlus', 'Tomacorriente doble para instalacion exterior visible.', 'Enchufe doble sobrepuesto de 10A para instalaciones visibles en talleres, bodegas y zonas de servicio.', 'https://via.placeholder.com/600x420?text=Enchufe+Sobrepuesto', 'activo'),
    ('Electricidad', 'Canalizacion', 'Tubo Conduit PVC', 'Tubo Conduit PVC 32mm x 3m', 'CanalPro', 'Canalizacion para mayor capacidad de cables.', 'Tubo conduit PVC de 32 mm para canalizaciones principales, alimentadores y tramos con varios conductores.', 'https://via.placeholder.com/600x420?text=Tubo+Conduit+32mm', 'activo'),
    ('Seguridad y Acceso', 'Control de Acceso', 'Cerrojo Digital', 'Cerrojo Digital Tarjeta y PIN', 'SecureTech', 'Cerrojo digital para oficina y departamentos.', 'Cerrojo digital con acceso mediante tarjeta, pin y llave mecanica para puertas de departamentos y oficinas.', 'https://via.placeholder.com/600x420?text=Cerrojo+Tarjeta+PIN', 'activo'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Candados', 'Candado Bronce 30mm', 'SafeHome', 'Candado compacto para lockers y gabinetes.', 'Candado de bronce de 30 mm para lockers, muebles y cierres de menor tamano con llave estandar.', 'https://via.placeholder.com/600x420?text=Candado+Bronce+30mm', 'activo'),
    ('Seguridad y Acceso', 'Candados y Cerraduras', 'Cerraduras de Sobreponer', 'Cerradura de Sobreponer Reforzada Negra', 'LockPro', 'Cerradura de mayor seguridad para acceso principal.', 'Cerradura de sobreponer reforzada color negro para puertas de acceso principal con pestillo y cilindro de alta resistencia.', 'https://via.placeholder.com/600x420?text=Cerradura+Reforzada+Negra', 'activo')
),
normalized AS (
  SELECT
    TRIM(categoria_nombre) AS categoria_nombre,
    TRIM(subcategoria_nombre) AS subcategoria_nombre,
    TRIM(familia_nombre) AS familia_nombre,
    TRIM(nombre) AS nombre,
    TRIM(marca) AS marca,
    TRIM(descripcion_corta) AS descripcion_corta,
    TRIM(descripcion_larga) AS descripcion_larga,
    TRIM(imagen_principal_url) AS imagen_principal_url,
    COALESCE(NULLIF(TRIM(estado), ''), 'activo') AS estado
  FROM source_rows
  WHERE TRIM(categoria_nombre) <> ''
    AND TRIM(subcategoria_nombre) <> ''
    AND TRIM(familia_nombre) <> ''
    AND TRIM(nombre) <> ''
    AND TRIM(marca) <> ''
),
source_categories AS (
  SELECT DISTINCT categoria_nombre AS nombre
  FROM normalized
),
existing_categories AS (
  SELECT c.id, c.nombre
  FROM cp_categoria c
  JOIN source_categories s
    ON LOWER(s.nombre) = LOWER(c.nombre)
),
inserted_categories AS (
  INSERT INTO cp_categoria (id, nombre)
  SELECT
    LOWER(
      SUBSTRING(md5('cp_categoria:' || LOWER(s.nombre)) FROM 1 FOR 8) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(s.nombre)) FROM 9 FOR 4) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(s.nombre)) FROM 13 FOR 4) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(s.nombre)) FROM 17 FOR 4) || '-' ||
      SUBSTRING(md5('cp_categoria:' || LOWER(s.nombre)) FROM 21 FOR 12)
    ) AS id,
    s.nombre
  FROM source_categories s
  WHERE NOT EXISTS (
    SELECT 1
    FROM existing_categories e
    WHERE LOWER(e.nombre) = LOWER(s.nombre)
  )
  RETURNING id, nombre
),
resolved_categories AS (
  SELECT id, nombre FROM existing_categories
  UNION ALL
  SELECT id, nombre FROM inserted_categories
),
source_subcategories AS (
  SELECT DISTINCT categoria_nombre, subcategoria_nombre AS nombre
  FROM normalized
),
existing_subcategories AS (
  SELECT s.id, s.categoria_id, s.nombre
  FROM cp_subcategoria s
  JOIN resolved_categories c
    ON c.id = s.categoria_id
  JOIN source_subcategories src
    ON LOWER(src.categoria_nombre) = LOWER(c.nombre)
   AND LOWER(src.nombre) = LOWER(s.nombre)
),
inserted_subcategories AS (
  INSERT INTO cp_subcategoria (id, categoria_id, nombre)
  SELECT
    LOWER(
      SUBSTRING(md5('cp_subcategoria:' || LOWER(c.id) || ':' || LOWER(src.nombre)) FROM 1 FOR 8) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(c.id) || ':' || LOWER(src.nombre)) FROM 9 FOR 4) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(c.id) || ':' || LOWER(src.nombre)) FROM 13 FOR 4) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(c.id) || ':' || LOWER(src.nombre)) FROM 17 FOR 4) || '-' ||
      SUBSTRING(md5('cp_subcategoria:' || LOWER(c.id) || ':' || LOWER(src.nombre)) FROM 21 FOR 12)
    ) AS id,
    c.id AS categoria_id,
    src.nombre
  FROM source_subcategories src
  JOIN resolved_categories c
    ON LOWER(c.nombre) = LOWER(src.categoria_nombre)
  WHERE NOT EXISTS (
    SELECT 1
    FROM existing_subcategories e
    WHERE e.categoria_id = c.id
      AND LOWER(e.nombre) = LOWER(src.nombre)
  )
  RETURNING id, categoria_id, nombre
),
resolved_subcategories AS (
  SELECT id, categoria_id, nombre FROM existing_subcategories
  UNION ALL
  SELECT id, categoria_id, nombre FROM inserted_subcategories
),
source_families AS (
  SELECT DISTINCT categoria_nombre, subcategoria_nombre, familia_nombre AS nombre
  FROM normalized
),
existing_families AS (
  SELECT f.id, f.subcategoria_id, f.nombre
  FROM cp_familia f
  JOIN resolved_subcategories s
    ON s.id = f.subcategoria_id
  JOIN resolved_categories c
    ON c.id = s.categoria_id
  JOIN source_families src
    ON LOWER(src.categoria_nombre) = LOWER(c.nombre)
   AND LOWER(src.subcategoria_nombre) = LOWER(s.nombre)
   AND LOWER(src.nombre) = LOWER(f.nombre)
),
inserted_families AS (
  INSERT INTO cp_familia (id, subcategoria_id, nombre)
  SELECT
    LOWER(
      SUBSTRING(md5('cp_familia:' || LOWER(s.id) || ':' || LOWER(src.nombre)) FROM 1 FOR 8) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(s.id) || ':' || LOWER(src.nombre)) FROM 9 FOR 4) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(s.id) || ':' || LOWER(src.nombre)) FROM 13 FOR 4) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(s.id) || ':' || LOWER(src.nombre)) FROM 17 FOR 4) || '-' ||
      SUBSTRING(md5('cp_familia:' || LOWER(s.id) || ':' || LOWER(src.nombre)) FROM 21 FOR 12)
    ) AS id,
    s.id AS subcategoria_id,
    src.nombre
  FROM source_families src
  JOIN resolved_categories c
    ON LOWER(c.nombre) = LOWER(src.categoria_nombre)
  JOIN resolved_subcategories s
    ON s.categoria_id = c.id
   AND LOWER(s.nombre) = LOWER(src.subcategoria_nombre)
  WHERE NOT EXISTS (
    SELECT 1
    FROM existing_families e
    WHERE e.subcategoria_id = s.id
      AND LOWER(e.nombre) = LOWER(src.nombre)
  )
  RETURNING id, subcategoria_id, nombre
),
resolved_families AS (
  SELECT id, subcategoria_id, nombre FROM existing_families
  UNION ALL
  SELECT id, subcategoria_id, nombre FROM inserted_families
),
resolved AS (
  SELECT
    c.id AS categoria_id,
    s.id AS subcategoria_id,
    f.id AS familia_id,
    n.categoria_nombre,
    n.subcategoria_nombre,
    n.familia_nombre,
    n.nombre,
    n.marca,
    n.descripcion_corta,
    n.descripcion_larga,
    n.imagen_principal_url,
    n.estado
  FROM normalized n
  JOIN resolved_categories c
    ON LOWER(c.nombre) = LOWER(n.categoria_nombre)
  JOIN resolved_subcategories s
    ON s.categoria_id = c.id
   AND LOWER(s.nombre) = LOWER(n.subcategoria_nombre)
  JOIN resolved_families f
    ON f.subcategoria_id = s.id
   AND LOWER(f.nombre) = LOWER(n.familia_nombre)
),
prepared AS (
  SELECT
    LOWER(
      SUBSTRING(md5('cp_producto_maestro:' || LOWER(familia_id) || ':' || LOWER(nombre) || ':' || LOWER(marca)) FROM 1 FOR 8) || '-' ||
      SUBSTRING(md5('cp_producto_maestro:' || LOWER(familia_id) || ':' || LOWER(nombre) || ':' || LOWER(marca)) FROM 9 FOR 4) || '-' ||
      SUBSTRING(md5('cp_producto_maestro:' || LOWER(familia_id) || ':' || LOWER(nombre) || ':' || LOWER(marca)) FROM 13 FOR 4) || '-' ||
      SUBSTRING(md5('cp_producto_maestro:' || LOWER(familia_id) || ':' || LOWER(nombre) || ':' || LOWER(marca)) FROM 17 FOR 4) || '-' ||
      SUBSTRING(md5('cp_producto_maestro:' || LOWER(familia_id) || ':' || LOWER(nombre) || ':' || LOWER(marca)) FROM 21 FOR 12)
    ) AS id,
    categoria_id,
    subcategoria_id,
    familia_id,
    categoria_nombre,
    subcategoria_nombre,
    familia_nombre,
    nombre,
    marca,
    descripcion_corta,
    descripcion_larga,
    imagen_principal_url,
    CASE
      WHEN COALESCE(imagen_principal_url, '') = '' THEN '[]'::jsonb
      ELSE jsonb_build_array(imagen_principal_url)
    END AS galeria_json,
    CASE
      WHEN familia_nombre = 'Adhesivo Ceramico' THEN jsonb_build_object(
        'pesoKg', 25.0,
        'volumenM3', 0.018,
        'unidadesPorPallet', 48,
        'altoCm', 10,
        'anchoCm', 35,
        'largoCm', 50
      )
      WHEN familia_nombre = 'Adhesivo de Montaje' THEN jsonb_build_object(
        'pesoKg', 0.35,
        'volumenM3', 0.0012,
        'unidadesPorPallet', 240,
        'altoCm', 23,
        'anchoCm', 5,
        'largoCm', 5
      )
      WHEN familia_nombre = 'Frague Flexible' THEN jsonb_build_object(
        'pesoKg', 5.0,
        'volumenM3', 0.0045,
        'unidadesPorPallet', 160,
        'altoCm', 8,
        'anchoCm', 22,
        'largoCm', 32
      )
      WHEN familia_nombre = 'Mortero de Reparacion' THEN jsonb_build_object(
        'pesoKg', 25.0,
        'volumenM3', 0.018,
        'unidadesPorPallet', 48,
        'altoCm', 11,
        'anchoCm', 35,
        'largoCm', 50
      )
      WHEN familia_nombre IN ('Latex Exterior', 'Impermeabilizante', 'Esmalte al Agua', 'Latex Interior') THEN jsonb_build_object(
        'pesoKg', CASE
          WHEN LOWER(nombre) LIKE '%20kg%' OR LOWER(nombre) LIKE '%25kg%' THEN 20.0
          ELSE 4.5
        END,
        'volumenM3', CASE
          WHEN LOWER(nombre) LIKE '%20kg%' OR LOWER(nombre) LIKE '%25kg%' THEN 0.018
          ELSE 0.0055
        END,
        'unidadesPorPallet', CASE
          WHEN LOWER(nombre) LIKE '%20kg%' OR LOWER(nombre) LIKE '%25kg%' THEN 36
          ELSE 96
        END,
        'altoCm', CASE
          WHEN LOWER(nombre) LIKE '%20kg%' OR LOWER(nombre) LIKE '%25kg%' THEN 38
          ELSE 20
        END,
        'anchoCm', CASE
          WHEN LOWER(nombre) LIKE '%20kg%' OR LOWER(nombre) LIKE '%25kg%' THEN 30
          ELSE 18
        END,
        'largoCm', CASE
          WHEN LOWER(nombre) LIKE '%20kg%' OR LOWER(nombre) LIKE '%25kg%' THEN 30
          ELSE 18
        END
      )
      WHEN familia_nombre IN ('Ceramica de Piso', 'Ceramica de Muro', 'Porcelanato Pulido', 'Piedra Decorativa') THEN jsonb_build_object(
        'pesoKg', CASE
          WHEN familia_nombre = 'Piedra Decorativa' THEN 22.0
          WHEN familia_nombre = 'Porcelanato Pulido' THEN 30.0
          WHEN familia_nombre = 'Ceramica de Piso' THEN 24.0
          ELSE 18.0
        END,
        'volumenM3', CASE
          WHEN familia_nombre = 'Piedra Decorativa' THEN 0.015
          WHEN familia_nombre = 'Porcelanato Pulido' THEN 0.018
          WHEN familia_nombre = 'Ceramica de Piso' THEN 0.014
          ELSE 0.011
        END,
        'unidadesPorPallet', CASE
          WHEN familia_nombre = 'Piedra Decorativa' THEN 40
          WHEN familia_nombre = 'Porcelanato Pulido' THEN 32
          WHEN familia_nombre = 'Ceramica de Piso' THEN 48
          ELSE 56
        END,
        'altoCm', 12,
        'anchoCm', 62,
        'largoCm', CASE
          WHEN LOWER(nombre) LIKE '%20x120%' THEN 122
          WHEN LOWER(nombre) LIKE '%60x120%' THEN 122
          WHEN LOWER(nombre) LIKE '%80x80%' THEN 82
          WHEN LOWER(nombre) LIKE '%60x60%' THEN 62
          WHEN LOWER(nombre) LIKE '%45x45%' THEN 47
          WHEN LOWER(nombre) LIKE '%30x60%' THEN 62
          WHEN LOWER(nombre) LIKE '%25x40%' THEN 42
          WHEN LOWER(nombre) LIKE '%10x20%' THEN 22
          ELSE 62
        END
      )
      WHEN familia_nombre = 'Panel LED' THEN jsonb_build_object(
        'pesoKg', CASE WHEN LOWER(nombre) LIKE '%60x60%' THEN 2.4 ELSE 1.2 END,
        'volumenM3', CASE WHEN LOWER(nombre) LIKE '%60x60%' THEN 0.0085 ELSE 0.0040 END,
        'unidadesPorPallet', 120,
        'altoCm', 6,
        'anchoCm', CASE WHEN LOWER(nombre) LIKE '%60x60%' THEN 62 ELSE 32 END,
        'largoCm', CASE WHEN LOWER(nombre) LIKE '%60x60%' THEN 62 ELSE 32 END
      )
      WHEN familia_nombre = 'Reflector LED' THEN jsonb_build_object(
        'pesoKg', CASE
          WHEN LOWER(nombre) LIKE '%100w%' THEN 3.2
          WHEN LOWER(nombre) LIKE '%50w%' THEN 1.8
          ELSE 1.4
        END,
        'volumenM3', CASE
          WHEN LOWER(nombre) LIKE '%100w%' THEN 0.0048
          WHEN LOWER(nombre) LIKE '%50w%' THEN 0.0034
          ELSE 0.0028
        END,
        'unidadesPorPallet', 180,
        'altoCm', 12,
        'anchoCm', 24,
        'largoCm', 28
      )
      WHEN familia_nombre IN ('Llaves Monomando', 'Llaves de Lavaplatos') THEN jsonb_build_object(
        'pesoKg', CASE
          WHEN LOWER(nombre) LIKE '%extraible%' THEN 2.3
          WHEN LOWER(nombre) LIKE '%tina%' OR LOWER(nombre) LIKE '%ducha%' THEN 1.9
          ELSE 1.4
        END,
        'volumenM3', 0.0065,
        'unidadesPorPallet', 96,
        'altoCm', 9,
        'anchoCm', 24,
        'largoCm', 38
      )
      WHEN familia_nombre = 'Sifones' THEN jsonb_build_object(
        'pesoKg', CASE
          WHEN LOWER(nombre) LIKE '%cromado%' THEN 0.7
          ELSE 0.35
        END,
        'volumenM3', 0.0025,
        'unidadesPorPallet', 220,
        'altoCm', 10,
        'anchoCm', 18,
        'largoCm', 28
      )
      WHEN familia_nombre IN ('Interruptor Simple', 'Enchufe Doble') THEN jsonb_build_object(
        'pesoKg', 0.12,
        'volumenM3', 0.00035,
        'unidadesPorPallet', 1200,
        'altoCm', 4,
        'anchoCm', 8,
        'largoCm', 12
      )
      WHEN familia_nombre = 'Tubo Conduit PVC' THEN jsonb_build_object(
        'pesoKg', CASE
          WHEN LOWER(nombre) LIKE '%32mm%' THEN 3.8
          WHEN LOWER(nombre) LIKE '%25mm%' THEN 2.6
          ELSE 1.9
        END,
        'volumenM3', CASE
          WHEN LOWER(nombre) LIKE '%32mm%' THEN 0.0105
          WHEN LOWER(nombre) LIKE '%25mm%' THEN 0.0088
          ELSE 0.0071
        END,
        'unidadesPorPallet', 180,
        'altoCm', 4,
        'anchoCm', 4,
        'largoCm', 300
      )
      WHEN familia_nombre = 'Cerrojo Digital' THEN jsonb_build_object(
        'pesoKg', 1.9,
        'volumenM3', 0.0052,
        'unidadesPorPallet', 72,
        'altoCm', 10,
        'anchoCm', 22,
        'largoCm', 32
      )
      WHEN familia_nombre = 'Candados' THEN jsonb_build_object(
        'pesoKg', CASE
          WHEN LOWER(nombre) LIKE '%50mm%' THEN 0.62
          WHEN LOWER(nombre) LIKE '%40mm%' THEN 0.44
          ELSE 0.28
        END,
        'volumenM3', 0.0008,
        'unidadesPorPallet', 480,
        'altoCm', 4,
        'anchoCm', 8,
        'largoCm', 12
      )
      WHEN familia_nombre = 'Cerraduras de Sobreponer' THEN jsonb_build_object(
        'pesoKg', 1.25,
        'volumenM3', 0.0042,
        'unidadesPorPallet', 96,
        'altoCm', 8,
        'anchoCm', 18,
        'largoCm', 28
      )
      ELSE jsonb_build_object(
        'pesoKg', 1.0,
        'volumenM3', 0.001,
        'unidadesPorPallet', 100,
        'altoCm', 10,
        'anchoCm', 10,
        'largoCm', 10
      )
    END AS variables_logisticas_json,
    estado,
    to_char(timezone('utc', now()), 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"') AS creado_en
  FROM resolved
)
SELECT
  p.id,
  p.categoria_id,
  p.subcategoria_id,
  p.familia_id,
  p.nombre,
  p.marca,
  p.descripcion_corta,
  p.descripcion_larga,
  p.imagen_principal_url,
  p.galeria_json,
  p.variables_logisticas_json,
  p.estado,
  p.creado_en
FROM prepared p;

DO $$
BEGIN
  IF to_regclass('public.cp_atributo_producto_maestro') IS NOT NULL THEN
    DELETE FROM cp_atributo_producto_maestro
    WHERE producto_maestro_id IN (
      SELECT existing.id
      FROM cp_producto_maestro existing
      LEFT JOIN tmp_cp_producto_maestro_seed seed
        ON seed.id = existing.id
      WHERE seed.id IS NULL
    );
  END IF;
END $$;

DO $$
BEGIN
  IF to_regclass('public.cp_producto_ferreteria') IS NOT NULL THEN
    DELETE FROM cp_producto_ferreteria
    WHERE producto_maestro_id IN (
      SELECT existing.id
      FROM cp_producto_maestro existing
      LEFT JOIN tmp_cp_producto_maestro_seed seed
        ON seed.id = existing.id
      WHERE seed.id IS NULL
    );
  END IF;
END $$;

DO $$
BEGIN
  IF to_regclass('public.cp_solicitud_creacion_producto') IS NOT NULL THEN
    UPDATE cp_solicitud_creacion_producto
       SET producto_maestro_sugerido_id = NULL
     WHERE producto_maestro_sugerido_id IN (
       SELECT existing.id
       FROM cp_producto_maestro existing
       LEFT JOIN tmp_cp_producto_maestro_seed seed
         ON seed.id = existing.id
       WHERE seed.id IS NULL
     );
  END IF;
END $$;

DELETE FROM cp_producto_maestro
WHERE id IN (
  SELECT existing.id
  FROM cp_producto_maestro existing
  LEFT JOIN tmp_cp_producto_maestro_seed seed
    ON seed.id = existing.id
  WHERE seed.id IS NULL
);

INSERT INTO cp_producto_maestro (
  id,
  categoria_id,
  subcategoria_id,
  familia_id,
  nombre,
  marca,
  descripcion_corta,
  descripcion_larga,
  imagen_principal_url,
  galeria_json,
  variables_logisticas_json,
  estado,
  creado_en
)
SELECT
  p.id,
  p.categoria_id,
  p.subcategoria_id,
  p.familia_id,
  p.nombre,
  p.marca,
  p.descripcion_corta,
  p.descripcion_larga,
  p.imagen_principal_url,
  p.galeria_json,
  p.variables_logisticas_json,
  p.estado,
  p.creado_en
FROM tmp_cp_producto_maestro_seed p
ON CONFLICT (id) DO UPDATE
SET
  categoria_id = EXCLUDED.categoria_id,
  subcategoria_id = EXCLUDED.subcategoria_id,
  familia_id = EXCLUDED.familia_id,
  nombre = EXCLUDED.nombre,
  marca = EXCLUDED.marca,
  descripcion_corta = EXCLUDED.descripcion_corta,
  descripcion_larga = EXCLUDED.descripcion_larga,
  imagen_principal_url = EXCLUDED.imagen_principal_url,
  galeria_json = EXCLUDED.galeria_json,
  variables_logisticas_json = EXCLUDED.variables_logisticas_json,
  estado = EXCLUDED.estado;

DROP TABLE IF EXISTS tmp_cp_producto_maestro_seed;
