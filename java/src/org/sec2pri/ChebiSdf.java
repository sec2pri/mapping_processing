package org.sec2pri;

import java.io.*;
import java.util.*;
import java.util.regex.*;

public final class ChebiSdf {
    private static final Pattern HEADER = Pattern.compile("^>\\s*<([^>]+)>\\s*$");
    private ChebiSdf() {}
    public static void main(String[] args) throws Exception {
        if (args.length != 5) throw new IllegalArgumentException("Usage: ChebiSdf <input.sdf> <outputDir> <version> <date> <provider>");
        MappingData data = parse(new File(args[0]));
        OutputWriter.writeAll(data, new SourceConfig("ChEBI", "Ce", args[2], "CHEBI", args[3], args[4]), new File(args[1]));
    }
    static MappingData parse(File file) throws IOException {
        MappingData data = new MappingData();
        try (BufferedReader in = new BufferedReader(new FileReader(file))) {
            Map<String,List<String>> props = new LinkedHashMap<>();
            String key=null,line; List<String> values=new ArrayList<>();
            while ((line=in.readLine())!=null) {
                if ("$$$$".equals(line.trim())) { store(props,key,values); record(props,data); props.clear(); key=null; values=new ArrayList<>(); continue; }
                Matcher m=HEADER.matcher(line);
                if (m.matches()) { store(props,key,values); key=norm(m.group(1)); values=new ArrayList<>(); }
                else if (key!=null) { if (line.trim().isEmpty()) { store(props,key,values); key=null; values=new ArrayList<>(); } else values.add(line.trim()); }
            }
            store(props,key,values); if(!props.isEmpty()) record(props,data);
        }
        return data;
    }
    private static void record(Map<String,List<String>> p, MappingData data) {
        String id=first(p,"CHEBI ID"); if(id.isEmpty()) return;
        MappingData.Entity e=data.entity(id);
        e.setLabel(first(p,"CHEBI NAME","NAME"));
        for(String s:values(p,"SECONDARY CHEBI ID","SECONDARY ID")) data.addPair(id,e.primaryLabel,s,"");
        for(String s:values(p,"SYNONYM","SYNONYMS")) e.addSynonym(s);
    }
    private static void store(Map<String,List<String>> p,String k,List<String> v){ if(k!=null) p.computeIfAbsent(k,x->new ArrayList<>()).addAll(v); }
    private static List<String> values(Map<String,List<String>> p,String... keys){ List<String> r=new ArrayList<>(); for(String k:keys) r.addAll(p.getOrDefault(norm(k),Collections.emptyList())); return r; }
    private static String first(Map<String,List<String>> p,String... keys){ List<String> v=values(p,keys); return v.isEmpty()?"":v.get(0); }
    private static String norm(String s){ return s.trim().replaceAll("\\s+"," ").toUpperCase(Locale.ROOT); }
}
