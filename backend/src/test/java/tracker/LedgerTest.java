package tracker;
import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LedgerTest {
    Observation row(String date,int kwh){
        return new Observation(LocalDate.parse(date),null,LocalTime.MIDNIGHT,BigDecimal.valueOf(kwh),null);
    }
    @Test void gapsAndReplacements(){
        Ledger ledger=new Ledger();
        var first=row("2026-03-08",1);
        ledger.merge(List.of(first));
        var history=ledger.merge(List.of(first,row("2026-03-08",2),row("2026-03-10",1)));
        assertEquals(1,history.duplicates());
        assertEquals(1,history.corrections());
        assertEquals(91,history.days().getFirst().missing());
        assertEquals(BigDecimal.TWO,history.days().getFirst().kwh());
        assertEquals(96,history.days().get(1).missing());
        assertEquals(99,new Ledger().merge(List.of(row("2026-11-01",1))).days().getFirst().missing());
    }
}
