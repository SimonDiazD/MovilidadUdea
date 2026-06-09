# Contrato de datos entre frontend y backend

Se identificó una posible incompatibilidad de contrato entre frontend y backend que explica por qué los endpoints responden `200 OK` pero la interfaz no renderiza todas las etapas del flujo. El comportamiento observado no apunta a un fallo de transporte ni de disponibilidad del servicio, sino a una discrepancia entre la forma real del payload devuelto y la estructura que la UI espera para pintar los componentes.

Este documento resume el contrato operativo que el frontend necesita para renderizar correctamente el flujo de movilidad. La condición clave es que un `200 OK` no equivale a “datos listos para pintar”; la UI solo renderiza si el payload coincide con la forma y los nombres que espera.

## Regla general

- El backend puede responder `200 OK` con listas vacías.
- El frontend debe distinguir entre:
	- respuesta recibida,
	- respuesta con contenido útil,
	- respuesta con contenido interpretable por la vista.
- Una respuesta correcta a nivel de red puede seguir produciendo una sección vacía si el contenido llega vacío, incompleto, anidado en una estructura no prevista o bajo claves distintas a las esperadas.
- Si el contrato de `stage` o la forma de `data` no coinciden, la UI trata el bloque como vacío.

## Endpoints y forma esperada

### `GET /api/movilidad/movimientos`

- Devuelve: `Movement[]`
- La UI usa este endpoint como disparador de carga inicial.
- Si el array llega vacío, el frontend considera que el dataset no está cargado.

### `POST /api/movilidad/upload`

- Entrada: archivo CSV en el campo `file`.
- Devuelve: `Movement[]`
- La UI usa la longitud del array para habilitar el resto del pipeline.

### `GET /api/trayectoria/processing-steps`

- Devuelve: `ProcessingStepDTO[]`
- La UI espera elementos con esta forma mínima:
	- `stage: string`
	- `data: unknown`
	- `order?: number`
- Si el array llega vacío, la etapa de preprocesamiento se muestra como vacía.
- `data` debe llegar en una forma que la UI pueda interpretar sin ambigüedad, idealmente sin depender de alias o envoltorios adicionales.

### `GET /api/trayectoria/secuencias`

- Devuelve un `List<Trayectoria>`.
- La UI actual espera un array y puede consumir esta respuesta directamente.
- Cada elemento incluye `estudianteId`, `perfil` y `nodos`.

### `GET /api/trayectoria/frames`

- Devuelve un `List<TrajectoryFrame>` plano.
- La UI actual espera un array y puede consumir esta respuesta directamente.
- Cada elemento incluye `estudianteId`, `nodoActual` y `paso`.

### `GET /api/mapreduce`

- Devuelve: `ProcessingStepDTO[]`
- La UI agrupa por `stage` exacto.
- Stage válidos esperados:
	- `TRANSITIONS`
	- `MAPPER`
	- `SHUFFLE`
	- `REDUCER`

### `GET /api/markov`

- Devuelve: `ProcessingStepDTO[]`
- La UI agrupa por `stage` exacto.
- Stage válidos esperados:
	- `FREQUENCY_MATRIX`
	- `MARKOV_NORMALIZATION`
	- `MARKOV_GRAPH`

## Contratos de `stage`

El frontend actual no normaliza nombres. Los valores deben coincidir exactamente con estas cadenas canónicas.

### Preprocesamiento

- `groupedByStudentId`
- `sortedByTimestamp`
- `nodeSequences`
- `trajectories`
- `visualFrames`

### MapReduce

- `TRANSITIONS`
- `MAPPER`
- `SHUFFLE`
- `REDUCER`

### Markov

- `FREQUENCY_MATRIX`
- `MARKOV_NORMALIZATION`
- `MARKOV_GRAPH`

## Forma utilizable de `data`

### Preprocesamiento

- Cada `ProcessingStepDTO.data` puede ser cualquier estructura JSON, pero la UI lo muestra como texto o vista previa.
- Para `secuencias` y `frames`, la UI actual espera arrays; si el backend devuelve mapas, no los interpreta directamente.

### MapReduce

La UI intenta extraer aristas desde una lista o desde un objeto con alguna de estas propiedades:

- `edges`
- `aristas`
- `links`
- `transitions`
- `data`

Cada arista puede usar cualquiera de estos nombres equivalentes:

- Origen: `origin`, `from`, `source`, `origen`, `start`, `sourceNode`
- Destino: `destination`, `dest`, `target`, `to`, `destino`, `end`, `targetNode`
- Peso: `weight`, `peso`, `probability`, `prob`, `count`, `frecuencia`, `value`

### Markov

La UI intenta construir la matriz solo si recibe una de estas formas:

- un arreglo bidimensional `number[][]`
- un objeto con propiedad `matrix: number[][]`

Si la respuesta tiene otra forma, la tabla de matriz no se pinta.

## Condiciones de vacío que la UI interpreta como ausencia de datos

- Lista vacía en `movimientos`
- Lista vacía en `processing-steps`
- Lista vacía en `mapreduce`
- Lista vacía en `markov`
- `stage` con nombre distinto al canónico
- `data` sin estructura utilizable por el extractor del frontend
- Markov sin matriz bidimensional ni propiedad `matrix`
- `200 OK` sin contenido útil o con contenido no interpretable por la UI

## Recomendación de estabilización

Se recomienda estabilizar el contrato desde backend como fuente de verdad, devolviendo stages canónicos y una estructura explícita de estado, por ejemplo `READY`, `EMPTY` o `PENDING`. Como medida de robustez adicional, el frontend debería mantener normalización defensiva para alias de `stage`, payloads anidados y respuestas indexadas. Esto reduce la probabilidad de que un `200 OK` con forma no esperada se traduzca en una interfaz parcialmente vacía.

### Opción preferida

Mantener el backend con stages canónicos y agregar normalización en frontend para:

- alias de `stage`
- `data` anidado en `payload`, `result` o `value`
- matrices bajo `matrix`, `rows` o array plano bidimensional

### Opción más robusta

Agregar un envoltorio estable en backend, por ejemplo:

```json
{
	"stage": "TRANSITIONS",
	"status": "READY",
	"data": [],
	"order": 1
}
```

Así la UI puede distinguir claramente entre:

- `READY`
- `EMPTY`
- `PENDING`

## Checklist para validar el contrato

- Confirmar que `/api/movilidad/movimientos` devuelve un array no vacío tras subir el CSV.
- Confirmar que `/api/trayectoria/processing-steps` devuelve `stage` canónicos y `data` interpretable.
- Confirmar que `/api/mapreduce` devuelve `TRANSITIONS`, `MAPPER`, `SHUFFLE` y `REDUCER`.
- Confirmar que `/api/markov` devuelve `FREQUENCY_MATRIX`, `MARKOV_NORMALIZATION` y `MARKOV_GRAPH`.
- Confirmar que la matriz de Markov llega como `number[][]` o como `{ matrix: number[][] }`.
