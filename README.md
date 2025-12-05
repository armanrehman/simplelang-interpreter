# SimpleLang Interpreter

A simple programming language interpreter built with ANTLR4. SimpleLang supports functions, variables, control flow, and basic I/O operations.

## Features

- **Type System**: Supports `int`, `bool`, and `unit` types
- **Functions**: Define and call functions with typed parameters
- **Control Flow**: `if-then-else`, `while`, and `repeat-until` loops
- **Operators**: Arithmetic (`+`, `-`, `*`, `/`), comparison (`==`, `<`, `>`, `<=`, `>=`), and logical (`&`, `|`, `^`, `~`)
- **I/O**: `print`, `space`, and `newline` statements
- **Type Checking**: Static type checking for function calls and expressions

## Requirements

- Java 8 or higher
- Gradle 8.14 or higher
- ANTLR 4.13.1

## Building

The project uses Gradle for building. The ANTLR grammar files will be automatically processed to generate the lexer and parser.

```bash
./gradlew build
```

## Running

To run the interpreter, provide a SimpleLang program via standard input:

```bash
./gradlew run
```

Or compile and run manually:

```bash
./gradlew build
java -cp "build/classes/java/main:../antlr-4.13.1-complete.jar" Main
```

## SimpleLang Syntax

### Function Definition

```
int add(int x, int y) {
    int result := x + y;
    result
}
```

### Main Function

Every program must have a `main` function:

```
int main(int arg1, bool arg2) {
    print arg1;
    if arg2 then { print 1 } else { print 0 };
    0
}
```

### Example Program

```
int factorial(int n) {
    int result := 1;
    int i := 1;
    while i <= n do {
        result := result * i;
        i := i + 1
    };
    result
}

int main(int n) {
    int fact := factorial(n);
    print fact;
    fact
}
```

## Language Features

- **Variables**: Declare with type and initialize with `:=`
- **Expressions**: Arithmetic, boolean, and comparison operations
- **Blocks**: Use `{ }` to create expression sequences
- **Function Calls**: Call functions with arguments
- **Printing**: Use `print`, `space`, and `newline` for output

## Project Structure

```
.
├── task1/
│   ├── src/
│   │   ├── SimpleLang.g4          # ANTLR grammar definition
│   │   ├── SimpleLangInterpreter.java  # Interpreter implementation
│   │   ├── Main.java               # Entry point
│   │   └── [Generated ANTLR files]
│   └── build.gradle
├── antlr-4.13.1-complete.jar      # ANTLR runtime
├── gradlew                         # Gradle wrapper
└── settings.gradle
```

## License

This project uses ANTLR4, which is licensed under the BSD License. See `ANTLR_LICENSE.txt` for details.

