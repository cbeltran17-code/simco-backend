-- Generado a partir de core/mock/seed-data.ts del frontend. Solo perfiles dev y test.

INSERT INTO usuarios (id, nombre, email, password_hash, rol, activo) VALUES
  ('u1', 'Carlos Mendoza', 'admin@simco.pe', '$2a$10$B94FHvT00t2BHDxwxUl6suwkbqxePjBT2DlkLs/4pRrbfbhxK4HDq', 'ADMIN', true),
  ('u2', 'Rosa Huanca', 'juez@simco.pe', '$2a$10$SW7WsP0kuaZ1vQwTgYrLyulaeQ84FTTpaQHvQn3MqhsqPT4osNAFu', 'JUEZ', true),
  ('u3', 'Miguel Quispe', 'org@simco.pe', '$2a$10$xeXjM4T9HIUaxU.6/EGtIub5ruZz0R.yAccVQWPFaPHxYgueUTM.y', 'ORGANIZADOR', true)
ON CONFLICT DO NOTHING;

INSERT INTO eventos (id, nombre, fecha, lugar, descripcion, edad_minima, activo, prefijo_numero, ultimo_numero) VALUES
  ('ev1', 'III Copa Laguna de Paca', '2026-11-15', 'Laguna de Paca, Junín, Perú', 'Tercera edición de la Copa de Natación en Aguas Abiertas Laguna de Paca.', 12, true, 'LP26', 24)
ON CONFLICT DO NOTHING;

INSERT INTO distancias (id, evento_id, nombre, metros) VALUES
  ('d1k', 'ev1', '1 km', 1000),
  ('d3k', 'ev1', '3 km', 3000),
  ('d5k', 'ev1', '5 km', 5000)
ON CONFLICT DO NOTHING;

INSERT INTO modalidades (id, evento_id, nombre, descripcion, orden) VALUES
  ('comp', 'ev1', 'Competitiva', 'Con cronometraje y clasificación oficial.', 1),
  ('rec', 'ev1', 'Recreativa', 'Participación libre, sin clasificación.', 2)
ON CONFLICT DO NOTHING;

INSERT INTO categorias (id, evento_id, nombre, edad_min, edad_max) VALUES
  ('c12', 'ev1', '12-15 años', 12, 15),
  ('c16', 'ev1', '16-19 años', 16, 19),
  ('c20', 'ev1', '20-29 años', 20, 29),
  ('c30', 'ev1', '30-39 años', 30, 39),
  ('c40', 'ev1', '40-49 años', 40, 49),
  ('c50', 'ev1', '50-59 años', 50, 59),
  ('c60', 'ev1', '60-69 años', 60, 69),
  ('c70', 'ev1', '70+ años', 70, NULL)
ON CONFLICT DO NOTHING;

