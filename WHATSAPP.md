# Avisos de reserva

El backend envía los avisos después de guardar la reserva. Con Resend, el administrador y el piloto reciben un correo al reservar y otro al aprobarse la seña. Si la reserva se cancela, el piloto recibe un correo. El administrador también puede recibir un WhatsApp por una reserva nueva.

## Resend

1. En Resend, abrí **API keys** y creá una clave con permiso **Sending access** para el dominio verificado `novedades.curvauno.ar`.
2. Configurá estas variables en el backend. Usá tu correo como destinatario para probar.

| Variable | Valor |
| --- | --- |
| `RESEND_API_KEY` | Clave de envío de Resend |
| `ADMIN_EMAIL` | Correo que recibe los avisos de reserva |
| `RESEND_FROM` | Opcional. Por defecto, `Curva Uno Sim Racing <reservas@novedades.curvauno.ar>` |

3. Reiniciá el backend y abrí **Admin → Notificaciones → Probar avisos externos → Probar correo al admin**. Confirmá que el correo llegue. Para probar el aviso al piloto, hacé una reserva con una cuenta de prueba en la base local y después confirmala o cancelala.

Los avisos de alta y confirmación incluyen las butacas, el horario, el total pactado, la seña y el saldo para el local. El correo de alta identifica la seña como pendiente. El de confirmación la informa como aprobada por el administrador. El saldo se calcula con los importes guardados al reservar.

## WhatsApp Cloud API

Para la primera prueba, abrí la app de Meta y entrá en la sección de configuración de WhatsApp. Seleccioná el número de prueba que proporciona Meta, agregá tu WhatsApp personal como destinatario de prueba y verificá ese número. Copiá el **Phone number ID** del emisor y generá el token temporal desde ese panel.

Para los avisos automáticos, registrá el emisor del negocio en WhatsApp Business Platform y creá la plantilla `nueva_reserva_admin` en español de Argentina (`es_AR`), categoría **Utility**, con variables posicionales en el cuerpo.

> Se registró la reserva n.º {{1}} para el turno del {{2}}. Revisala en el panel de Curva Uno.

Ejemplos para la aprobación de Meta, en el orden de la plantilla.

- `125`
- `02/12/2026 19:00`

### Variables del backend

| Variable | Valor |
| --- | --- |
| `WHATSAPP_RESERVAS_ENABLED` | `false` para la prueba manual. `true` para activar avisos automáticos cuando Meta apruebe la plantilla |
| `WHATSAPP_PHONE_NUMBER_ID` | Identificador del número emisor en Meta |
| `WHATSAPP_ACCESS_TOKEN` | Token con permiso `whatsapp_business_messaging`. Para producción, usá un token de usuario del sistema con acceso al número emisor |
| `WHATSAPP_ADMIN_NUMBER` | Número de WhatsApp del destinatario en formato internacional, sin espacios ni guiones. Usá el número que verificaste en Meta para la prueba |
| `WHATSAPP_GRAPH_VERSION` | Opcional, predeterminado `v27.0` |

Usá **Admin → Notificaciones → Probar avisos externos → Probar WhatsApp de Meta** para enviar `hello_world` con el número de prueba. Cuando la plantilla operativa esté aprobada, activá los avisos y probá con una reserva de piloto. Si no llega, buscá el ID de la reserva en los logs. La aceptación de Meta y la recepción en el teléfono se comprueban por separado.

Para llevar los avisos a producción, cargá los valores del negocio en **Railway → servicio del backend → Variables**. Guardá las claves ahí o en tu entorno local de prueba.
