# Arquitectura del proyecto

Qué hace cada componente y cómo se relacionan. Complementa el resumen del README.

## Vista general

Aplicación de escritorio (Swing) que funciona como IDE del compilador: el usuario
escribe o carga código fuente, el analizador léxico (generado por JFlex) lo
tokeniza y registra los símbolos, el analizador sintáctico (generado por JAVA CUP)
valida la estructura del programa y ejecuta las acciones semánticas, la GUI muestra
el trazado de reglas, los errores y la tabla de símbolos, y la tabla se guarda en
`docs/entrega2/ts.txt`.

```mermaid
flowchart LR
    U[Usuario] --> G[gui: editor Swing]
    G -->|compilar| L[lexer: Lexico generado por JFlex]
    L --> A[lexer: AnalizadorLexico]
    A -->|tokens + registro de simbolos| P[parser: Parser generado por CUP]
    A --> TS[tablasimbolos: TablaSimbolos]
    P -->|asigna TIPO por posicion| TS
    P --> S[gui: salida de reglas / errores]
    TS --> W[TablaSimbolosWriter]
    W --> T[gui: tabla de simbolos + docs/entrega2/ts.txt]
    M[main: Main.java] --> G
```

## Paquetes (organización por capa)

### `unlu.teoi.grupo5.main`
- `Main.java`: punto de entrada de la aplicación. Instancia `Ide` y la hace visible.

### `unlu.teoi.grupo5.lexer`
- La especificación léxica `Lexico.flex` vive físicamente en `src/main/jflex/`.
  En build, JFlex genera `Lexico.java` en
  `target/generated-sources/jflex/unlu/teoi/grupo5/lexer/` con
  `package unlu.teoi.grupo5.lexer`. Ese archivo **no se versiona ni se edita**.
- `AnalizadorLexico.java`: adaptador escrito a mano que implementa
  `java_cup.runtime.Scanner`. Consume tokens del lexer generado y registra en la
  tabla de símbolos los `ID`, `CTE_E`, `CTE_F` y `CTE_STRING`. Los identificadores
  se insertan sin tipo; el tipo lo completa después el parser.

### `unlu.teoi.grupo5.parser`
- La especificación sintáctica `Sintactico.cup` vive físicamente en `src/main/cup/`.
  En build, CUP genera `Parser.java` y `sym.java` en
  `target/generated-sources/cup/unlu/teoi/grupo5/parser/` con
  `package unlu.teoi.grupo5.parser`. Esos archivos **no se versionan ni se editan**.
- El paquete `src/main/java/.../parser/` solo contiene un `.gitkeep`: toda la
  lógica del analizador sintáctico (gramática, estado y acciones semánticas) vive
  dentro de `Sintactico.cup`, en sus bloques `parser code` y `action code`.

### `unlu.teoi.grupo5.gui`
- `Ide.java`: ventana principal. Arma el layout (editor arriba, consola abajo,
  barra de estado y botones), maneja cargar/guardar archivo y orquesta la
  compilación.
- `EditorPanel.java`: `JTextArea` con scroll para el código fuente.
- `ConsolaPanel.java`: `JTextArea` no editable con scroll para la salida.
- Al compilar, `Ide` crea una `TablaSimbolos`, arma
  `AnalizadorLexico` + `Parser`, redirige `System.out` a la consola mientras dura
  el parseo y clasifica el error capturado como léxico (`java.lang.Error`),
  semántico (`RuntimeException` con prefijo) o sintáctico (`Exception`). Al
  terminar sin errores, imprime y guarda la tabla en `docs/entrega2/ts.txt`.

### `unlu.teoi.grupo5.tablasimbolos`
- `TablaSimbolos.java`: `LinkedHashMap` que preserva el orden de aparición.
  `insertar` no duplica (la primera aparición gana); `asignarTipo` completa una
  entrada existente sin moverla de lugar.
- `EntradaTS.java`: entrada inmutable (NOMBRE, TOKEN, TIPO, VALOR, LONG) con
  `conTipo(...)` para reemplazarse al asignar tipo.
- `Tipo.java`: enum `INT`, `FLOAT`, `STRING` con conversión desde texto.
- `TablaSimbolosWriter.java`: serializa la tabla al formato de `ts.txt`
  (encabezado NOMBRE/TOKEN/TIPO/VALOR/LONG y un guion donde no hay dato).

## Gramática implementada

La gramática de `Sintactico.cup` es LALR(1) y CUP la reporta sin conflictos
(39 terminales, 22 no terminales, 53 producciones, 106 estados).

No terminales principales:

