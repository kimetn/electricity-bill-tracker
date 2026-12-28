package tracker;

import org.apache.commons.csv.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.*;
import java.math.BigDecimal;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.zip.*;

record Observation(LocalDate date, LocalDate end, LocalTime time, BigDecimal kwh, BigDecimal cost) {}

@Component
class ConEd {
    private final int limit;
    ConEd(@Value("${tracker.expanded}") int limit) { this.limit = limit; }

    static void check(boolean valid) {
        if (!valid) throw new IllegalArgumentException();
    }

    List<Observation> read(String name, byte[] data) throws IOException {
        check(name != null && data.length > 0 && data.length <= limit);
        List<Observation> result = new ArrayList<>();
        if (name.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            csv(data, result);
        } else {
            check(name.toLowerCase(Locale.ROOT).endsWith(".zip") && data[0]=='P' && data.length>3 && data[1]=='K');
            // ZipFile requires a central directory, unlike a streaming reader on a truncated archive.
            Path temp = Files.createTempFile("import-", ".zip");
            try {
                Files.write(temp, data);
                try (ZipFile archive = new ZipFile(temp.toFile())) {
                    check(archive.size()>0 && archive.size()<=32);
                    int left = limit;
                    for (var entry : Collections.list(archive.entries())) {
                        String path = entry.getName();
                        check(!path.startsWith("/") && !path.contains("..") && !path.contains("\\")
                            && !path.contains(":") && path.toLowerCase(Locale.ROOT).endsWith(".csv"));
                        try (var in = archive.getInputStream(entry)) {
                            byte[] bytes = in.readNBytes(left+1);
                            left -= bytes.length;
                            CRC32 crc = new CRC32();
                            crc.update(bytes);
                            check(left>=0 && crc.getValue()==entry.getCrc());
                            csv(bytes, result);
                        }
                    }
                }
            } finally { Files.deleteIfExists(temp); }
        }
        return result;
    }

    private static BigDecimal number(String value) {
        check(value.matches("(?:[0-9]{1,9}|[0-9]{1,3}(?:,[0-9]{3}){1,2})(?:\\.[0-9]{1,6})?"));
        return new BigDecimal(value.replace(",", ""));
    }

    private void csv(byte[] bytes, List<Observation> out) throws IOException {
        String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        check(!text.contains("\0") && !text.startsWith("PK"));
        int before = out.size();
        Map<String,Integer> columns = new HashMap<>();
        try (CSVParser rows = CSVParser.parse(text.replace("\ufeff",""), CSVFormat.DEFAULT)) {
            for (CSVRecord row : rows) {
                if (columns.isEmpty()) {
                    if (!row.get(0).trim().equalsIgnoreCase("TYPE")) continue;
                    for (int i=0;i<row.size();i++)
                        check(columns.put(row.get(i).trim().toUpperCase(Locale.ROOT),i)==null);
                    continue;
                }
                check(out.size()<150000);
                java.util.function.Function<String,String> get = key -> {
                    Integer index = columns.get(key);
                    check(index!=null && index<row.size());
                    return row.get(index).trim();
                };
                BigDecimal usage = number(get.apply("USAGE (KWH)"));
                if (get.apply("TYPE").equalsIgnoreCase("Electric billing")) {
                    LocalDate start = LocalDate.parse(get.apply("START DATE"));
                    LocalDate end = LocalDate.parse(get.apply("END DATE"));
                    check(!end.isBefore(start) && end.isBefore(start.plusDays(100)));
                    BigDecimal cost = number(get.apply("COST").replaceFirst("^\\$", ""));
                    check(cost.scale()<=2);
                    out.add(new Observation(start,end,null,usage,cost));
                } else {
                    check(get.apply("TYPE").equalsIgnoreCase("Electric usage"));
                    LocalTime time = LocalTime.parse(get.apply("START TIME"));
                    check(time.getMinute()%15==0 && time.getSecond()==0 && time.getNano()==0
                        && time.plusMinutes(14).equals(LocalTime.parse(get.apply("END TIME"))));
                    LocalDate date = LocalDate.parse(get.apply("DATE"));
                    check(!ZoneId.of("America/New_York").getRules().getValidOffsets(date.atTime(time)).isEmpty());
                    out.add(new Observation(date,null,time,usage,null));
                }
            }
        }
        check(out.size()>before);
    }
}
