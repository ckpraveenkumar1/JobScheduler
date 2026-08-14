# Job Scheduler

A small cron-style job scheduler built with Spring Boot. Register jobs on a cron
schedule, have them fire at the right time, and query a full history of each run
(status, duration, timestamps).

## Stack

- Java 17, Spring Boot 2.7.x (web + Spring Data JPA)
- [cron-utils](https://github.com/jmrozanec/cron-utils) for cron parsing / next-run computation
- MariaDB at runtime; H2 in-memory for tests

## Running

Requires a running MariaDB with a `scheduler` database:

```sql
CREATE DATABASE scheduler;
```

Then:

```bash
DB_USER=root DB_PASSWORD=secret mvn spring-boot:run
```

Configuration lives in `src/main/resources/application.yml`
(`DB_USER` / `DB_PASSWORD` env vars override credentials). Schema is created
automatically via Hibernate `ddl-auto: update`.

### Note on the build environment

Maven traffic here is TLS-inspected by a Netskope proxy whose CA is not in the
JVM truststore. `.mvn/jvm.config` points Maven at a truststore that includes the
proxy CA (`/tmp/maven-truststore.jks`). If that file is missing, recreate it by
importing the `caadmin.netskope.com` / `ca.phonepe.eu.goskope.com` certs from the
macOS System keychain into a copy of the JDK `cacerts`.

## API

| Method | Path              | Purpose                                        |
|--------|-------------------|------------------------------------------------|
| POST   | `/jobs`           | Create a job                                   |
| GET    | `/jobs`           | List jobs                                      |
| GET    | `/jobs/{id}`      | Get one job                                    |
| PUT    | `/jobs/{id}`      | Update a job (recomputes next run time)        |
| DELETE | `/jobs/{id}`      | Delete a job                                   |
| GET    | `/jobs/{id}/runs` | Run history for one job, newest-first          |
| GET    | `/runs?limit=N`   | Recent runs across all jobs, newest-first      |

### Job payload

```json
{
  "name": "nightly-report",
  "cronExpression": "0 0 2 * * *",
  "sleepMillis": 500,
  "shouldFail": false
}
```

The demo work each job performs is simply to sleep for `sleepMillis`; setting
`shouldFail: true` makes the run fail, which is useful for exercising the failure
path and its recorded history.

Cron expressions use the six-field Spring/Unix flavour:
`second minute hour day-of-month month day-of-week`.

### Example

```bash
# Register a job that runs every 5 minutes
curl -X POST localhost:8080/jobs -H 'Content-Type: application/json' \
  -d '{"name":"ping","cronExpression":"0 */5 * * * *","sleepMillis":0,"shouldFail":false}'

# See recent runs
curl 'localhost:8080/runs?limit=10'
```

## How scheduling works

A single **poller thread** (`SchedulerEngine`) wakes every
`scheduler.poll-interval-millis` (default 1s). Each tick it asks the database for
jobs whose `nextRunTime <= now`. For every due job it:

1. Computes and persists the **next** run time immediately, so the job cannot be
   picked up again while it is still running (no double-fire).
2. Submits the actual execution to a **fixed thread pool**, so a slow job never
   blocks the poller or other jobs.

`JobExecutor` records history: it writes a `JobRun` in `RUNNING` state, runs the
task, then updates the row with the terminal status (`SUCCESS` / `FAILED`),
finish time, duration, and (on failure) the error message.

### How the next run time is computed

Next-run computation is delegated to cron-utils (`NextRunCalculator`):

1. The cron string is parsed into a per-field model
   (`second, minute, hour, day-of-month, month, day-of-week`).
2. `ExecutionTime.forCron(cron).nextExecution(reference)` takes a reference
   instant and walks **forward** to the smallest future time that satisfies every
   field constraint. Conceptually it checks the current candidate against each
   field; if a field doesn't match, it advances that field to its next valid
   value and **carries over** into the higher unit (second → minute → hour → day →
   month) when a field rolls past its maximum, resetting the lower fields.
3. The result is converted back to an `Instant`.

Because the poller only checks every poll interval, that interval bounds firing
precision (e.g. with a 1s interval a job due at `10:00:00.000` fires within ~1s).

## Tests

```bash
mvn test
```

Coverage includes:

- **Next-run computation** — deterministic checks with a fixed clock, including
  hour/boundary carry-over and invalid expressions.
- **Execution history** — a successful run and a failed run are both recorded with
  correct status, duration and timestamps.
- **Scheduler integration** — a due job actually fires and records a run, and its
  next run time advances.
- **Run ordering** — history is returned newest-first.
- **REST/CRUD** — create (201), invalid cron (400), missing job (404), full CRUD
  lifecycle, and the recent-runs endpoint.