- Estructura: `programa`, `seccion_declaracion`, `lista_declaraciones`,
  `declaracion`, `lista_decl`, `tipo`, `seccion_programa`.
- Sentencias: `lista_sentencias`, `sentencia`, `asignacion`, `salida`,
  `seleccion`, `iteracion`.
- Expresiones: `expresion`, `termino`, `factor` (con precedencia `+ -` < `* /`).
- Condiciones: `condicion`, `comparacion`, `op_comparacion` (permite un único
  `AND` u `OR` entre dos comparaciones).
- Tema especial: `sumaimpar`, `lista_constantes`, `lista_enteros`.

Cada reducción imprime su regla (`System.out.println("regla -> ...")`), salvo las
producciones que no realizan acción (por ejemplo la lista de constantes vacía),
que no generan salida, según la consigna.

## Acciones semánticas

El bloque `parser code` mantiene el estado del parser (la tabla de símbolos) y el
bloque `action code` expone los helpers que invocan las acciones:

| Helper | Regla que lo usa | Verifica |
|---|---|---|
| `procesarDeclaracion` | `declaracion` | asigna el tipo de cada variable por posición |
| `validarNoDeclarada` | `procesarDeclaracion` | la variable no fue declarada antes |
| `validarAsignacionString` | `asignacion` (`CTE_STRING`) | el destino es `STRING` y está declarado |
| `validarAsignacionNumerica` | `asignacion` (`expresion`) | el destino es numérico y está declarado |
| `validarVariableNumerica` | `factor`, `salida` | la variable usada existe y es numérica |
| `validarPivotSumaimpar` | `sumaimpar` | el pivot es mayor o igual a 1 |
| `validarEnteroPositivo` | `lista_enteros` | cada elemento de la lista es positivo |

Errores: `syntax_error` imprime el token recibido y los esperados;
`unrecovered_syntax_error` aborta el análisis; `errorSemantico` lanza
`RuntimeException` con el prefijo `Error semantico: `, que la GUI reconoce.

## Pipeline de build

1. `generate-sources` — `jflex-maven-plugin` lee `src/main/jflex/Lexico.flex` y
   genera `Lexico.java`; `cup-maven-plugin` lee `src/main/cup/Sintactico.cup` y
   genera `Parser.java` y `sym.java`; `build-helper-maven-plugin` agrega ambas
   carpetas de `target/generated-sources/` como raíces de fuentes.
2. `compile` — `maven-compiler-plugin` compila `src/main/java` + fuentes
   generadas con `release 17`.
3. `test` — `maven-surefire-plugin` ejecuta los tests JUnit 5 de `src/test/java`.
4. `package` — `maven-shade-plugin` arma un JAR único ejecutable con
   `Main-Class: unlu.teoi.grupo5.main.Main`.

Todo lo generado vive en `target/` y está gitignored.

## Integración continua

`.github/workflows/build.yml` ejecuta `./mvnw -B verify` con JDK 17 (Temurin)
en cada `push` y `pull_request` sobre `main` y `develop`.

## Tests

| Clase | Qué cubre |
|---|---|
| `lexer/LexicoTest` | tokens, constantes (límites de 16/32 bits y 30 caracteres), comentarios, errores léxicos |
| `parser/SintacticoTest` | producciones de la consigna: casos aceptados y rechazados |
| `parser/SemanticoTest` | tipos por posición, declaración/uso, compatibilidad y SUMAIMPAR |
| `tablasimbolos/TablaSimbolosTest` | inserción, tipo por posición, formato de `ts.txt`, integración lexer↔parser |

`parser/SoporteParser` es un helper (no un test) que arma el pipeline JFlex →
`AnalizadorLexico` → `Parser` sobre una tabla nueva, silencia `System.out` y
ofrece `assertAcepta` / `assertRechaza`.

## Archivos de entrega

| Archivo | Ubicación | Rol |
|---|---|---|
| `Lexico.flex` | `src/main/jflex/` | especificación léxica (lo procesa el build) |
| `Sintactico.cup` | `src/main/cup/` | especificación sintáctica (lo procesa el build) |
| `prueba.txt` | `docs/entrega1/`, `docs/entrega2/` | pruebas generales + prueba del tema SUMAIMPAR |
| `prueba_errores.txt` | `docs/entrega1/`, `docs/entrega2/` | casos de error, uno por bloque |
| `ts.txt` | `docs/entrega2/` | tabla de símbolos; la genera la app al compilar y no se versiona |
| JAR ejecutable | `target/teoi-grupo5-1.0-SNAPSHOT.jar` | generado con `./mvnw package`, no versionado |
