-- Actualización de roles: nombres en español + permisos desde XML
-- Para ejecutar: Admin > Herramientas > Ejecutar script > seleccionar este archivo
-- O ejecutar vía BatchSentenceResource en la aplicación
UPDATE roles SET name = 'Administrador', permissions = $FILE{/com/unicenta/pos/templates/Role.Administrator.xml} WHERE id = '0';
UPDATE roles SET name = 'Gerente', permissions = $FILE{/com/unicenta/pos/templates/Role.Manager.xml} WHERE id = '1';
UPDATE roles SET name = 'Empleado', permissions = $FILE{/com/unicenta/pos/templates/Role.Employee.xml} WHERE id = '2';
UPDATE roles SET name = 'Invitado', permissions = $FILE{/com/unicenta/pos/templates/Role.Guest.xml} WHERE id = '3';
