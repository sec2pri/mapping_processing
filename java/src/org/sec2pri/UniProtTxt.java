package org.sec2pri;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.zip.GZIPInputStream;
public final class UniProtTxt{
 private UniProtTxt(){}
 public static void main(String[]a)throws Exception{if(a.length!=8)throw new IllegalArgumentException("Usage: UniProtTxt <fasta[.gz]> <delac_sp.txt> <sec_ac.txt> <outputDir> <version> <date> <provider> <systemCode>");MappingData d=new MappingData();fasta(a[0],d);secondary(a[2],d);deleted(a[1],d);OutputWriter.writeAll(d,new SourceConfig("UniProt",a[7],a[4],"UniProt",a[5],a[6]),new File(a[3]));}
 private static void fasta(String f,MappingData d)throws IOException{try(BufferedReader r=text(f)){String l;while((l=r.readLine())!=null)if(l.startsWith(">")){int p=l.indexOf('|'),q=p<0?-1:l.indexOf('|',p+1);if(q>p+1)d.entity(l.substring(p+1,q));}}}
 private static void secondary(String f,MappingData d)throws IOException{try(BufferedReader r=text(f)){String l;int n=0;while((l=r.readLine())!=null){if(++n<=31)continue;String[]x=l.trim().split("\\s+");if(x.length>=2)d.addPair(x[1],x[0]);}}}
 private static void deleted(String f,MappingData d)throws IOException{try(BufferedReader r=text(f)){String l;int n=0;while((l=r.readLine())!=null){if(++n<=27)continue;String x=l.trim();if(x.matches("[A-Za-z0-9]+"))d.addPair(MappingData.WITHDRAWN,x);}}}
 private static BufferedReader text(String f)throws IOException{InputStream in=new FileInputStream(f);if(f.endsWith(".gz"))in=new GZIPInputStream(in);return new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));}
}
