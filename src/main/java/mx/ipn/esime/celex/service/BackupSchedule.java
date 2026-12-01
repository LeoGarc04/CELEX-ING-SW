package mx.ipn.esime.celex.service;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

@Component
public class BackupSchedule {
  private final CronExpression expression;
  private final ZoneId zone;
  private final Clock clock;

  public BackupSchedule(@Value("${celex.backup.cron}") String cron,
      @Value("${celex.zone}") String zone, Clock clock) {
    this.expression = Scheduled.CRON_DISABLED.equals(cron) ? null : CronExpression.parse(cron);
    this.zone = ZoneId.of(zone);
    this.clock = clock;
  }

  public ZonedDateTime now() {
    return ZonedDateTime.now(clock).withZoneSameInstant(zone);
  }

  public ZonedDateTime nextRun() {
    return expression == null ? null : expression.next(now());
  }

  public String description() {
    return expression != null && expression.equals(CronExpression.parse("0 0 18 * * SAT"))
        ? "Sábados a las 18:00" : "Horario personalizado";
  }

  public String zone() {
    return zone.getId();
  }
}
