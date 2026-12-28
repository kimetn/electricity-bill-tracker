package tracker;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BudgetTest {
 @Test void boundaries(){
    var budget=new Budget(BigDecimal.valueOf(100),null,30,Set.of(50,75,90,100));
    for(int amount:new int[]{49,50,75,90,100,101}){
        var p=new Prediction(null,30,null,BigDecimal.valueOf(amount),BigDecimal.valueOf(115),null,BigDecimal.TEN,null,
            Collections.nCopies(8,new Day(null,BigDecimal.ONE,0)));
        var a=budget.assess(p);
        assertTrue(a.unusual());
        assertTrue(a.daily().signum()>=0);
        assertEquals(budget.thresholds().stream().filter(t->t<=amount).count(),a.reached().size());
    }
    assertThrows(IllegalArgumentException.class,()->new Budget(BigDecimal.ZERO,null,null,Set.of()));
 }
}
