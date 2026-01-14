# Quick Reference: Gradle Tasks for JavaJax

## Build & Test Tasks

```bash
# Build everything
./gradlew build

# Run all tests
./gradlew test

# Run specific module
./gradlew :core:test
./gradlew :native-interop:test

# Run specific test class
./gradlew :core:test --tests NativeMemoryTest
./gradlew :native-interop:test --tests OpenXLAInteropTest

# Clean
./gradlew clean
```

## OpenXLA Management Tasks

```bash
# See OS-specific installation options (auto-detects your OS)
./gradlew installOpenXLA

# Check if OpenXLA is installed and accessible
./gradlew checkOpenXLA

# List all available tasks
./gradlew tasks

# List OpenXLA-specific tasks
./gradlew tasks --group openxla
```

## Development Workflow

### First Time Setup

1. **Check Java & Gradle:**
   ```bash
   java -version      # Should be JDK 26
   ./gradlew --version  # Should be 9.3.0-rc-3
   ```

2. **Check OpenXLA:**
   ```bash
   ./gradlew checkOpenXLA
   
   # If not found, see installation options:
   ./gradlew installOpenXLA
   ```

3. **Run Tests:**
   ```bash
   ./gradlew test
   ```

### Daily Development

```bash
# After making changes, run tests
./gradlew test

# Or test a specific module
./gradlew :core:test

# Build JAR artifacts
./gradlew build
```

## Understanding Task Groups

Gradle tasks are organized by group for easy discovery:

```bash
# Build & Release tasks (compile, jar, build)
./gradlew tasks --group "Build"

# Verification tasks (test, check)
./gradlew tasks --group "Verification"

# OpenXLA tasks (installOpenXLA, checkOpenXLA)
./gradlew tasks --group "openxla"

# Documentation tasks (javadoc)
./gradlew tasks --group "Documentation"
```

## Troubleshooting

**"Could not find tools.jar"**
- Ensure JDK 26 is installed: `java -version`
- Check Gradle toolchain: `./gradlew --version`

**"OpenXLA library not found"**
- Tests gracefully skip if OpenXLA missing
- Install with: `./gradlew installOpenXLA`
- Verify with: `./gradlew checkOpenXLA`

**"Preview APIs are not enabled"**
- This is handled automatically by build.gradle
- If you see this, ensure JDK 26 is in use: `which java`

## Environment Variables

For custom OpenXLA paths:

```bash
# macOS
export DYLD_LIBRARY_PATH=/path/to/openxla/lib:$DYLD_LIBRARY_PATH

# Linux
export LD_LIBRARY_PATH=/path/to/openxla/lib:$LD_LIBRARY_PATH

# Windows
set PATH=C:\path\to\openxla\lib;%PATH%
```

Then run tests:
```bash
./gradlew test
```

---

For more detailed information, see:
- [README.md](README.md) – Project overview
- [PANAMA_FFI_GUIDE.md](PANAMA_FFI_GUIDE.md) – OpenXLA & Panama FFI details
- [TESTING.md](TESTING.md) – Testing strategy