INSERT INTO configuracion_cupos (id, evento_id, distancia_id, modalidad_id, categoria_id, cupo_maximo) VALUES
  ('cq-d1k-comp-c12', 'ev1', 'd1k', 'comp', 'c12', 10),
  ('cq-d1k-comp-c16', 'ev1', 'd1k', 'comp', 'c16', 10),
  ('cq-d1k-comp-c20', 'ev1', 'd1k', 'comp', 'c20', 10),
  ('cq-d1k-comp-c30', 'ev1', 'd1k', 'comp', 'c30', 10),
  ('cq-d1k-comp-c40', 'ev1', 'd1k', 'comp', 'c40', 10),
  ('cq-d1k-comp-c50', 'ev1', 'd1k', 'comp', 'c50', 10),
  ('cq-d1k-comp-c60', 'ev1', 'd1k', 'comp', 'c60', 10),
  ('cq-d1k-comp-c70', 'ev1', 'd1k', 'comp', 'c70', 10),
  ('cq-d1k-rec-c12', 'ev1', 'd1k', 'rec', 'c12', 10),
  ('cq-d1k-rec-c16', 'ev1', 'd1k', 'rec', 'c16', 10),
  ('cq-d1k-rec-c20', 'ev1', 'd1k', 'rec', 'c20', 10),
  ('cq-d1k-rec-c30', 'ev1', 'd1k', 'rec', 'c30', 10),
  ('cq-d1k-rec-c40', 'ev1', 'd1k', 'rec', 'c40', 10),
  ('cq-d1k-rec-c50', 'ev1', 'd1k', 'rec', 'c50', 10),
  ('cq-d1k-rec-c60', 'ev1', 'd1k', 'rec', 'c60', 10),
  ('cq-d1k-rec-c70', 'ev1', 'd1k', 'rec', 'c70', 10),
  ('cq-d3k-comp-c16', 'ev1', 'd3k', 'comp', 'c16', 8),
  ('cq-d3k-comp-c20', 'ev1', 'd3k', 'comp', 'c20', 4),
  ('cq-d3k-comp-c30', 'ev1', 'd3k', 'comp', 'c30', 8),
  ('cq-d3k-comp-c40', 'ev1', 'd3k', 'comp', 'c40', 8),
  ('cq-d3k-comp-c50', 'ev1', 'd3k', 'comp', 'c50', 8),
  ('cq-d3k-comp-c60', 'ev1', 'd3k', 'comp', 'c60', 8),
  ('cq-d3k-comp-c70', 'ev1', 'd3k', 'comp', 'c70', 8),
  ('cq-d3k-rec-c16', 'ev1', 'd3k', 'rec', 'c16', 8),
  ('cq-d3k-rec-c20', 'ev1', 'd3k', 'rec', 'c20', 8),
  ('cq-d3k-rec-c30', 'ev1', 'd3k', 'rec', 'c30', 8),
  ('cq-d3k-rec-c40', 'ev1', 'd3k', 'rec', 'c40', 8),
  ('cq-d3k-rec-c50', 'ev1', 'd3k', 'rec', 'c50', 8),
  ('cq-d3k-rec-c60', 'ev1', 'd3k', 'rec', 'c60', 8),
  ('cq-d3k-rec-c70', 'ev1', 'd3k', 'rec', 'c70', 8),
  ('cq-d5k-comp-c20', 'ev1', 'd5k', 'comp', 'c20', 6),
  ('cq-d5k-comp-c30', 'ev1', 'd5k', 'comp', 'c30', 2),
  ('cq-d5k-comp-c40', 'ev1', 'd5k', 'comp', 'c40', 6),
  ('cq-d5k-comp-c50', 'ev1', 'd5k', 'comp', 'c50', 6),
  ('cq-d5k-comp-c60', 'ev1', 'd5k', 'comp', 'c60', 6)
ON CONFLICT DO NOTHING;

INSERT INTO clubes (id, evento_id, nombre, nombre_normalizado) VALUES
  ('cl1', 'ev1', 'Club Huancayo Aqua', 'club huancayo aqua'),
  ('cl2', 'ev1', 'Natación Paca', 'natacion paca'),
  ('cl3', 'ev1', 'Club Lima Aqua', 'club lima aqua'),
  ('cl4', 'ev1', 'Masters Junín', 'masters junin'),
  ('cl5', 'ev1', 'Club Tarma', 'club tarma'),
  ('cl6', 'ev1', 'Delfines de Jauja', 'delfines de jauja'),
  ('cl7', 'ev1', 'Club Acuático Satipo', 'club acuatico satipo')
ON CONFLICT DO NOTHING;

