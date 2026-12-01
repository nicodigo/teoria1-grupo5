# Decisiones técnicas

Registro de las decisiones de diseño del proyecto y de las versiones fijadas.
Si algo cambia, actualizar este archivo y la tabla del README.

## Versiones fijadas

| Componente | Tecnología | Versión |
|---|---|---|
| Lenguaje | Java (JDK) | 17 (LTS) — build con `release 17` |
| Build | Maven (Maven Wrapper) | 3.9.14 — wrapper 3.3.4 (`only-script`) |
| Lexer | JFlex (`jflex-maven-plugin`) | 1.9.1 |
| Parser | JAVA CUP (`cup-maven-plugin`) | 11b-20160615-3 |
| Runtime CUP | `java-cup-runtime` | 11b-20160615-3 |
| GUI | Swing | incluida en JDK 17 |
| Testing | JUnit 5 (Jupiter) | 5.11.3 |
| Tests runner | `maven-surefire-plugin` | 3.5.2 |
| Empaquetado | `maven-shade-plugin` | 3.5.0 |
| Compilación | `maven-compiler-plugin` | 3.13.0 |
| Fuentes generadas | `build-helper-maven-plugin` | 3.6.0 |
| CI | GitHub Actions | `checkout@v4`, `setup-java@v4` (Temurin 17) |
| Hosting | GitHub | repo `teoria1-grupo5` |

## Decisiones de diseño

1. **Build: Maven** — estándar de facto para Java, plugin oficial de JFlex,
   importación universal en IDEs.
2. **GUI: Swing** — viene con el JDK (cero dependencias extra); suficiente para
   el IDE pedido (editor + botones + panel de salida). JavaFX se descartó por
   agregar runtime y complejidad de empaquetado sin beneficio para el alcance.
3. **Hosting: GitHub** — Actions da CI sin servicios externos y los Pull
   Requests encajan con el flujo de ramas elegido.
4. **JDK 17** — LTS con soporte vigente; `release 17` en el compilador hace que
   el resultado sea el mismo compile quien compile (incluso con JDK 21/25 local).
5. **Código generado en build** — la fuente de verdad es `Lexico.flex` y
   `Sintactico.cup`; `Lexico.java`, `Parser.java` y `sym.java` viven en `target/`
   (gitignored). Evita diffs ruidosos y conflictos de merge sobre código generado.
6. **Empaquetado: maven-shade-plugin** — un solo JAR ejecutable con
   `Main-Class: unlu.teoi.grupo5.main.Main`; entregable directo de la consigna.
7. **Paquetes por capa** (`lexer`, `parser`, `gui`, `tablasimbolos`, `main`) —
   simple y suficiente para el tamaño del TP; organizar por feature sería
   sobre-ingeniería.
8. **Ubicación de entregables mixta** — `Lexico.flex` y `Sintactico.cup` junto al
   código (los procesa el build); `prueba.txt`, `prueba_errores.txt` y `ts.txt` en
   `docs/entregaN/` (documentos y salidas).
9. **Testing: JUnit 5** — estándar actual; surefire 3.x lo detecta solo.
10. **Ramas: main + develop** — `main` protegida y solo con merges en entregas;
    `develop` de integración continua; features por tema/integrante.
11. **Analizador sintáctico: JAVA CUP** — obligatorio por consigna para la
    entrega 2. Se usa `cup-maven-plugin` (mismo autor que el runtime), que
    genera `Parser.java` y `sym.java` en `target/generated-sources/cup` en la
    fase `generate-sources`, igual que JFlex; `build-helper-maven-plugin` agrega
    esa carpeta como raíz de fuentes. El archivo fuente se llama
    `Sintactico.cup` (nombre exigido por la consigna) y vive en `src/main/cup/`.
12. **Integración lexer↔parser con `%cup`** — `Lexico.flex` compila en modo
    CUP: devuelve `java_cup.runtime.Symbol` y usa la interfaz `sym` generada
    por CUP (`%cupsym unlu.teoi.grupo5.parser.sym`).

## Decisiones de la entrega 2

