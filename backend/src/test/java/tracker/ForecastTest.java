package tracker;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForecastTest {
    @Test void charges(){
        var prices=new Prices(new BigDecimal("0.10"),new BigDecimal("0.20"),BigDecimal.TEN,BigDecimal.TEN);
        assertEquals(new BigDecimal("4.40"),prices.estimate(BigDecimal.TEN,3,30));
    }
    @Test void cutoff(){
        var start=LocalDate.of(2026,1,1);
        var bills=List.of(new Observation(start.minusDays(28),start.minusDays(1),null,BigDecimal.TEN,BigDecimal.ONE),
            new Observation(start,start.plusDays(29),null,BigDecimal.TEN,BigDecimal.TEN));
        List<Day> days=new ArrayList<>();
        for(int i=0;i<21;i++)days.add(new Day(start.plusDays(i),i<7?BigDecimal.ONE:BigDecimal.TEN,0));
        var report=Forecast.report(new History(bills,days,0,0),null,null,null);
        assertNull(report.prediction());
        assertEquals(3,report.trials().size());
        assertEquals(new BigDecimal("-7.00"),report.trials().getFirst().error());
    }
}
