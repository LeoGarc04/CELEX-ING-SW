package mx.ipn.esime.celex;

import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import mx.ipn.esime.celex.service.BackupSchedule;
import org.junit.jupiter.api.Test;

class BackupScheduleTest {
  private BackupSchedule at(String instant) {
    // The machine clock is UTC; the backup must still follow Mexico City time.
    return new BackupSchedule("0 0 18 * * SAT", "America/Mexico_City",
        Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
  }

  @Test
  void saturdayRunUsesMexicoCityTimeDespiteTheMachineZone() {
    assertEquals(ZonedDateTime.parse("2026-12-05T18:00:00-06:00[America/Mexico_City]"),
        at("2026-12-05T23:59:59Z").nextRun());
  }

  @Test
  void afterTheSaturdayTriggerItAdvancesToTheFollowingSaturday() {
    assertEquals(ZonedDateTime.parse("2026-12-12T18:00:00-06:00[America/Mexico_City]"),
        at("2026-12-06T00:00:00Z").nextRun());
  }

  @Test
  void weeklyScheduleCrossesTheYearBoundary() {
    assertEquals(ZonedDateTime.parse("2027-01-02T18:00:00-06:00[America/Mexico_City]"),
        at("2026-12-27T00:00:01Z").nextRun());
  }

  @Test
  void configuredScheduleAndDisabledAutomaticBackupsAreRespected() {
    Clock clock = Clock.fixed(Instant.parse("2026-12-05T23:59:59Z"), ZoneOffset.UTC);
    assertEquals(ZonedDateTime.parse("2026-12-06T03:00:00-06:00[America/Mexico_City]"),
        new BackupSchedule("0 0 3 * * SUN", "America/Mexico_City", clock).nextRun());
    assertNull(new BackupSchedule("-", "America/Mexico_City", clock).nextRun());
  }
}
