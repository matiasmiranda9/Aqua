# AquaCheck Buceo

App para digitalizar el control preventivo y la validación de equipos de buceo en centros de cultivo.

## Identidad Visual

- **Paleta de colores:** Azul marino (`#0D47A1`) y Naranja (`#FF6D00`).
- **Logotipo:**

<img src="docs/diseno/logo.png" alt="Logotipo AquaCheck Buceo" width="200"/>

## Flujo de Usuario

```mermaid
stateDiagram-v2
    [*] --> Inicio
    Inicio --> SeleccionarRol: Selecciona Buzo o Supervisor
    SeleccionarRol --> Formulario: Carga pantalla pre-chequeo
    Formulario --> ValidarCampos: Click en 'Evaluar'
    
    state ValidarCampos <<choice>>
    ValidarCampos --> Formulario: Faltan datos (Alerta)
    ValidarCampos --> EvaluarVeredicto: Formulario completo
    
    state EvaluarVeredicto <<choice>>
    EvaluarVeredicto --> ResumenApto: Parámetros normales
    EvaluarVeredicto --> ResumenRevision: Parámetros fuera de rango
    
    ResumenApto --> GuardarBD: Click en 'Finalizar y Guardar'
    ResumenRevision --> GuardarBD: Click en 'Finalizar y Guardar'
    GuardarBD --> [*]
```

## Pantallas Principales

| Selección de Rol | Formulario de Pre-chequeo | Resumen y Veredicto |
| :---: | :---: | :---: |
| <img src="docs/diseno/interfaces/screen_inicio.png" width="250"> | <img src="docs/diseno/interfaces/screen_formulario.png" width="250"> | <img src="docs/diseno/interfaces/screen_resumen.png" width="250"> |

## Gestión del proyecto

El seguimiento del desarrollo se organiza en Trello mediante las columnas **Pendientes**, **En proceso** y **Terminadas**.

- **Tablero de Trello:** [AquaCheck Buceo](https://trello.com/b/QaraBhPO/aquacheck-buceo)

## Integrantes

- Matías Miranda - Desarrollador y Diseñador

## Tecnologías y Herramientas

- **Figma:** Diseño de las pantallas y prototipos visuales.
- **Mermaid:** Creación de los diagramas de flujo del sistema.
- **ChatGPT:** Generación de la propuesta para el logotipo.