INSERT INTO participantes (id, evento_id, dni, nombres, apellidos, fecha_nacimiento, genero, email, telefono, club_id, talla_camiseta, nacionalidad) VALUES
  ('p01', 'ev1', '72341856', 'Luis', 'Vargas Torres', '2008-03-12', 'MASCULINO', 'luis.p01@correo.com', '965814327', 'cl1', 'M', NULL),
  ('p02', 'ev1', '73892011', 'Sofía', 'Palomino Ccari', '2007-08-22', 'FEMENINO', 'sofia.p02@correo.com', '911029837', 'cl2', 'S', NULL),
  ('p03', 'ev1', '74561239', 'Diego', 'Quispe Flores', '2008-11-05', 'MASCULINO', 'diego.p03@correo.com', '993216547', NULL, 'L', NULL),
  ('p04', 'ev1', '75123890', 'Ana', 'Huanca Ramos', '2007-05-18', 'FEMENINO', 'ana.p04@correo.com', '909832157', 'cl3', 'S', NULL),
  ('p05', 'ev1', '76432017', 'Rodrigo', 'Castro Mendoza', '2008-01-30', 'MASCULINO', 'rodrigo.p05@correo.com', '971023467', 'cl1', 'M', NULL),
  ('p06', 'ev1', '77890345', 'Valentina', 'Limachi Condori', '2007-12-14', 'FEMENINO', 'valentina.p06@correo.com', '954309877', NULL, 'XS', 'Boliviana'),
  ('p07', 'ev1', '78234561', 'Sebastián', 'Morales Pinto', '2004-04-20', 'MASCULINO', 'sebastian.p07@correo.com', '916543287', 'cl4', 'L', NULL),
  ('p08', 'ev1', '79012378', 'Camila', 'Reyes Ochoa', '2005-09-07', 'FEMENINO', 'camila.p08@correo.com', '987321097', 'cl4', 'M', NULL),
  ('p09', 'ev1', '70123456', 'Andrés', 'Soto García', '2003-07-15', 'MASCULINO', 'andres.p09@correo.com', '965432107', NULL, 'XL', NULL),
  ('p10', 'ev1', '71234567', 'Lucía', 'Ríos Tapia', '2006-02-28', 'FEMENINO', 'lucia.p10@correo.com', '976543217', 'cl2', 'S', NULL),
  ('p11', 'ev1', '72893011', 'Felipe', 'Navarro Cruz', '2008-06-10', 'MASCULINO', 'felipe.p11@correo.com', '911039827', 'cl5', 'M', NULL),
  ('p12', 'ev1', '73456789', 'Daniela', 'Espinoza Vera', '2007-10-03', 'FEMENINO', 'daniela.p12@correo.com', '998765437', 'cl5', 'M', NULL),
  ('p13', 'ev1', '74100213', 'Mateo', 'Salazar Rivera', '2014-11-15', 'MASCULINO', 'mateo.p13@correo.com', '931200147', 'cl6', 'S', NULL),
  ('p14', 'ev1', '75210324', 'Valeria', 'Huamán Soto', '2010-11-16', 'FEMENINO', 'valeria.p14@correo.com', '942301257', 'cl6', 'S', NULL),
  ('p15', 'ev1', '76320435', 'Jorge', 'Paredes Lazo', '1994-05-02', 'MASCULINO', 'jorge.p15@correo.com', '953402367', 'cl3', 'L', NULL),
  ('p16', 'ev1', '77430546', 'Mariela', 'Ccopa Yauri', '1991-09-19', 'FEMENINO', 'mariela.p16@correo.com', '964503477', 'cl1', 'M', NULL),
  ('p17', 'ev1', '78540657', 'Héctor', 'Alcántara Meza', '1983-03-25', 'MASCULINO', 'hector.p17@correo.com', '975604587', 'cl7', 'XL', NULL),
  ('p18', 'ev1', '79650768', 'Patricia', 'Bendezú Rojas', '1978-12-08', 'FEMENINO', 'patricia.p18@correo.com', '986705697', NULL, 'M', NULL),
  ('p19', 'ev1', '70760879', 'Raúl', 'Cárdenas Ponce', '1971-06-14', 'MASCULINO', 'raul.p19@correo.com', '997806707', 'cl7', 'L', NULL),
  ('p20', 'ev1', '71870981', 'Elena', 'Tello Arana', '1966-01-30', 'FEMENINO', 'elena.p20@correo.com', '918907817', 'cl4', 'M', NULL),
  ('p21', 'ev1', '72981092', 'Víctor', 'Maldonado Gil', '1956-11-15', 'MASCULINO', 'victor.p21@correo.com', '929018927', 'cl4', 'XXL', NULL),
  ('p22', 'ev1', '73091203', 'Gladys', 'Orihuela Pari', '1958-02-10', 'FEMENINO', 'gladys.p22@correo.com', '930219037', 'cl2', 'S', NULL),
  ('p23', 'ev1', '74201314', 'Iván', 'Solís Bravo', '1999-08-30', 'MASCULINO', 'ivan.p23@correo.com', '941310247', 'cl3', 'M', NULL),
  ('p24', 'ev1', '75311425', 'Rocío', 'Camargo Lima', '1996-04-11', 'FEMENINO', 'rocio.p24@correo.com', '952411357', 'cl6', 'S', NULL)
ON CONFLICT DO NOTHING;

