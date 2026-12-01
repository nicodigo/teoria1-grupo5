# teoria1-grupo5

Trabajo Práctico **Compilador** — Teoría de la Computación I (UNLu, 2026), **Grupo 5**.
Tema especial asignado: **SUMAIMPAR**.

> Estado actual: **entregas 1 y 2 implementadas**.

- **Integrantes**: Abril Babino, Naiara Collazo, Nicolás Huici.

- **Consigna**: [`Consigna.md`](Consigna.md)

## Entregas

- **Entrega 1** (8/10/26): `Lexico.flex`, `prueba.txt`, `prueba_errores.txt`
  (`docs/entrega1/`), código fuente y JAR ejecutable. Analizador lexicográfico con
  validación de constantes y detección de errores léxicos.
- **Entrega 2** (23/11/26): `Sintactico.cup` (JAVA CUP) con la gramática completa y
  las validaciones semánticas, `prueba.txt` y `prueba_errores.txt`
  (`docs/entrega2/`), tabla de símbolos con tipos y JAR ejecutable.


## Requisitos

- JDK 17 o superior
- Maven **no** hace falta instalarlo: `./mvnw` lo descarga solo la primera vez.
- Internet únicamente en el primer build.

## Cómo correrlo

```bash
./mvnw verify    # genera lexer y parser, compila y corre los tests
./mvnw package   # igual que verify + empaqueta el JAR ejecutable
java -jar target/teoi-grupo5-1.0-SNAPSHOT.jar
```

En Windows: `mvnw.cmd verify`. Guía detallada (IDEs, CI, flujo Git):
[`docs/ejecucion.md`](docs/ejecucion.md).

La aplicación abre el IDE del compilador: se puede escribir código en el editor,
cargar/guardar un archivo, compilar y ver en la consola el trazado de reglas
sintácticas, los errores (léxicos, sintácticos o semánticos) y la tabla de
símbolos. Al compilar sin errores, la tabla se guarda automáticamente en
`docs/entrega2/ts.txt`.

## Arquitectura (resumen)

- **`lexer`**: la especificación `Lexico.flex` y
  `AnalizadorLexico`, el adaptador que implementa `java_cup.runtime.Scanner` y
  registra cada símbolo en la tabla. `Lexico.java` se genera en `target/` en cada
  build y no se versiona.
- **`parser`**: la especificación `Sintactico.cup`, que incluye
  la gramática y las acciones semánticas. `Parser.java` y `sym.java` se generan en
  `target/` en cada build y no se versionan.
- **`gui`**: interfaz Swing — editor de código, botones de cargar/guardar/compilar,
  y panel de salida con el trazado de reglas, errores y la tabla de símbolos.
- **`tablasimbolos`**: tabla de símbolos (columnas NOMBRE/TOKEN/TIPO/VALOR/LONG
  según consigna) con inserción, consulta y asignación de tipo.
- **`main`**: `Main`, el punto de entrada que instancia la GUI.

## Lenguaje y gramática

El analizador sintáctico cubre todos los temas comunes de la consigna más el tema
especial del grupo.

| Constructo | Forma aceptada |
|---|---|
| Asignación | `id ::= expresión;` y `id ::= "cte string";` |
| Expresiones | `+ - * /` con precedencia y paréntesis |
| Salida | `WRITE cte_string;`, `WRITE cte_num;`, `WRITE id;` |
| Selección | `IF (condición) { … }` y `IF (condición) { … } ELSE { … }` |
| Iteración | `WHILE (condición) { … }` |
| Condiciones | `expresión op expresión`, con un único `AND` u `OR` entre dos comparaciones |
| Declaraciones | `DECLARE.SECTION` … `ENDDECLARE.SECTION` con `[vars] ::= [tipos]` |
| Programa | `PROGRAM.SECTION` … `ENDPROGRAM.SECTION` (después de las declaraciones) |
| Tema especial | `id ::= SUMAIMPAR(cte_entera; [lista])` |

