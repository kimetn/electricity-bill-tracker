package tracker;

import java.math.*;
import java.time.*;
import java.util.*;
import static java.math.RoundingMode.HALF_UP;
import static java.time.temporal.ChronoUnit.DAYS;
import static tracker.ConEd.check;

record Prices(BigDecimal supply, BigDecimal delivery, BigDecimal fixed, BigDecimal taxPercent){
    Prices {
        for(var value:new BigDecimal[]{supply,delivery,fixed,taxPercent})
            check(value!=null && value.signum()>=0 && value.scale()<=8 && value.scale()>=0 && value.precision()<=14);
    }
    BigDecimal estimate(BigDecimal kwh,int elapsed,int length){
        var base=fixed.multiply(BigDecimal.valueOf(elapsed)).divide(BigDecimal.valueOf(length),12,HALF_UP);
        return base.add(supply.add(delivery).multiply(kwh))
            .multiply(BigDecimal.ONE.add(taxPercent.movePointLeft(2))).setScale(2,HALF_UP);
    }
}

record Prediction(LocalDate start,int days,LocalDate through,BigDecimal spent,BigDecimal projected,
                  BigDecimal latestCost, BigDecimal latestUsage, BigDecimal effective, List<Day> observations){}
record Trial(LocalDate start,int days,BigDecimal estimate,BigDecimal error){}
record Report(Prediction prediction,List<Trial> trials){}

class Forecast {
    static Prediction predict(History history,LocalDate start,int length,Prices custom){
        check(length>0 && length<=100 && start!=null);
        BigDecimal rate=null;
        if(custom==null){
            var prior=history.bills().stream().filter(b->b.end().isBefore(start) && b.kwh().signum()>0).toList();
            if(prior.isEmpty()) return null;
            var last=prior.getLast();
            rate=last.cost().divide(last.kwh(),10,HALF_UP);
            custom=new Prices(rate.setScale(8,HALF_UP),BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO);
        }
        var days=new ArrayList<Day>();
        var total=BigDecimal.ZERO;
        for(var day:history.days()){
            if(day.date().isBefore(start))continue;
            if(days.size()==length || day.missing()!=0 || !day.date().equals(start.plusDays(days.size())))break;
            days.add(day);
            total=total.add(day.kwh());
        }
        if(days.isEmpty())return null;
        var latest=days.getLast();
        var predictedUsage=total.multiply(BigDecimal.valueOf(length)).divide(BigDecimal.valueOf(days.size()),10,HALF_UP);
        return new Prediction(start,length,latest.date(),custom.estimate(total,days.size(),length),
            custom.estimate(predictedUsage,length,length),custom.estimate(latest.kwh(),1,length),latest.kwh(),rate,days);
    }

    static Report report(History h,LocalDate start,Integer length,Prices prices){
        List<Trial> trials=new ArrayList<>();
        for(var bill:h.bills()){
            int span=(int)DAYS.between(bill.date(),bill.end())+1;
            for(int window:new int[]{7,14,21}){
                if(window>=span)continue;
                var prefix=h.days().stream().filter(d->d.date().isBefore(bill.date().plusDays(window))).toList();
                var p=predict(new History(h.bills(),prefix,0,0),bill.date(),span,null);
                if(p!=null && p.observations().size()==window)
                    trials.add(new Trial(bill.date(),window,p.projected(),p.projected().subtract(bill.cost())));
            }
        }
        if(!h.bills().isEmpty()){
            var last=h.bills().getLast();
            if(start==null)start=last.end().plusDays(1);
            if(length==null)length=(int)DAYS.between(last.date(),last.end())+1;
        }
        return new Report(start==null||length==null?null:predict(h,start,length,prices),trials);
    }
}
