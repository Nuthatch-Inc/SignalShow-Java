# Large exports and choosing a previous file

The December 17 follow-up to BUG-082 passed all 72 focused file checks.
The new tests cover a responsive event loop while the writer waits, overwrite
confirmation on Swing and selecting a previous file as the next export target.
They use generated samples and temporary folders on macOS arm64 with Java
25.0.1 and offline Maven 3.9.11.

## Browse

Previously, selecting `Trial.3_REAL_PART.CSV` with PNG selected could create
`Trial.3_REAL_PART_REAL_PART.png`. Choosing a JPEG screenshot could still
produce PNG. Browse now selects a supported format from the filename and
keeps the original extension spelling. In a multi-part export, an existing
channel file supplies the prefix. The longest suffix wins so that
`LOG_SQUARED_MAGNITUDE` stays distinct from `MAGNITUDE`. Typed prefixes and
new names keep their literal suffixes. A selection alone leaves saved settings
unchanged.

## Responsiveness

Writing all selected parts on the Swing event thread blocked painting and
input. A worker now writes and stages the files. Swing owns confirmation,
completion and saved preferences. The dialog keeps editing modal during
export.

A 5 ms Swing timer measured gaps between dispatched events, including the
start and end of each export. For each format, one warmup pair preceded
three alternating direct and background runs. The table reports medians in
milliseconds. Each test included output planning, staging and file replacement.
The gap columns report the longest gap in each run.

| Eight files | Total bytes | Direct write | Worker write | Direct gap | Worker gap |
|---|---:|---:|---:|---:|---:|
| CSV | 133,530,390 | 428.35 | 439.40 | 428.50 | 9.81 |
| PNG | 427,756 | 258.43 | 252.12 | 259.20 | 7.76 |

The CSV worker took about 11 ms longer and let Swing process 60–66 events.
The direct runs processed none. The generated centered 1024 × 1024 image
used `(1 + k % 7) exp(0.13 i k)` at each row-major sample index `k`. The
isolated timing probe used a 320 MiB heap, a headless modal loop and automatic
approval for its own temporary outputs. These timings exclude native dialogs,
human response time, network storage and the desktop renderer.

For repeatable checks, run
`mvn -o -Djava.awt.headless=true -Dtest=ExportOptionsTest,ImageExportWorkflowTest,ComplexDataWorkflowTest,SampledImageOpeningWorkflowTest,SavePathTest,OutputFileTest test`.
The retained responsiveness test waits for an event while the writer works
instead of setting a machine-specific timing threshold. Verify progress,
focus and return from cancellation on packaged desktops.
