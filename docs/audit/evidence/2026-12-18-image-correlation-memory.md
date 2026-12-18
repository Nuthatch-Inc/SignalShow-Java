# Reusing one image in circular correlation and convolution

SignalShow's AutoCorrelate operation on a 1024 × 1024 complex image now
allocates about 16 MiB per uncached calculation. The same operation at
`3ef7b06` allocated about 48 MiB. Each array of real or imaginary doubles
occupies 8 MiB. AutoCorrelate previously allocated two arrays for each of
the spectrum, power and inverse result. It now computes power and the
inverse in the two private spectrum arrays.

When both input slots of Correlate or Convolve point to the same data,
[Transforms.circularProduct](../../../src/main/java/signals/operation/Transforms.java)
also skips a second forward transform. The operation checks the identity
of **both** arrays. Two images that share only their real or imaginary
samples still need two transforms. The same code handles
[AutoCorrelate](../../../src/main/java/signals/operation/AutoCorrelateOp.java)
in 1D and 2D without modifying the source or holding spectra between requests.

## Measurements on December 18, 2026

Each pair gives the original value followed by the updated value. The last
row is a single cold evaluation in each build. All other rows report median
time and main-thread allocation over five uncached evaluations after two
warmups. Heap and process peaks span the whole run, including warmup and
verification. All memory values are MiB.

| Operation on one source | Grid | Time (ms) | Allocated per evaluation | Sampled heap peak | Peak resident process |
|---|---:|---:|---:|---:|---:|
| AutoCorrelate | 512 × 512 | 13.01 → 10.02 | 12.02 → 4.02 | 30.1 → 30.1 | 84.0 → 82.8 |
| Correlate | 512 × 512 | 16.65 → 10.39 | 8.03 → 4.02 | 30.1 → 30.1 | 82.8 → 82.9 |
| Convolve | 512 × 512 | 18.09 → 10.87 | 8.03 → 4.02 | 30.1 → 30.1 | 82.8 → 82.2 |
| AutoCorrelate | 1024 × 1024 | 60.66 → 50.92 | 48.03 → 16.03 | 362.4 → 146.4 | 398.1 → 193.8 |
| Correlate | 1024 × 1024 | 85.07 → 50.65 | 32.05 → 16.03 | 273.4 → 146.4 | 306.0 → 194.0 |
| Convolve | 1024 × 1024 | 88.91 → 51.46 | 32.05 → 16.03 | 273.4 → 146.4 | 306.2 → 193.1 |
| AutoCorrelate, cold | 2048 × 1024 | 186.23 → 145.44 | 96.35 → 32.35 | 139.4 → 71.4 | 193.1 → 128.8 |

The [probe](ImageCorrelationMemory.java) ran one source image and one
`OperatorSystem2D` per fresh headless JVM on an Apple M4 Pro, macOS 26.6.2,
OpenJDK 25.0.1, G1 and a 384 MiB heap cap. It cleared the graph result
before each calculation, timed `getFunction()` and reading both channels,
then confirmed that a second lookup returned the cached result. Allocation
comes from the current thread's byte counter. A second thread sampled heap
use about every 2 ms. macOS `time -l` measured maximum resident set size.

Heap samples include uncollected objects and can miss short peaks.
Collection timing explains why the repeated 1024 × 1024 case can have a
larger heap peak than a single larger image. The operating system also
counts native JVM memory. These observations describe one workload on one
computer. Desktop rendering, multiple open projects, retained memory after
collection and maximum usable dimensions remain unmeasured here.

## Independent checks

The centered image contains two 17 × 11 rectangular apertures with complex
weights. The product of their horizontal and vertical overlap counts gives
the number of contributing sample pairs at each shift. The probe applied
the complex weights to these counts, conjugating the second for correlation,
and compared every output pixel of the final evaluation. Maximum absolute
channel error was below 2.87 × 10⁻¹³ in both builds. Both source hashes
were unchanged.

[ImageCorrelationReuseTest](../../../src/test/java/signals/core/ImageCorrelationReuseTest.java)
adds 16 cases. Direct sample-pair sums verify both origins on odd and even
grids and 1D signals. Other checks cover partially shared arrays, a saved
calculation with two links to one source, and the previous result after
editing that source. The focused run passed 349 checks.

## Repeat locally

Use JDK 25 and Maven with the project dependencies available offline.
Compile the probe separately and use the same probe against each build.
Run one command at a time. On macOS, the following example measures
1024 × 1024 AutoCorrelate. Replace the three final arguments with
`correlate 512 512`, `convolve 1024 1024` or `auto 2048 1024` for other rows.

```sh
export MAVEN_OPTS="-Xmx384m -XX:ActiveProcessorCount=2 -Djava.awt.headless=true"
mvn -o -q compile
out=$(mktemp -d)
javac -J-Xmx128m -J-XX:ActiveProcessorCount=2 -d "$out" -cp target/classes docs/audit/evidence/ImageCorrelationMemory.java
jai="$HOME/.m2/repository/javax/media/jai"
cp="target/classes:$jai/jai-core/1.1.3/jai-core-1.1.3.jar:$jai/jai-codec/1.1.3/jai-codec-1.1.3.jar:$out"
flags="-Xms64m -Xmx384m -XX:ActiveProcessorCount=2 -XX:+UseG1GC -Djava.awt.headless=true"
/usr/bin/time -l java -Xms64m -Xmx384m -XX:ActiveProcessorCount=2 -XX:+UseG1GC -Djava.awt.headless=true \
  -cp "$cp" signals.core.ImageCorrelationMemory auto 1024 1024

mvn -o -DargLine="$flags" -Dtest=ImageCorrelationReuseTest,MathSpectralOperationsTest,MathSpectralKernelsTest,SampleCacheWorkflowTest,ImportedFftWorkflowTest,ProjectIOTest,CoordinateAlignmentTest test
```