`SUMAIMPAR` es un factor: devuelve un valor, por lo que puede usarse en
expresiones y comparaciones (`a ::= SUMAIMPAR(2;[1,3]) + 1;`). La gramática
reconoce y valida la forma del constructor; el cálculo de la suma y los mensajes
de resultado son comportamiento de la función, no de la gramática.

Ejemplo mínimo:

```
DECLARE.SECTION
    [a, b] ::= [INT, INT]
    [s] ::= [STRING]
ENDDECLARE.SECTION
PROGRAM.SECTION
    a ::= 1;
    s ::= "hola";
    b ::= SUMAIMPAR(2; [1, 2, 3, 4]);
    WRITE b;
ENDPROGRAM.SECTION
```

## Validaciones semánticas

Las acciones de `Sintactico.cup` verifican, además de la sintaxis:

- **Declaración**: cada variable recibe el tipo que le corresponde por posición en
  `[vars] ::= [tipos]`; una variable no puede declararse dos veces.
- **Uso**: toda variable usada (asignación, expresión, `WRITE`, condición) debe
  estar declarada.
- **Tipos**: una variable numérica no acepta un `STRING`; una variable `STRING`
  solo acepta una constante string; las operaciones aritméticas y `WRITE` exigen
  variables numéricas.
- **Tema especial**: el pivot de `SUMAIMPAR` debe ser mayor o igual a 1 y la lista
  solo admite constantes enteras positivas.

## Testing

`./mvnw verify` corre la suite JUnit 5 completa (**129 tests**, todos en verde):

| Clase | Tests | Alcance |
|---|---|---|
| `LexicoTest` | 23 | tokens, constantes (16/32 bits, 30 caracteres), comentarios, errores léxicos |
| `SintacticoTest` | 61 | producciones de la consigna: casos aceptados y rechazados |
| `SemanticoTest` | 28 | tipos, declaración/uso de variables, validaciones de SUMAIMPAR |
| `TablaSimbolosTest` | 17 | inserción, tipo por posición, formato de `ts.txt`, integración lexer↔parser |

## Estructura del repositorio

```
teoria1-grupo5/
├── .github/workflows/build.yml      # CI: build + tests en main/develop
├── .mvn/wrapper/                    # Maven Wrapper (solo script, sin .jar)
├── docs/
│   ├── arquitectura.md              # qué hace cada componente
│   ├── decisiones-tecnicas.md       # decisiones + versiones, con justificación
│   ├── ejecucion.md                 # cómo correr: comandos, IDEs, CI, Git
│   ├── entrega1/                    # entregables de la 1ra entrega
│   │   ├── prueba.txt
│   │   ├── prueba_errores.txt
│   │   └── COMPILADOR-Grupo5.pdf
│   └── entrega2/                    # entregables de la 2da entrega
│       ├── prueba.txt
│       ├── prueba_errores.txt
│       └── ts.txt                   # generado por la app (no versionado)
├── src/
│   ├── main/
│   │   ├── java/unlu/teoi/grupo5/
│   │   │   ├── gui/                 # IDE Swing (Ide, EditorPanel, ConsolaPanel)
│   │   │   ├── lexer/               # AnalizadorLexico (adaptador JFlex ↔ CUP)
│   │   │   ├── main/Main.java       # punto de entrada
│   │   │   ├── parser/              # soporte del parser (vacío: todo va en el .cup)
│   │   │   └── tablasimbolos/       # TablaSimbolos, EntradaTS, Tipo, writer
│   │   ├── cup/Sintactico.cup       # especificación sintáctica (lo que se edita)
│   │   └── jflex/Lexico.flex        # especificación léxica (lo que se edita)
│   └── test/java/unlu/teoi/grupo5/
│       ├── lexer/LexicoTest.java
│       ├── parser/                  # SintacticoTest, SemanticoTest, SoporteParser
│       └── tablasimbolos/TablaSimbolosTest.java
├── Consigna.md
├── .gitignore
├── mvnw / mvnw.cmd
├── pom.xml
└── README.md
```

