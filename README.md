# Globs XML

Parse and generate XML from a [Glob](https://globsframework.org). The `GlobType` describes the document —
its fields are the attributes and the child nodes — and annotations move a field between attribute, node,
text value and CDATA, or attach a namespace. Built on
[saxstack](https://github.com/globsframework/saxstack): the document is read through SAX and written as a
stream, never loaded as a DOM.

## Requirements

Java 21, `org.globsframework:globs` and `saxstack`.

## Installation

```xml
<dependency>
    <groupId>org.globsframework</groupId>
    <artifactId>globs-xml</artifactId>
    <version>5.5.0</version>
</dependency>
```

## Reading and writing a Glob

By default every simple field is an **attribute**. Exporting a Glob named `dummyObject` with two fields `id`
and `name` produces:

```xml
<dummyObject id='1' name='foo'/>
```

```java
XmlGlobBuilder.write(glob, writer);                              // write
Glob glob = XmlGlobReader.read(globTypeName -> GlobType, reader); // read
```

The reader takes a `GlobTypeAccessor` — a function from the tag name to the `GlobType` to instantiate — so
the same reader serves a model resolved at runtime. `XmlGlobBuilder.write(glob, writer, true)` and
`XmlGlobReader.read(accessor, reader, true)` flip the default the other way: every field becomes a node
instead of an attribute.

## Annotations

| Annotation | Effect on a field |
| --- | --- |
| `XmlAsNode` | the field becomes a child node instead of an attribute; `create(name, mandatory)` renames it and makes it required |
| `XmlValue` | the field is the tag's text content |
| `XmlValueAsCData` | same, wrapped in a `CDATA` section |
| `ValueIsXml` | the String field already holds XML — it is written through untouched and read back verbatim |
| `XmlExportDateFormat` | the pattern (and zone) used to render a date/time field |
| `XmlNS` (on the type) | declares the namespace prefix and URL of that node |
| `XmlUseParentNS` | the node reuses its parent's namespace instead of declaring its own |

With `XmlAsNode` on `name`:

```xml
<dummyObject id='1'>
   <name>foo</name>
</dummyObject>
```

With `XmlValue` or `XmlValueAsCData`:

```xml
<dummyObject id='1'>foo</dummyObject>
```

With `ValueIsXml`, a String field carrying `<hello><a>data</a></hello>` round-trips as that subtree:

```xml
<DataWithInnerXml name="toto"><SUB_XML><hello><a>data</a></hello></SUB_XML></DataWithInnerXml>
```

## Namespaces

Inner objects are inserted as nodes, and `XmlNS` / `XmlUseParentNS` decide the prefixes — a real example:

```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ns="http://www.cegid.fr/Retail/1.0">
   <soapenv:Body>
      <ns:GetCustomerDetail>
         <ns:customerId>001000000018</ns:customerId>
         <ns:priosWithParentNS xmlns:prios="http://www.cegid.fr/Retail/1.0">
            <prios:customerId>001000000018</prios:customerId>
         </ns:priosWithParentNS>
      </ns:GetCustomerDetail>
   </soapenv:Body>
</soapenv:Envelope>
```

```java
GlobTypeBuilder typeBuilder = GlobTypeBuilderFactory.create("Envelope");
typeBuilder.addAnnotation(XmlNS.create("soapenv", "http://schemas.xmlsoap.org/soap/envelope/"));
header = typeBuilder.declareStringField("Header", XmlAsNode.UNIQUE_INSTANCE);
body   = typeBuilder.declareGlobField("Body", () -> Y2SoapBodyType.TYPE);
```

Reading is tolerant about how the document declares them: the same Glob comes back whether the peer uses a
prefix or a default `xmlns` on the node.

## Reading a large document as a stream

`XmlGlobStreamReader` reads a flat document row by row — one Glob per child tag, simple fields as
attributes — without building them all:

```java
GlobModel model = GlobModelBuilder.create(Dummy.TYPE).get();
GlobStream stream = XmlGlobStreamReader.parse("<root><dummy id='1' name='foo'/></root>", model);
while (stream.next()) {
    Object name = stream.getAccessor(Dummy.NAME).getObjectValue();   // value of the current row
}
stream.close();
```

The repository-oriented API that used to sit here — `XmlGlobParser` / `XmlGlobWriter` (the
`<globs><type field='...'/></globs>` format) and `XmlChangeSetParser` / `XmlChangeSetWriter` — moved to
globs-ui (`org.globsframework.ui.xml`), next to `GlobRepository` and `ChangeSet`.

## Building

```bash
mvn -o test
```

## License

Apache License 2.0 — see <https://www.apache.org/licenses/LICENSE-2.0.txt>.

## Links

- [Globs Framework](https://globsframework.org)
- [GitHub repository](https://github.com/globsframework/globs-xml)
- [saxstack](https://github.com/globsframework/saxstack) — the SAX layer underneath
