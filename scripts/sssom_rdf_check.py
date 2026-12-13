"""Helper for convert_sssom.sh; runs inside the sssom-py environment (rdflib is one of its dependencies).

  python sssom_rdf_check.py owl2xml <owl.ttl> <out.owl>   OWL in Turtle syntax -> RDF/XML (.owl)
  python sssom_rdf_check.py check <base>                   parse <base>.ttl, <base>.owl and <base>.json

sssom-py writes its OWL output in Turtle syntax; RDF/XML is the most widely read OWL syntax,
so the .owl file is re-serialised. "check" fails if a file does not parse or is empty.
"""
import json
import sys

from rdflib import Graph


def owl2xml(source, target):
    graph = Graph()
    graph.parse(source, format="turtle")
    graph.serialize(destination=target, format="xml")


def check(base):
    for path, fmt in ((base + ".ttl", "turtle"), (base + ".owl", "xml")):
        graph = Graph()
        graph.parse(path, format=fmt)
        if len(graph) == 0:
            sys.exit(f"ERROR: {path} has no triples")
        print(f"OK  {path}: {len(graph)} triples")
    with open(base + ".json", encoding="utf-8") as handle:
        data = json.load(handle)
    mappings = data.get("mappings", [])
    if not mappings:
        sys.exit(f"ERROR: {base}.json has no mappings")
    print(f"OK  {base}.json: {len(mappings)} mappings")


if __name__ == "__main__":
    if len(sys.argv) == 4 and sys.argv[1] == "owl2xml":
        owl2xml(sys.argv[2], sys.argv[3])
    elif len(sys.argv) == 3 and sys.argv[1] == "check":
        check(sys.argv[2])
    else:
        sys.exit(__doc__)
