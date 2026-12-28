package tracker;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotificationsTest {
 @Test void schedule(){
    var ledger=new Ledger();
    var date=LocalDate.of(2026,1,2);
    var rows=new ArrayList<Observation>();
    rows.add(new Observation(date.minusDays(1),date.minusDays(1),null,BigDecimal.TEN,BigDecimal.ONE));
    for(int i=0;i<96;i++)rows.add(new Observation(date,null,LocalTime.MIDNIGHT.plusMinutes(15*i),BigDecimal.ONE,null));
    ledger.merge(rows);
    ledger.dashboard(new Budget(BigDecimal.TEN,null,30,Set.of(50)));
    var now=date.plusDays(1).atTime(8,0).atZone(Ledger.NY);
    Delivery simulator=(phone,text)->"SIMULATED";
    Notifications.generate(ledger,now,true,simulator);
    assertTrue(ledger.history.isEmpty());
    ledger.preferences=new Preferences("+12025550123",true,LocalTime.of(8,0),false);
    Notifications.generate(ledger,now.minusMinutes(1),false,simulator);
    Notifications.generate(ledger,now.plusDays(1),false,simulator);
    assertTrue(ledger.history.isEmpty());
    Notifications.generate(ledger,now,false,simulator);
    Notifications.generate(ledger,now,true,simulator);
    assertEquals(1,ledger.history.size());
    assertTrue(ledger.history.getFirst().text().contains("96 kWh"));
    ledger.generated.clear();
    Notifications.generate(ledger,now,true,(phone,text)->{throw new IllegalStateException();});
    assertEquals("FAILED",ledger.history.getFirst().status());
    new Notifications().configure(ledger,new Preferences(null,false,null,false),false);
    assertNull(ledger.preferences.phone());
 }
}
