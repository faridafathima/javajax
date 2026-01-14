# Contributing to JavaJax

JavaJax is an Apache 2.0 licensed, community-driven project. We welcome contributions that align with our design principles and code quality standards.

## Code of Conduct

- **Zero-copy philosophy**: Avoid unnecessary memory allocations, especially in hot paths
- **Test-driven development**: Write tests before or alongside code
- **Clear documentation**: Document design decisions and trade-offs
- **Performance-first**: Measure before and after changes using appropriate benchmarks

## License

By contributing to JavaJax, you agree that your contributions will be licensed under the Apache License 2.0. See [LICENSE](LICENSE) for details.

All source files must include the Apache 2.0 license header:

```java
/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
```

## Getting Started

### Prerequisites

- JDK 26 (via SDKMAN recommended)
- Gradle 9.3.0-rc-3 (pinned via wrapper, no installation needed)
- macOS, Linux, or Windows with bash/zsh

### Build & Test

```bash
# Build all modules
./gradlew build

# Run all tests
./gradlew test

# Run specific test
./gradlew core:test

# Check test reports
./gradlew native-interop:test
```

## Design Principles

### 1. Zero-Copy Memory Model

When working with NativeNDArray or tensor operations:
- Use `MemorySegment` directly (no wrapper allocations)
- Avoid `FloatBuffer`, `IntBuffer`, `ByteBuffer` in hot loops
- Prefer `segment.getAtIndex(ValueLayout.JAVA_FLOAT, i)` over buffer wrappers

**Bad:**
```java
FloatBuffer fb = segment.asByteBuffer().asFloatBuffer();  // allocates wrapper
for (int i = 0; i < n; i++) {
    fb.put(i, value);  // repeated allocation overhead
}
```

**Good:**
```java
for (int i = 0; i < n; i++) {
    segment.setAtIndex(ValueLayout.JAVA_FLOAT, i, value);  // zero allocation
}
```

### 2. Arena Lifetime Management

All off-heap memory must be explicitly freed:

```java
try (var scope = Arena.ofConfined()) {
    MemorySegment buf = scope.allocate(1024);
    // use buf
} // automatically freed on scope exit
```

### 3. Panama FFI Integration

When adding native functions:
- Use lazy loading to handle missing libraries gracefully
- Provide fallback Java implementations
- Document C function signatures

```java
private static synchronized void loadLibraryIfNeeded() {
    if (libraryLoaded || loadError != null) return;
    try {
        System.loadLibrary("openxla");
        SYMBOLS = SymbolLookup.loaderLookup();
        libraryLoaded = true;
    } catch (UnsatisfiedLinkError e) {
        loadError = e.getMessage();  // graceful failure
    }
}
```

### 4. Testing Requirements

- Unit tests for all public APIs
- Integration tests for cross-module interactions
- Test data should be minimal and deterministic
- Use JUnit 5 (Jupiter)

```java
@Test
public void testFeatureDescription() {
    // Arrange
    var arr = NativeNDArray.allocate(new int[]{10});
    
    // Act
    arr.set(0, 42.0f);
    
    // Assert
    assertEquals(42.0f, arr.get(0), 1e-6);
}
```

## Code Style

### Naming Conventions

- Classes: `PascalCase` (e.g., `NativeNDArray`)
- Methods: `camelCase` (e.g., `allocate()`)
- Constants: `UPPER_SNAKE_CASE`
- Private fields: prefix with nothing, use `private`

### Comments & Documentation

- Public APIs require JavaDoc
- Complex algorithms need inline comments
- Design decisions should be documented in RESEARCH.md or code comments

```java
/**
 * Allocate a new NativeNDArray with given shape.
 * 
 * @param shape array dimensions
 * @return new NativeNDArray with off-heap storage
 * @throws OutOfMemoryError if allocation fails
 */
public static NativeNDArray allocate(int[] shape) { ... }
```

### Line Length

- Prefer 100 characters (hard limit 120)
- Break long method signatures early

## Commit Messages

Use clear, descriptive commit messages:

```
Add elementwise tensor operations to OpenXLARuntime

- Implement zero-allocation add, multiply, matmul
- Replace FloatBuffer with direct MemorySegment access
- Add test coverage for tensor ops with NativeNDArray
- Reduces GC overhead in large-scale tensor processing

Closes: none
```

## Pull Request Process

1. **Before submitting:**
   - Run `./gradlew test` to ensure all tests pass
   - Add tests for new features
   - Update documentation in markdown files
   - Add license headers to new files

2. **In PR description:**
   - Explain the problem being solved
   - Describe the solution approach
   - Reference any related issues or research cards
   - Include performance impact (if applicable)

3. **Code review criteria:**
   - Aligns with zero-copy philosophy
   - Tests pass and coverage is adequate
   - Documentation is clear
   - License headers present on new files

## Reporting Issues

- Use descriptive titles
- Include JDK version (`java -version`)
- Include Gradle version (`./gradlew --version`)
- Provide minimal reproducible example
- Include relevant error logs

## Benchmarking

For performance-sensitive changes:

```bash
# Compare memory allocations
./gradlew native-interop:test -i 2>&1 | grep -i "allocation\|gc"

# Profile with async-profiler (future)
# See RESEARCH.md for benchmarking roadmap
```

## Design Documentation

- Add research cards to [RESEARCH.md](RESEARCH.md) for experimental work
- Update [SPECC.md](SPECC.md) for architectural changes
- Link from [README.md](README.md) to new documentation

## Questions?

See:
- [DEVELOPMENT.md](DEVELOPMENT.md) - Development setup guide
- [TENSOR_OPERATIONS.md](TENSOR_OPERATIONS.md) - Tensor operations API
- [PANAMA_FFI_GUIDE.md](PANAMA_FFI_GUIDE.md) - Native interop patterns
- [SPECC.md](SPECC.md) - Technical specification

---

**Thank you for contributing to JavaJax!** 🚀
