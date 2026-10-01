# Guia del Portal Academico — I.E. Carlos Manuel Cox Rose

El portal tiene cuatro roles: **direccion (director)**, **secretaria**, **docente** y **alumno**.
Cada rol ve solo los modulos que direccion le habilita en *Direccion -> Control de Accesos*.

## Modulos y rutas

### Para todos
- **Dashboard** (`/dashboard`): indicadores y novedades del usuario.
- **Perfil** (`/perfil`): datos personales, foto y cambio de contrasenia.
- **Notificaciones** (`/notificaciones`): bandeja de avisos del sistema.

### Alumno
- **Mis Trabajos** (`/alumno/trabajos`): trabajos asignados, fecha de entrega y envio de la tarea.
- **Mi Horario** (`/alumno/horario`): horario semanal del salon.
- **Mis Cursos** (`/alumno/cursos`): cursos matriculados y docente a cargo.
- **Mis Anuncios** (`/alumno/anuncios`): anuncios dirigidos al alumno.
- **Mis Asistencias** (`/alumno/asistencias`): registro de asistencias, tardanzas y faltas.

### Docente
- **Trabajos** (`/docente/trabajos`): crear trabajos y cuestionarios, revisar entregas y calificar.
- **Anuncios** (`/docente/anuncios`): publicar anuncios para sus salones.
- **Asistencia** (`/docente/asistencia`): registrar asistencia por clase dentro de la ventana permitida.
- **Mi Horario** (`/docente/horario`): horario de dictado.
- **Mis Cursos** (`/docente/cursos`): cursos y salones a cargo.
- **Reportes** (`/docente/reportes`): asistencia y rendimiento de sus salones.

### Secretaria (administracion)
- **Alumnos** (`/admin/alumnos`), **Docentes** (`/admin/docentes`): registro y edicion de personas.
- **Matriculas** (`/admin/matriculas`): matricula de alumnos en un salon.
- **Promocion de Salones** (`/admin/promociones`): promocion masiva al siguiente grado.
- **Salones** (`/admin/salones`): grados y secciones del anio academico.
- **Cursos** (`/admin/cursos`): catalogo de cursos y asignacion de docentes.
- **Horarios** (`/admin/horarios`): bloques de horario por salon.
- **Anuncios** (`/admin/anuncios`): anuncios institucionales por audiencia.
- **Anios Academicos** (`/admin/anios-academicos`): anios y periodos (bimestres o trimestres).
- **Config. de Asistencias** (`/admin/config-asistencias`): tolerancia y ventana de edicion.
- **Reportes** (`/admin/reportes`): reportes academicos consolidados.

### Direccion
Todo lo anterior, mas:
- **Usuarios y Credenciales** (`/direccion/usuarios`): alta, bloqueo y reseteo de contrasenias.
- **Control de Accesos** (`/direccion/accesos`): que modulos ve y edita cada rol.
- **Auditoria** (`/direccion/auditoria`): bitacora de acciones del sistema.

## Como se hace cada cosa

### Publicar un anuncio
1. Entra a *Anuncios* (`/admin/anuncios` para secretaria y direccion, `/docente/anuncios` para docentes).
2. Crea el anuncio: titulo, contenido, audiencia (todos, docentes, alumnos, personal o personalizada),
   prioridad (baja, normal, alta, urgente) y, si quieres, fecha de expiracion e imagen.
3. El anuncio nace como **borrador**. Se ve recien cuando lo **publicas**, o en la fecha que programes.
4. Puedes fijarlo arriba del muro con la opcion *fijado*.

### Crear un trabajo o cuestionario
1. Docente: *Trabajos* -> nuevo trabajo.
2. Elige el curso y salon (asignacion), titulo, descripcion, tipo, puntaje maximo,
   fecha de inicio y de entrega, y si aceptas entregas tarde (con penalidad opcional).
3. Nace como borrador: se publica manualmente o en la fecha programada.
4. Las entregas de los alumnos se revisan y califican desde el mismo modulo.

### Registrar asistencia
1. Docente: *Asistencia* -> elige la clase del dia.
2. Marca presente, tardanza, falta o justificado. La tolerancia y la ventana de edicion las define
   direccion en *Config. de Asistencias*.

### Matricular un alumno
1. Secretaria o direccion: *Alumnos* (si es nuevo, registrar primero a la persona).
2. *Matriculas* -> elegir alumno, anio academico y salon.
3. Para pasar de grado a todo un salon se usa *Promocion de Salones*.

### Entregar un trabajo (alumno)
1. *Mis Trabajos* -> abre el trabajo y lee las instrucciones.
2. Adjunta el archivo o responde el cuestionario y envia antes de la fecha de entrega.
3. Si el docente permite entregas tarde, puede aplicarse una penalidad en la nota.

## Problemas frecuentes
- **No veo un modulo**: direccion no lo habilito para tu rol en *Control de Accesos*.
- **Me pide cambiar la contrasenia**: es la contrasenia inicial; debes cambiarla para continuar.
- **Cuenta bloqueada**: tras varios intentos fallidos se bloquea un rato; direccion puede desbloquearla
  desde *Usuarios y Credenciales*.
- **No puedo editar una asistencia**: paso la ventana de edicion configurada.
- **El alumno no ve un anuncio**: revisa que este publicado, que la audiencia lo incluya y que no haya expirado.