INSERT INTO inscripciones (id, evento_id, numero_inscripcion, participante_id, distancia_id, modalidad_id, categoria_id, estado, motivo_rechazo, fecha_inscripcion, fecha_revision, revisado_por_id) VALUES
  ('i01', 'ev1', 'LP26-0001', 'p01', 'd1k', 'comp', 'c16', 'APROBADA', NULL, '2026-10-01T14:20:00.000Z', '2026-10-02T14:20:00.000Z', 'u1'),
  ('i02', 'ev1', 'LP26-0002', 'p02', 'd1k', 'comp', 'c16', 'APROBADA', NULL, '2026-10-01T15:05:00.000Z', '2026-10-02T15:05:00.000Z', 'u1'),
  ('i03', 'ev1', 'LP26-0003', 'p03', 'd1k', 'rec', 'c16', 'APROBADA', NULL, '2026-10-02T09:40:00.000Z', '2026-10-03T09:40:00.000Z', 'u1'),
  ('i04', 'ev1', 'LP26-0004', 'p04', 'd3k', 'comp', 'c16', 'APROBADA', NULL, '2026-10-02T11:10:00.000Z', '2026-10-03T11:10:00.000Z', 'u1'),
  ('i05', 'ev1', 'LP26-0005', 'p05', 'd3k', 'comp', 'c16', 'APROBADA', NULL, '2026-10-03T08:30:00.000Z', '2026-10-04T08:30:00.000Z', 'u1'),
  ('i06', 'ev1', 'LP26-0006', 'p06', 'd1k', 'comp', 'c16', 'EN_REVISION', NULL, '2026-10-05T16:45:00.000Z', NULL, NULL),
  ('i07', 'ev1', 'LP26-0007', 'p07', 'd3k', 'comp', 'c20', 'APROBADA', NULL, '2026-10-04T10:00:00.000Z', '2026-10-05T10:00:00.000Z', 'u1'),
  ('i08', 'ev1', 'LP26-0008', 'p08', 'd1k', 'rec', 'c20', 'APROBADA', NULL, '2026-10-04T12:30:00.000Z', '2026-10-05T12:30:00.000Z', 'u1'),
  ('i09', 'ev1', 'LP26-0009', 'p09', 'd3k', 'comp', 'c20', 'APROBADA', NULL, '2026-10-06T09:15:00.000Z', '2026-10-07T09:15:00.000Z', 'u1'),
  ('i10', 'ev1', 'LP26-0010', 'p10', 'd3k', 'rec', 'c20', 'EN_REVISION', NULL, '2026-10-07T18:00:00.000Z', NULL, NULL),
  ('i11', 'ev1', 'LP26-0011', 'p11', 'd1k', 'comp', 'c16', 'PENDIENTE_PAGO', NULL, '2026-10-08T13:10:00.000Z', NULL, NULL),
  ('i12', 'ev1', 'LP26-0012', 'p12', 'd3k', 'comp', 'c16', 'RECHAZADA', 'El monto del recibo no coincide con la cuota de inscripción.', '2026-10-08T17:25:00.000Z', '2026-10-09T17:25:00.000Z', 'u1'),
  ('i13', 'ev1', 'LP26-0013', 'p13', 'd1k', 'rec', 'c12', 'EN_REVISION', NULL, '2026-10-10T10:20:00.000Z', NULL, NULL),
  ('i14', 'ev1', 'LP26-0014', 'p14', 'd1k', 'comp', 'c12', 'PENDIENTE_PAGO', NULL, '2026-10-11T09:00:00.000Z', NULL, NULL),
  ('i15', 'ev1', 'LP26-0015', 'p15', 'd5k', 'comp', 'c30', 'APROBADA', NULL, '2026-10-12T11:45:00.000Z', '2026-10-13T11:45:00.000Z', 'u1'),
  ('i16', 'ev1', 'LP26-0016', 'p16', 'd5k', 'comp', 'c30', 'EN_REVISION', NULL, '2026-10-13T15:30:00.000Z', NULL, NULL),
  ('i17', 'ev1', 'LP26-0017', 'p17', 'd3k', 'comp', 'c40', 'APROBADA', NULL, '2026-10-14T08:50:00.000Z', '2026-10-15T08:50:00.000Z', 'u1'),
  ('i18', 'ev1', 'LP26-0018', 'p18', 'd3k', 'rec', 'c40', 'PENDIENTE_PAGO', NULL, '2026-10-15T19:10:00.000Z', NULL, NULL),
  ('i19', 'ev1', 'LP26-0019', 'p19', 'd5k', 'comp', 'c50', 'APROBADA', NULL, '2026-10-16T10:35:00.000Z', '2026-10-17T10:35:00.000Z', 'u1'),
  ('i20', 'ev1', 'LP26-0020', 'p20', 'd3k', 'rec', 'c60', 'RECHAZADA', 'El recibo es ilegible. Adjunta una foto más nítida o el PDF original.', '2026-10-17T14:05:00.000Z', '2026-10-18T14:05:00.000Z', 'u1'),
  ('i21', 'ev1', 'LP26-0021', 'p21', 'd1k', 'rec', 'c70', 'APROBADA', NULL, '2026-10-18T09:25:00.000Z', '2026-10-19T09:25:00.000Z', 'u1'),
  ('i22', 'ev1', 'LP26-0022', 'p22', 'd1k', 'rec', 'c60', 'EN_REVISION', NULL, '2026-10-19T16:00:00.000Z', NULL, NULL),
  ('i23', 'ev1', 'LP26-0023', 'p23', 'd3k', 'comp', 'c20', 'EN_REVISION', NULL, '2026-10-20T12:15:00.000Z', NULL, NULL),
  ('i24', 'ev1', 'LP26-0024', 'p24', 'd3k', 'rec', 'c30', 'PENDIENTE_PAGO', NULL, '2026-10-21T17:40:00.000Z', NULL, NULL)
