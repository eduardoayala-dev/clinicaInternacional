SET NAMES utf8mb4;
SET time_zone = '-05:00';

INSERT INTO usuario(id_usuario,nombres,apellidos,email,password_hash,rol,activo) VALUES
(9001,'Camila','Rojas Prueba','paciente.e2e@example.test','HASH_E2E','PACIENTE',1),
(9002,'Mateo','Salazar Prueba','paciente.movil.e2e@example.test','HASH_E2E','PACIENTE',1),
(9003,'Lucía','Vargas Prueba','paciente.responsive.e2e@example.test','HASH_E2E','PACIENTE',1),
(9010,'Valeria','Medina Prueba','medico.e2e@example.test','HASH_E2E','MEDICO',1),
(9011,'Admisión','Prueba Local','admision.e2e@example.test','HASH_E2E','PERSONAL_ADMINISTRATIVO',1),
(9012,'Administrador','Prueba Local','admin.e2e@example.test','HASH_E2E','ADMINISTRADOR',1);

INSERT INTO paciente(id_paciente,id_usuario,dni,fecha_nacimiento,telefono,direccion,canal_aviso,sede_preferida,tipo_cobertura) VALUES
(9001,9001,'99009901','1995-04-12','900000001','Dirección de prueba','CORREO','Sede San Borja','PARTICULAR'),
(9002,9002,'99009902','1994-05-13','900000002','Dirección de prueba','CORREO','Sede San Borja','PARTICULAR'),
(9003,9003,'99009903','1993-06-14','900000003','Dirección de prueba','CORREO','Sede San Borja','PARTICULAR');

INSERT INTO medico(id_medico,id_usuario,cmp,id_especialidad,id_sede,estado)
VALUES(9001,9010,'E2E9001',1,1,'ACTIVO');
INSERT INTO personal_administrativo(id_personal,id_usuario,id_sede,codigo_empleado,cargo)
VALUES(9001,9011,1,'E2E-ADM','Admisión');
INSERT INTO administrador(id_administrador,id_usuario,estado) VALUES(9001,9012,'ACTIVO');
INSERT INTO motivo_cita(id_motivo,id_especialidad,descripcion,estado)
VALUES(9001,1,'Evaluación cardiológica de control','ACTIVO');
INSERT INTO disponibilidad(id_medico,id_sede,fecha,hora_inicio,hora_fin,duracion_minutos,estado)
VALUES(9001,1,DATE_ADD(CURDATE(),INTERVAL 2 DAY),'08:00:00','12:00:00',30,'PUBLICADO');
