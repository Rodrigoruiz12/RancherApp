# RancherApp

## Instrucciones para probar la aplicacion en un dispositivo Android

Para probar esta aplicacion en tu celular, sigue estos pasos:

### 1. Preparar tu dispositivo Android
1. Ve a los "Ajustes" de tu celular.
2. Navega hasta "Acerca del telefono".
3. Toca 7 veces seguidas donde dice "Numero de compilacion" para activar las Opciones de desarrollador.
4. Regresa al menu principal de "Ajustes" y entra a "Opciones de desarrollador" (a veces se encuentra dentro de "Sistema").
5. Activa la opcion "Depuracion por USB".
6. Si tu dispositivo tiene Android 11 o superior y deseas conectarlo sin cables, activa tambien la opcion "Depuracion inalambrica".

### 2. Conectar el dispositivo

**Opcion A: Conexion por cable USB**
1. Conecta tu celular a la computadora mediante un cable USB.
2. Si aparece un mensaje en tu celular pidiendo autorizacion para "Permitir depuracion por USB", presiona "Aceptar". Si confias en la computadora, puedes marcar la casilla para permitir siempre la depuracion desde esa computadora.

**Opcion B: Conexion inalambrica (Requiere Android 11 o superior y Android Studio)**
1. Asegurate de que tu celular y tu computadora esten conectados a la misma red Wi-Fi.
2. Abre Android Studio y en la barra superior (junto al boton de "Run"), abre la lista desplegable de dispositivos y selecciona "Pair Devices Using Wi-Fi".
3. En tu celular, entra al menu de "Depuracion inalambrica" en las Opciones de desarrollador (toca sobre el texto, no solo el interruptor).
4. Elige "Vincular dispositivo con codigo QR" y escanea el codigo que aparece en la pantalla de Android Studio.
5. Alternativamente, puedes usar la opcion de emparejamiento por codigo numerico si tu camara no funciona.

### 3. Instalar la aplicacion

**Usando Android Studio (Recomendado)**
1. Abre este proyecto en Android Studio.
2. Espera a que termine de sincronizar el proyecto con Gradle.
3. En la barra superior, selecciona tu dispositivo fisico en la lista desplegable de dispositivos.
4. Presiona el boton "Run" (el triangulo de reproduccion). Android Studio compilara, instalara y abrira la aplicacion automaticamente en tu celular.

