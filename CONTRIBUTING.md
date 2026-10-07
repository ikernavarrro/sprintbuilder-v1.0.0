# Guía de Contribución y Flujo de Trabajo (Git & GitHub)

Este documento define las normas de colaboración, flujo de trabajo y estándares de calidad de código obligatorios para todo el equipo de desarrollo.

---

## 🔀 1. Estrategia de Ramas (*Git Flow*)

El repositorio sigue un modelo de ramificación estricto basado en `main` y `develop`.

| Rama       | Descripción                                                                | Permisos de Push Directo                       |
|:---------- |:-------------------------------------------------------------------------- |:----------------------------------------------:|
| `main`     | Código en producción/estable. Solo recibe cambios desde `develop`.         | 🚫 Prohibido                                   |
| `develop`  | Rama principal de integración. Acumula los cambios de las características. | 🚫 Prohibido                                   |
| `feat/*`   | Desarrollo de nuevas funcionalidades o historias de usuario.               | 👤 Solo el creador |
| `fix/*`    | Corrección de errores detectados en la fase de desarrollo.                 | 👤 Solo el creador                             |
| `hotfix/*` | Corrección crítica urgente para la rama `main`.                            | 👤 Solo el creador                             |

> [!IMPORTANT]
> **Nomenclatura de ramas:**  
> Utiliza minúsculas y separa las palabras con guiones.  
> Ejemplos: `feat/login-controller`, `fix/jpa-relationship-task`, `hotfix/db-connection-timeout`.

---

## 🔄 2. Ciclo de Vida del Desarrollo

1. **Sincronización inicial:** Antes de crear una rama, actualiza tu entorno local con `develop`:
   
   ```bash
   git checkout develop
   git pull origin develop
   ```
2. **Creación de la rama:** Crea tu rama de trabajo siguiendo la convención:
   
   ```bash
   git checkout -b feat/task-board-view
   ```
3. **Mantenimiento:** Sincroniza periódicamente tu rama con `develop` para evitar conflictos masivos al final.
4. **Limpieza:** Una vez fusionado el Pull Request en GitHub, **elimina la rama remota y local**.

---

## 📝 3. Convención de Commits (*Conventional Commits*)

Los mensajes de commit deben ser atómicos, descriptivos y estructurados mediante prefijos estandarizados:

```text
<tipo>(<módulo/alcance>): <descripción corta en presente>

[cuerpo del mensaje opcional con detalles]
```

### Tipos de commit permitidos:

* `feat`: Nueva funcionalidad (ej. `feat(auth): añadir filtro de seguridad para roles`).
* `fix`: Corrección de un error (ej. `fix(db): corregir mapeo @ManyToOne en entidad Tarea`).
* `docs`: Cambios exclusivamente en la documentación.
* `style`: Formateo de código, espacios o comas sin cambio en la lógica.
* `refactor`: Reorganización de código que no añade funcionalidades ni corrige errores.
* `test`: Añadir o corregir pruebas unitarias/integración con JUnit.
* `chore`: Tareas de mantenimiento, actualización de dependencias o configuración del build.

> [!TIP]
> **Ejemplo de commit estructurado:**
> 
> ```bash
> git commit -m "feat(security): implementar CustomUserDetailsService" \
> -m "Añadida la carga de usuarios precargados desde la base de datos." \
> -m "Implementada la encriptación de contraseñas con BCryptPasswordEncoder."
> ```

---

## 🔀 4. Flujo de Pull Requests (PR)

Toda integración en `develop` o `main` debe pasar formalmente por un Pull Request.

1. **Paso previo:** Pasa las pruebas automatizadas en local (`./mvnw test`) antes de abrir la solicitud.
2. **Revisión obligatoria:** Todo PR requiere al menos **1 aprobación** (del Tech Lead o revisión de pares).
3. **Mantenimiento del PR:** Los PR deben ser **pequeños y focalizados** (menos de 300 líneas de cambio preferiblemente).

### 📋 Plantilla obligatoria para el PR:

```markdown
## 📌 Descripción del cambio
Explicación clara de qué se ha implementado o corregido.

## 🧪 Pasos para probar los cambios
1. Arrancar la aplicación con `./mvnw spring-boot:run`.
2. Acceder a `http://localhost:8080/tasks`.
3. Comprobar que el cambio de estado mediante JS funciona correctamente.

## 🛠️ Modificaciones realizadas
- [ ] Entidad/Repositorio JPA creado.
- [ ] Controlador y vista Thymeleaf integrados.
- [ ] Test unitario añadido.
```

---

## 🛡️ 5. Seguridad y Gestión de Entorno

> [!CAUTION]
> **Queda strictly prohibido subir credenciales o secretos al repositorio.**

* El archivo `src/main/resources/application.properties` en el repositorio solo contendrá variables genéricas o de plantilla.
* Las contraseñas locales o configuraciones específicas de base de datos deben ir en un perfil local ignorado por Git (`application-local.properties` o mediante variables de entorno).
* Verifica siempre el archivo `.gitignore` antes de hacer un commit para evitar subir carpetas como `.idea/`, `target/` o archivos `.env`.

---

## 🎨 6. Estándares de Calidad y Limpieza

* **Código limpio:** Elimina código comentado, `System.out.println()` residuales o importaciones sin usar antes de solicitar revisión.
* **Manejo de errores:** Captura excepciones de forma explícita; evita el uso de bloques `catch` vacíos.
* **Documentación:** Comenta los métodos de lógica de negocio complejas mediante JavaDoc.

---

## 💬 7. Comunicación y Bloqueos

* **Aviso de bloqueo:** Si te encuentras bloqueado por una dependencia técnica durante más de **2 horas**, notifícalo inmediatamente en el canal de comunicación del equipo.
* **Cambios en arquitectura:** Cualquier modificación sobre la estructura de la base de datos (entidades JPA) o librerías del `pom.xml` debe ser discutida con el equipo antes de abrir el PR.
