package org.sec2pri;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

public final class HmdbXml {
    private HmdbXml() {}
    public static void main(String[] args) throws Exception {
        if(args.length!=5) throw new IllegalArgumentException("Usage: HmdbXml <input.zip> <outputDir> <version> <date> <provider>");
        MappingData data=new MappingData();
        try(ZipFile zip=new ZipFile(args[0])) { Enumeration<? extends ZipEntry> en=zip.entries(); while(en.hasMoreElements()){ ZipEntry e=en.nextElement(); if(!e.isDirectory()&&e.getName().endsWith(".xml")) try(InputStream is=zip.getInputStream(e)){ parse(is,data); } } }
        OutputWriter.writeAll(data,new SourceConfig("HMDB","Ch",args[2],"HMDB",args[3],args[4]),new File(args[1]));
    }
    static void parse(InputStream input, MappingData data) throws Exception {
        SAXParserFactory f=SAXParserFactory.newInstance(); f.setNamespaceAware(true); f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true); f.setFeature("http://xml.org/sax/features/external-general-entities",false); f.setFeature("http://xml.org/sax/features/external-parameter-entities",false); f.newSAXParser().parse(input,new Handler(data));
    }
    private static final class Handler extends DefaultHandler {
        final MappingData data; final Deque<String> path=new ArrayDeque<>(); final StringBuilder text=new StringBuilder(); String id="",name=""; List<String> sec=new ArrayList<>(),syn=new ArrayList<>();
        Handler(MappingData data){this.data=data;}
        public void startElement(String u,String l,String q,Attributes a){String e=l.isEmpty()?q:l;path.push(e);text.setLength(0);if("metabolite".equals(e)){id="";name="";sec.clear();syn.clear();}}
        public void characters(char[] c,int s,int n){text.append(c,s,n);}
        public void endElement(String u,String l,String q)throws SAXException{String e=l.isEmpty()?q:l,v=text.toString().trim(),p=parent(); if("accession".equals(e)&&"metabolite".equals(p)&&id.isEmpty())id=v; else if("name".equals(e)&&"metabolite".equals(p))name=v; else if("accession".equals(e)&&"secondary_accessions".equals(p))sec.add(v); else if("synonym".equals(e)&&"synonyms".equals(p))syn.add(v); else if("metabolite".equals(e)&&!id.isEmpty()){MappingData.Entity x=data.entity(id);x.setLabel(name);for(String s:sec)data.addPair(id,name,s,"");for(String s:syn)x.addSynonym(s);} path.pop();text.setLength(0);}
        String parent(){if(path.size()<2)return"";String c=path.pop(),p=path.peek();path.push(c);return p;}
    }
}
