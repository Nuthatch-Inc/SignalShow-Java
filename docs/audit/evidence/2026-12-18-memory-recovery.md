# Opening a large project with limited memory

December 18, 2026. BUG-132. Mac M4 Pro, JDK 25. The project worker
already protected the current document. At `7d6a95b` it showed only
“Java heap space” when a valid project ran out of memory.

## What happens in the application

[ConstrainedProject](ConstrainedProject.java) created a valid 4096 × 2048
two-channel project of 134,217,995 bytes. Its two sample arrays alone
use 128 MiB. It reopened and checked the dimensions and the first complex
sample with a 512 MiB heap. A separate [packaged desktop test](../../../scripts/LowMemoryDesktopCheck.java)
used the same bytes with two lower limits.

| Test heap | Observed behavior |
|---|---|
| 128 MiB | The sample arrays alone fill the heap. The reader now stops before allocating the next channel and suggests a smaller project. |
| 160 MiB with a 32 MiB buffer standing in for other documents | The arrays fit the nominal limit. The file worker reported an allocation failure. The app suggested a smaller file or closing unused signals already saved. |

Each run started with 128 complex pairs and a previous save. Both retained
the selected document, its samples, the previous folder and the bytes of
the saved file. The original project hash was unchanged. After each refusal
Save Project and Open Project succeeded for a new file, with every sample
intact. These limits apply only to the disposable JVMs.

## Other file paths

[Shared error messages](../../../src/main/java/signals/io/FileFailure.java)
also cover worker failures during complex import, sample loading, project
saving and export. A component test injected a wrapped allocation failure
into the text reader, checked both the visible and accessible message and
retried with four values. An export test injected failure after part of
the second temporary file was written. It left the earlier file untouched,
removed both staged files and allowed a new save. These are controlled
failures. They do not establish recovery from general JVM exhaustion,
a native crash, rendering failure or an operating-system termination.

The offline package passed 2,116 tests. The previous project and image
checks also passed in separate processes. All desktop exercises exited.

## Repeat on a Mac

Run after the package build, with no other test app running. The generator
writes only to a new temporary directory. The two desktop checks run one
at a time with their own preferences.

```sh
out=$(mktemp -d)
jar=target/signalshow-1.2.7.jar
javac -cp "$jar" -d "$out" docs/audit/evidence/ConstrainedProject.java scripts/ProjectDesktopCheck.java scripts/LowMemoryDesktopCheck.java
java -Djava.awt.headless=true -Xmx512m -cp "$out:$jar" signals.core.ConstrainedProject "$out"
for cap in 128 160; do
    home=$(mktemp -d "$TMPDIR/swing-check-XXXXXXXX")
    java -Xmx${cap}m -Duser.home="$home" -cp "$out:$jar" LowMemoryDesktopCheck "$out"
done
```
