# SimpleLang Interpreter

A simple programming language interpreter built with Java and ANTLR4. It parses and executes SimpleLang programs with support for functions, variables, control flow, and basic I/O.

## What is this?

SimpleLang is a minimal programming language that supports:
- Functions with typed parameters
- Variables (int, bool, unit types)
- Control flow (if/else, while loops, repeat-until)
- Arithmetic and logical operations
- Print statements for output

## Why is it useful?

This project demonstrates how to build a language interpreter from scratch using ANTLR4 for parsing. It's a good example of:
- Grammar-based language parsing
- Abstract syntax tree traversal
- Type checking
- Expression evaluation
- Function call handling with scoping

## How it works

The interpreter uses ANTLR4 to parse SimpleLang source code into an abstract syntax tree, then walks the tree to execute the program. It maintains a call stack for function invocations and tracks variable scopes.

## How to use

### Via IntelliJ IDEA

1. **Open the project:**
   - Open IntelliJ IDEA
   - File → Open → Select the `coursework` folder
   - IntelliJ should detect it as a Gradle project

2. **Build the project:**
   - IntelliJ will automatically sync Gradle dependencies
   - Or run: `./gradlew build` in the terminal

3. **Run a program:**
   - Create a `.simp` file with your SimpleLang code (or use an existing one)
   - Right-click on `Main.java` → Run 'Main.main()'
   - Or create a run configuration:
     - Run → Edit Configurations
     - Add new Application configuration
     - Main class: `Main`
     - Program arguments: (optional) command-line args like `5 true`
     - Redirect input from: your `.simp` file

4. **Alternative - Use Gradle run task:**
   - Open the Gradle tool window (View → Tool Windows → Gradle)
   - Navigate to `task1` → Tasks → application → `run`
   - Double-click to run (it will read from stdin)

### Via Command Line

```bash
# Build
./gradlew build

# Run (reads from stdin)
./gradlew run

# Or compile and run manually
java -cp "task1/build/classes/java/main:antlr-4.13.1-complete.jar" Main < yourfile.simp
```

## Example Program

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

Every program needs a `main` function. Pass arguments via command line or program arguments in IntelliJ.

## Project Structure

- `task1/src/SimpleLang.g4` - ANTLR grammar definition
- `task1/src/SimpleLangInterpreter.java` - The interpreter implementation
- `task1/src/Main.java` - Entry point
- `antlr-4.13.1-complete.jar` - ANTLR runtime library
