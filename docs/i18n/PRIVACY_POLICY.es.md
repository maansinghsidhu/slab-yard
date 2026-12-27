# Política de Privacidad — SlabYard

**Fecha de Vigencia:** 01/04/2026  
**Desarrollador:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Dirección Registrada:** 89 Queens Head Road, Birmingham, Reino Unido

SlabYard (`com.northfield.slabyard`) está diseñada como una herramienta offline-first para el cálculo de volúmenes de hormigón, armaduras y presupuestos de vertido. Minimizamos la recolección de datos y no incluimos SDKs de publicidad de terceros ni rastreadores de análisis.

## 1. Almacenamiento Local en el Dispositivo
- Los sitios de obra, cálculos de losas/cimientos, preajustes de proveedores y membretes de oferta de la empresa se almacenan localmente en su dispositivo mediante Android Room y Jetpack DataStore.
- Las calculadoras principales, mallas de armadura, exportaciones CSV/JSON/PDF, el widget de pantalla de inicio y las notificaciones del Temporizador de Vertido funcionan sin conexión a internet y sin creación obligatoria de cuentas.

## 2. Sincronización en la Nube y Autenticación Opcionales
- Si elige explícitamente **Iniciar sesión con Google** en *Sync & Pro*, SlabYard utiliza Android Credential Manager y Firebase Authentication (`fleet-02-maani`, inquilino `slab-yard-te4h5`) únicamente para autenticar su cuenta de contratista.
- Al pulsar **Subir Copia de Seguridad** o **Descargar Copia de Seguridad**, los libros de proyectos y preajustes se sincronizan con la base de datos isolated Cloud Firestore (`slab-yard`) vinculada a su ID de usuario autenticado (`users/{uid}/projects`).

## 3. Metrado Opcional por IA (Foto a Vertido)
- Cuando los usuarios Pro activan **Escanear Foto de Croquis** mediante el Selector de Fotos de Android, la imagen seleccionada se envía a través de Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para extraer dimensiones de hormigón, espaciamiento de armadura y precios en su portapapeles.
- SlabYard no solicita permisos de fotos en segundo plano (`READ_MEDIA_IMAGES` no se solicita; solo acceso URI del Selector de Fotos para la imagen elegida).

## 4. Facturación de Google Play
- Las actualizaciones opcionales a Pro (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) se procesan exclusivamente a través de la Biblioteca de Facturación de Google Play. Northfield Software LTD nunca recibe ni almacena los datos de su tarjeta de pago.

## 5. Notificaciones
- El permiso de notificaciones (`POST_NOTIFICATIONS`) se solicita únicamente al iniciar el Temporizador de Vertido opcional para alertarle durante la entrega de hormigón y ventanas de fraguado.

## 6. Eliminación de Datos y Contacto
- Puede cerrar sesión o eliminar entradas de obra dentro de la aplicación en cualquier momento. Para solicitar la eliminación de registros en la nube opcionales, envíe un correo a `maanindersinghsidhu@gmail.com`.