13. **Toda la lógica del parser vive en `Sintactico.cup`** — el paquete
    `src/main/java/.../parser/` queda vacío a propósito. Estado (`private
    TablaSimbolos tablaSimbolos`, constructor con scanner + tabla) y helpers
    semánticos van en el bloque `parser code`; las acciones de las producciones
    invocan helpers expuestos en `action code`. Evita una capa de clases Java que
    solo reenviaría llamadas.
14. **Tabla de símbolos compartida e inyectada** — `Ide` crea una `TablaSimbolos`
    por compilación y se la pasa al `AnalizadorLexico` y al `Parser`. Así la
    tabla refleja exactamente lo que produce esa compilación, sin estado
    estático entre ejecuciones.
15. **El tipo se asigna por posición en la declaración** — el léxico no conoce
    tipos: inserta los `ID` sin tipo. `declaracion` arma dos listas paralelas
    (nombres y tipos) y `procesarDeclaracion` asigna cada tipo a su variable.
    La longitud distinta de ambas listas es un error sintáctico de la gramática
    (la forma `[vars] ::= [tipos]` se reduce solo cuando coinciden).
16. **`SUMAIMPAR` es un `factor`** — devuelve un valor, así que la gramática lo
    ubica en `factor` y puede componerse en expresiones y comparaciones
    (`a ::= SUMAIMPAR(2;[1,3]) + 1;`). Es una corrección indicada por las
    profesoras sobre el texto original de la consigna.
17. **La gramática valida la forma; no evalúa** — el cálculo de la suma, el
    aviso "No puede realizarse la operación" y el mensaje "La lista está vacía"
    son comportamiento de la función `SUMAIMPAR`, no de la gramática, y quedan
    fuera del alcance del analizador sintáctico. Se validan solo las condiciones
    que la consigna enuncia como parte del constructor: forma
    `SUMAIMPAR(cte_entera; [lista])`, pivot mayor o igual a 1 y lista de
    constantes enteras positivas (la lista vacía se acepta).
18. **Errores por excepción, no por código de retorno** — `syntax_error`
    informa, `unrecovered_syntax_error` aborta con `Exception`, y las
    validaciones semánticas lanzan `RuntimeException` con el prefijo
    `Error semantico: `. El léxico hace lo mismo con `java.lang.Error`. `Ide`
    clasifica esos tres tipos para mostrar `[ERROR LEXICO]`, `[ERROR SEMANTICO]`
    o `[ERROR SINTACTICO]`, y corta la compilación en el primer error.
19. **`ts.txt` se genera, no se versiona** — la app escribe
    `docs/entrega2/ts.txt` después de una compilación exitosa, con el formato de
    `TablaSimbolosWriter`. Está gitignored para no versionar una salida que
    cambia con cada compilación; se adjunta al entregar.
20. **Tests por regla de la consigna** — `SintacticoTest` y `SemanticoTest`
    enumeran los casos aceptados y rechazados de la consigna (129 tests en
    total). No se verifican los textos de los mensajes, solo si el programa se
    acepta o se rechaza; un error léxico inesperado en un caso sintáctico o
    semántico se reporta como fallo del test (indica que el caso está mal
    armado).

## Decisiones operativas

- **Maven Wrapper incluido** — todo el equipo usa la misma versión de Maven sin
  instalarla; imprescindible con "varios IDEs".
- **CI automático** — `./mvnw -B verify` en push/PR a `main` y `develop`
  (genera lexer y parser + compila + tests), con Temurin 17.
- **Coordenadas Maven** — `groupId: unlu.teoi.grupo5`, `artifactId: teoi-grupo5`.

## Aclaraciones sobre el texto de la consigna

- **Asignación `::=` y `==`** — el léxico implementado (confirmado como correcto
  en la primera entrega) usa `::=` para asignar y reconoce `==` como operador
  relacional. Donde el texto de la consigna muestra otros símbolos, prevalece el
  léxico.
- **Formato de bloques y terminadores** — la consigna deja libre el formato de
  `IF`/`WHILE`; se eligieron llaves y `;` al final de asignaciones y `WRITE`,
  coherente con los ejemplos del enunciado.

## Pendientes manuales (GitHub, una sola vez)

- Protección de ramas y default branch: ver `docs/ejecucion.md`.
- Primer push de `main` y `develop` al remote.
