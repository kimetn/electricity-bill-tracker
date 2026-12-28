package tracker;

import java.math.*;
import java.time.LocalDate;
import java.util.*;
import static tracker.ConEd.check;

record Advice(BigDecimal remaining,BigDecimal daily,BigDecimal over,List<Integer> reached,boolean unusual){}
record Budget(BigDecimal amount,LocalDate start,Integer length,Set<Integer> thresholds){
    Budget {
        check(amount!=null && amount.signum()>0 && amount.scale()<=2 && amount.scale()>=0 && amount.precision()<=10);
        check(length==null || length>0 && length<=100);
        check(thresholds!=null && Set.of(50,75,90,100).containsAll(thresholds));
    }
    Advice assess(Prediction p){
        if(p==null)return null;
        var remaining=amount.subtract(p.spent());
        int left=p.days()-p.observations().size();
        var daily=left==0?null:remaining.max(BigDecimal.ZERO).divide(BigDecimal.valueOf(left),2,RoundingMode.DOWN);
        var reached=thresholds.stream().sorted()
            .filter(t->p.spent().movePointRight(2).compareTo(amount.multiply(BigDecimal.valueOf(t)))>=0).toList();
        var previous=p.observations().reversed().stream().skip(1).limit(7).map(Day::kwh).toList();
        boolean unusual=previous.size()==7 && p.latestUsage().multiply(BigDecimal.valueOf(7))
            .compareTo(previous.stream().reduce(BigDecimal.ZERO,BigDecimal::add).multiply(new BigDecimal("1.5")))>0;
        return new Advice(remaining,daily,p.projected().subtract(amount).max(BigDecimal.ZERO),reached,unusual);
    }
}
record Dashboard(Budget budget,Report report,Advice advice){}
