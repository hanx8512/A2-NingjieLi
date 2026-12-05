# Assessment coverage checklist

| Requirement | Evidence |
| --- | --- |
| Numeric person IDs, name, age and role-specific detail | Person, Staff and Visitor constructors; Part 1 |
| Controlled access and readable object output | Private fields, getters, validation and toString methods |
| Age ordering and recognition of the same visitor | Visitor.compareTo, equals and hashCode |
| Shared attraction model and different cycle rules | Abstract Attraction, Ride and Show |
| Assign/remove staff operators | Part 2 and Part 5 |
| Inspect rides and toilets through one contract | Inspectable and Staff.performInspection; Part 2 |
| Close during inspection and retain its result | Part 2, Part 5 and inspection regression checks |
| Unbounded FIFO queue and informative feedback | Part 3 |
| Record/search/count/display history | Part 4 |
| Sort history by age and independently by two attributes | Part 4; name then ticket type |
| Keep repeated admissions in history | Part 4 and Part 6 |
| Capacity limits, partial batches and cycle counts | Part 5 |
| Refuse unstaffed or closed rides and empty ride queues | Part 5 |
| Run staffed shows even with no audience | Part 5 and Part 8 |
| Hold multiple attractions and retrieve by ID | Part 6 |
| Per-attraction seats and park-wide distinct visitors | Part 6 |
| Save/reload attraction and operator details, queues and histories | Part 7; exact snapshot comparison |
| Missing files, damaged records and proper resource closure | Part 7 and ParkTests |
| Concurrent attraction execution and waiting for workers | Part 8; ExecutorService and Future.get |
| Correct shared total under contention | VisitorCounter; Part 8 and ParkTests |
| Eight logical main sections and independent demonstrations | AssignmentTwo.main and its eight demonstration methods |
| Javadoc and explanatory inline comments | Application source files |

The presentation should point to the four object-oriented pillars and justify
the collection choices. The final submission also needs the GitHub repository
link, WakaTime evidence, OneDrive video link and the required declaration.
