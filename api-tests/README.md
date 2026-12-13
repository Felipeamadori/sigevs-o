# API Unit Tests (examples)

Examples of the automated unit tests that bind SIGEVS-O to the
implementation (SIGEVS API, Java 21 / Spring Boot 3): one test per
competency question (36) plus the tests of the collection time-window axiom
AX-SEQ-06 (6), 42 in total.

| File | Scope | Tests |
|------|-------|-------|
| `CoreCompetencyQuestionsTest.java` | Core | 7 (CQ-CORE-01..07) |
| `InvestigationCompetencyQuestionsTest.java` | Sanitary Investigation | 9 (CQ-INV-01..09) |
| `ResponseCompetencyQuestionsTest.java` | Sanitary Response | 14 (CQ-RES-01..14) |
| `FieldActionsCompetencyQuestionsTest.java` | Field Actions | 6 (CQ-CAM-01..06) |
| `CollectionTimeWindowAxiomTest.java` | Axiom AX-SEQ-06 | 6 |

## What the tests bind

- **Model paths**: each competency-question test exercises, without a
  database, the implementation path that answers the question. Repositories and
  external services are mocked; the mappers are the real ones whenever the
  answer depends on what they expose, so the assertions check the returned
  data and not only the number of results. Examples:
  - CQ-RES-02/03: `ResponseTeamService` reports each team with its cycle, and
    each member with the role played in the team;
  - CQ-RES-04: a barrier references a single cycle, and the per-cycle query
    returns only that cycle's barriers;
  - CQ-RES-10 and CQ-CAM-01: `ResponseAreaService` lists the properties of each
    operational area, separating visited and pending ones;
  - CQ-INV-04/05: `SanitaryAnalysisService.findMovementsForAnalysis` returns
    the direct contacts of a target, enriched with registry data; the indirect
    contact is obtained by re-applying the query to each contact found;
  - CQ-INV-07: the specification sent to the repository filters on
    `isActive = true`;
  - CQ-INV-08: the municipalities of the affected area are resolved once each
    and drawn as infected zones of the investigation;
  - CQ-INV-01: the radius filter is delegated to the repository query, and the
    service computes the haversine distance (in meters) of each property.
- **Structural checks**: CQ-INV-02 (no `UNIQUE` on target per analysis),
  CQ-RES-04 and CQ-RES-07 (a single cycle reference per barrier and per team).
- **Formal axioms**:
  - AX-SEQ-04 (a visit can be reopened) and the property-level visit status
    behind AX-SEQ-03 are bound to the `visitaConcluida` attribute (CQ-CAM-02:
    pending, completed, reopened).
  - AX-SEQ-06 (collection time window) is bound to
    `SubmissionService.validateZoneStatus`: a collection before the start or
    after the end of the zone-per-cycle window is rejected; a collection inside
    the window passes (the end date is inclusive in America/Sao_Paulo time); a
    zone without dates is open unless it is closed.
- **Enumerated types**: ZoneType (CQ-INV-06), ResponseBarrierType/Role
  (CQ-RES-11) and SpeciesCategory (CQ-INV-09) are checked in the tests of the
  questions that use them.

Not covered by this suite: AX-SEQ-01 (unique cycle per response) and
AX-CARD-01 (single summons per person per response) rely on the
`UNIQUE(cycle_number, response_id)` and `UNIQUE(user_id, response_id)`
constraints of the database schema, which tests without a database do not
exercise.

The suite runs without external infrastructure (42/42 passing) and is part of
the API build routine:

```bash
./mvnw test -Dtest='*CompetencyQuestionsTest,CollectionTimeWindowAxiomTest'
```

It complements the Python validation scripts in `scripts/` (SPARQL answers
over a populated scenario, TBox structure checks, model/OWL sync, HermiT
reasoning, and the AX-SEQ-06 and event-state checks of
`validate_time_window.py`).
