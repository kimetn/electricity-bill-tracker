package tracker;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static tracker.ConEd.check;

record Day(LocalDate date, BigDecimal kwh, int missing) {}
record History(List<Observation> bills, List<Day> days, int duplicates, int corrections) {}

class Ledger {
    private Budget budget;
    long revision; final Set<String> imports=new HashSet<>();
    Runnable persist=()->{};
    synchronized Snapshot snapshot(){
        var all=new ArrayList<>(bills.values());
        all.addAll(readings.values());
        return new Snapshot(all,budget,preferences,List.copyOf(history),Set.copyOf(generated),Set.copyOf(imports));
    }
    synchronized void restore(Snapshot data){
        merge(data.rows());
        budget=data.budget();
        preferences=data.preferences();
        history.addAll(data.notices());
        generated.addAll(data.generated()); if(data.imports()!=null)imports.addAll(data.imports());
    }
    Preferences preferences=new Preferences(null,false,LocalTime.of(9,0),false);
    final Set<LocalDate> generated=new HashSet<>();
    final List<Notice> history=new ArrayList<>();
    synchronized Dashboard dashboard(Budget update){
        var plan=update==null?budget:update;
        var report=Forecast.report(merge(List.of()),plan==null?null:plan.start(),plan==null?null:plan.length(),null);
        budget=plan; if(update!=null)persist.run();
        return new Dashboard(plan,report,plan==null?null:plan.assess(report.prediction()));
    }
    static final ZoneId NY=ZoneId.of("America/New_York");
    private final TreeMap<LocalDate,Observation> bills=new TreeMap<>();
    private final TreeMap<LocalDateTime,Observation> readings=new TreeMap<>();

    synchronized History merge(List<Observation> rows) {
        var nextBills=new TreeMap<>(bills);
        var nextReadings=new TreeMap<>(readings);
        int duplicates=0, corrections=0;
        for(var row:rows){
            Observation old=row.time()==null ? nextBills.put(row.date(),row)
                : nextReadings.put(row.date().atTime(row.time()),row);
            if(old!=null){
                if(old.kwh().compareTo(row.kwh())==0 && Objects.equals(old.cost(),row.cost())
                    && Objects.equals(old.end(),row.end())) duplicates++;
                else corrections++;
            }
        }
        LocalDate end=null;
        for(var bill:nextBills.values()){
            check(end==null || bill.date().isAfter(end));
            end=bill.end();
        }
        check(nextBills.size()<=600 && nextReadings.size()<=400000);
        if(!nextReadings.isEmpty())
            check(nextReadings.firstKey().plusYears(12).isAfter(nextReadings.lastKey()));
        bills.clear(); bills.putAll(nextBills);
        readings.clear(); readings.putAll(nextReadings); if(!rows.isEmpty())persist.run();
        return new History(List.copyOf(bills.values()),daily(),duplicates,corrections);
    }

    private List<Day> daily(){
        List<Day> result=new ArrayList<>();
        if(readings.isEmpty()) return result;
        LocalDate last=readings.lastKey().toLocalDate();
        for(LocalDate date=readings.firstKey().toLocalDate();!date.isAfter(last);date=date.plusDays(1)){
            var start=date.atStartOfDay();
            var stop=start.plusDays(1);
            var values=readings.subMap(start,stop).values();
            // A fall-back wall clock label without an offset cannot prove both occurrences.
            int expected=(int)Duration.between(start.atZone(NY),stop.atZone(NY)).toMinutes()/15;
            BigDecimal sum=values.stream().map(Observation::kwh).reduce(BigDecimal.ZERO,BigDecimal::add);
            result.add(new Day(date,sum,expected-values.size()));
        }
        return result;
    }
}
