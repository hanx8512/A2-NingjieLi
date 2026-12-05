# PROG2004 Assessment 2

**Student:** Ningjie Li  
**Project:** Theme park attraction and visitor management

This Java console application models one day of park operation. Staff operate
rides and shows, visitors join FIFO waiting lines, and completed admissions enter
each attraction's history. The park supports ID lookup, attendance reports,
text-file backup and recovery, and concurrent attraction operation.

## Run

Use JDK 17 or newer. The project has no external Java dependencies and does not
require Maven or Gradle.

On Windows, double-click `run.cmd`, or run:

```powershell
.\run.ps1
.\run.ps1 -Test
```

The PowerShell script looks for a JDK in `JAVA_HOME`, on `PATH`, or in the VS Code
Java extension. The `-Test` option runs the separate regression checks after the
eight-part demonstration.

On macOS or Linux:

```sh
sh run.sh
```

Manual compilation and execution from the project directory:

```text
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java test/*.java
java -Dfile.encoding=UTF-8 -cp out AssignmentTwo
java -Dfile.encoding=UTF-8 -cp out ParkTests
```

Create `out` first when compiling manually. In an IDE, open the project, mark
`src` as a source folder, choose JDK 17 or newer, and run `AssignmentTwo.main`.
Set the working directory to the project root so generated data stays inside it.

## Eight demonstrations

`AssignmentTwo.main` has eight commented sections. Each section calls a method
that builds its own scenario and prints the results.

| Part | Demonstrated behaviour | Main classes |
| --- | --- | --- |
| 1 | Validated people, readable details, age ordering and visitor identity | `Person`, `Staff`, `Visitor` |
| 2 | Rides and shows, operator assignment/removal, ride and toilet inspection | `Attraction`, `Ride`, `Show`, `Toilet`, `Inspectable` |
| 3 | Add, display and remove visitors in FIFO order; safe empty-queue handling | `Attraction` |
| 4 | History recording, membership, count, original order and two sorted views | `Attraction`, `VisitorNameTicketComparator` |
| 5 | Capacity-limited batches, history transfer, cycle counts and refusal cases | `Attraction`, `Ride`, `Show` |
| 6 | ID lookup, duplicate-ID rejection, seats served and distinct people | `ThemePark` |
| 7 | Complete backup/restore, exact detail comparison, missing/corrupt files | `ParkStorage` |
| 8 | Pool workers, waiting for completion and a synchronised shared counter | `AttractionRunner`, `ThemePark`, `VisitorCounter` |

Expected final demonstration output:

```text
Total admissions (repeat visits included): 9
Distinct visitors: 8
All eight parts completed. Demonstration checks passed: 43
```

Worker messages may appear in a different order on different runs because
attractions run concurrently. The final totals stay the same.

## Design

`Person` holds the common immutable ID, name and age for `Staff` and `Visitor`.
Constructors reject invalid values. Each subtype adds its own role information:
a staff role or a visitor ticket type. Numeric IDs are stored as strings so leading
zeroes are preserved. Visitor equality and hashing both use the ID.

`Attraction` is abstract. It contains the shared queue, history, operator,
capacity and cycle count. Its `runCycle` method performs the common batch logic,
while `Ride` and `Show` supply different refusal rules. A ride refuses an empty
queue or an inspection closure; a show allows an empty performance. Both require
an operator. A refused cycle returns `-1`, an empty performance returns `0`, and
a successful nonempty cycle returns the number admitted.

`Inspectable` is a separate interface because inspection also applies to toilets,
which are not attractions. Staff use the same interface to inspect either a ride
or a toilet. Starting an inspection closes the facility; finishing records the
outcome and reopens it. The demonstration checks that a closed ride cannot run and
a closed toilet cannot be used.

| Object-oriented pillar | Concrete use and reason |
| --- | --- |
| Encapsulation | Private fields, validated constructors and collection copies prevent callers from silently corrupting state. |
| Inheritance | Staff and Visitor reuse Person; Ride and Show reuse Attraction's shared serving behaviour. |
| Abstraction | Abstract classes represent common concepts; Inspectable defines only the capabilities needed for inspection. |
| Polymorphism | Attraction references use the ride/show-specific refusal rule; Staff accepts either inspectable facility through one interface. |

## Collections

| Collection/mechanism | Purpose and choice |
| --- | --- |
| `Queue<Visitor>` with `LinkedList` | An unbounded FIFO line: offer at the tail and poll from the head. |
| `List<Visitor>` with `ArrayList` | A growing admission history that preserves repeated visits and original order. |
| `Iterator<Visitor>` | Traverses a history or queue snapshot for display. |
| `Comparable<Visitor>` | Natural ascending age order, with ID as a deterministic tie-breaker. |
| `Comparator<Visitor>` | Independent ordering by name, then ticket type for matching names. |
| `HashMap<String, Attraction>` | Direct attraction lookup by its unique ID without scanning a list. |
| `HashSet<Visitor>` | Unites all histories into a set of distinct visitors using ID equality. |

Sorted displays use copies, preserving the original admission history. A visitor
can legitimately occur several times in a history. Only the park's distinct-person
report removes duplicates. The shared admission counter counts every history
entry, including those present before registration or loaded during recovery.

## Persistence

`ParkStorage` uses buffered UTF-8 readers and writers with try-with-resources.
A backup starts with `PARK|1|name`, followed by attraction, operator, queue and
history records. Records refer to attractions by ID. Queue and history records
are written in their existing order. The format also preserves capacity, cycle
counts, inspection results and whether a ride is currently closed.

Percent signs, separators and embedded line breaks are escaped. This keeps a
single record on each physical line while retaining Unicode names and details.
The loader validates fields before applying a record. A malformed record is
reported and skipped; later valid records remain recoverable. A missing file or
unsupported header produces an empty recovery park. An I/O failure after some
records have loaded retains those recovered records and reports the failure.

Take a backup after attraction workers have finished. Backup is not intended as a
transactional snapshot during active concurrent operation. This program models
one day and the saved attractions; toilets are demonstrated separately in Part 2.

## Concurrency

`ThemePark.runConcurrently` submits one `AttractionRunner` per attraction to a
fixed pool of at most four workers. It calls `Future.get` for every task before
printing the final total, and shuts down the pool. Each attraction synchronises
access to its mutable state. `VisitorCounter.add` and `getTotal` are synchronised
to prevent lost updates when different attractions record admissions together.

## Verification and files

The project was compiled with `--release 17 -Xlint:all -Werror` on the available
JDK 25 runtime. The eight-part demonstration passed 43 checks. The separate
`ParkTests` suite passed 75 checks, covering validation, ordering, closure rules,
duplicate admissions, complete UTF-8 restoration, malformed records and file
errors. It also served 2,000 admissions across eight attractions and verified
160,000 contended shared-counter updates.

- `src/`: application source files, including `AssignmentTwo.java`.
- `test/`: standalone behavioural regression checks.
- `evidence/`: actual demonstration and test output from the verified run.
- `data/`: generated backup and test fixtures, recreated when the program runs.
- `out/`: generated class files; excluded from version control.

The application prints every meaningful state change, together with attraction
IDs and worker names where applicable, so the complete simulation can be followed
from the console.