ON CONFLICT DO NOTHING;

INSERT INTO recibos (id, evento_id, inscripcion_id, nombre_archivo, tipo_mime, tamano_bytes, clave, fecha_carga) VALUES
  ('r-i01', 'ev1', 'i01', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-01T14:20:00.000Z'),
  ('r-i02', 'ev1', 'i02', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-01T15:05:00.000Z'),
  ('r-i03', 'ev1', 'i03', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-02T09:40:00.000Z'),
  ('r-i04', 'ev1', 'i04', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-02T11:10:00.000Z'),
  ('r-i05', 'ev1', 'i05', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-03T08:30:00.000Z'),
  ('r-i06', 'ev1', 'i06', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-05T16:45:00.000Z'),
  ('r-i07', 'ev1', 'i07', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-04T10:00:00.000Z'),
  ('r-i08', 'ev1', 'i08', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-04T12:30:00.000Z'),
  ('r-i09', 'ev1', 'i09', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-06T09:15:00.000Z'),
  ('r-i10', 'ev1', 'i10', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-07T18:00:00.000Z'),
  ('r-i12', 'ev1', 'i12', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-08T17:25:00.000Z'),
  ('r-i13', 'ev1', 'i13', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-10T10:20:00.000Z'),
  ('r-i15', 'ev1', 'i15', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-12T11:45:00.000Z'),
  ('r-i16', 'ev1', 'i16', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-13T15:30:00.000Z'),
  ('r-i17', 'ev1', 'i17', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-14T08:50:00.000Z'),
  ('r-i19', 'ev1', 'i19', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-16T10:35:00.000Z'),
  ('r-i20', 'ev1', 'i20', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-17T14:05:00.000Z'),
  ('r-i21', 'ev1', 'i21', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-18T09:25:00.000Z'),
  ('r-i22', 'ev1', 'i22', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-19T16:00:00.000Z'),
  ('r-i23', 'ev1', 'i23', 'recibo-demo.svg', 'image/svg+xml', 2355, 'demo/recibo-demo.svg', '2026-10-20T12:15:00.000Z')
ON CONFLICT DO NOTHING;

INSERT INTO dispositivos_gps (id, evento_id, codigo, modelo, bateria, estado) VALUES
  ('gps01', 'ev1', 'GPS-001', 'AquaTrack Pro X1', 95, 'ASIGNADO'),
  ('gps02', 'ev1', 'GPS-002', 'AquaTrack Pro X1', 88, 'ASIGNADO'),
  ('gps03', 'ev1', 'GPS-003', 'AquaTrack Pro X1', 100, 'DISPONIBLE'),
  ('gps04', 'ev1', 'GPS-004', 'SwimNav Lite 3', 72, 'DISPONIBLE'),
  ('gps05', 'ev1', 'GPS-005', 'SwimNav Lite 3', 65, 'DISPONIBLE'),
  ('gps06', 'ev1', 'GPS-006', 'AquaTrack Pro X1', 90, 'DISPONIBLE'),
  ('gps07', 'ev1', 'GPS-007', 'SwimNav Lite 3', 45, 'MANTENIMIENTO'),
  ('gps08', 'ev1', 'GPS-008', 'AquaTrack Pro X1', 99, 'ASIGNADO')
ON CONFLICT DO NOTHING;

INSERT INTO asignaciones (id, evento_id, participante_id, dispositivo_id, fecha_asignacion, activa) VALUES
  ('a01', 'ev1', 'p01', 'gps01', '2026-10-10', true),
  ('a02', 'ev1', 'p03', 'gps02', '2026-10-10', true),
  ('a03', 'ev1', 'p05', 'gps08', '2026-10-11', true)
ON CONFLICT DO NOTHING;
