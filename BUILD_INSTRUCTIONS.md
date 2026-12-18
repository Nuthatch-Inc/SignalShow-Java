# Build SignalShow for Java

Use a JDK 25 installation and Maven 3.8 or newer. Check `mvn -version`
to see which JDK Maven uses. Run the commands below at the repository root.

## Set up Java Advanced Imaging

If your Maven repository lacks JAI 1.1.3, install the two bundled JARs once.

```sh
mvn install:install-file -Dfile=legacy-build/jai_core.jar \
  -DgroupId=javax.media.jai -DartifactId=jai-core -Dversion=1.1.3 -Dpackaging=jar
mvn install:install-file -Dfile=legacy-build/jai_codec.jar \
  -DgroupId=javax.media.jai -DartifactId=jai-codec -Dversion=1.1.3 -Dpackaging=jar
```

## Test and run

```sh
mvn -Djava.awt.headless=true package
./run.sh
```

Maven runs the tests and creates the executable
`target/signalshow-<version>.jar`. The version comes from `pom.xml`.
After a source change, run the package command again before using
`./run.sh`. The script reuses a JAR if one already exists. Use
`mvn -Djava.awt.headless=true test` for the tests alone.

## Optional Swing file check on macOS

Quit the previous instance first. This integration check opens a test window
and drives its File menu and dialogs in the test process. It writes only to
a fresh temporary home. Use the current executable JAR from the package step.

```sh
project_jar=$(find target -maxdepth 1 -name 'signalshow-*.jar' -print -quit)
test_home=$(mktemp -d "${TMPDIR:-/tmp}/swing-check-XXXXXXXX")
java -Duser.home="$test_home" -cp "$project_jar" scripts/ProjectDesktopCheck.java
```

The test checks project names, cancellation, replacement, linked samples,
menu availability and error recovery. It exits with the test frame closed.
A keyboard or screen reader check uses a different path.
