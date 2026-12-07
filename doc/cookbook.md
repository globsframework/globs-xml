# globs-xml cookbook

`org.globsframework:globs-xml` — read and write XML with Globs, built on
[saxstack](https://github.com/globsframework/saxstack): only the branch being read or written is held in
memory. Read the core cookbook first (declaring a type, set/unset). Every snippet is executed by
`src/test/java/org/globsframework/xml/doc/CookbookTest.java`: keep the two in sync.

```java
import org.globsframework.xml.custom.*;   // XmlGlobReader, XmlGlobBuilder, XmlAsNode, XmlValue, XmlNS, …
```

## Default mapping: simple fields are attributes, sub-Globs are nodes

A type named `dummy` with an integer field `id` and a string field `name` maps to `<dummy id="1" name="foo"/>`:

```java
StringWriter writer = new StringWriter();
XmlGlobBuilder.write(glob, writer);                                  // write
Glob back = XmlGlobReader.read(tag -> Dummy.TYPE, new StringReader(writer.toString()));   // read
```

- The reader takes a `GlobTypeAccessor` — a function from the **tag name** to the `GlobType` to instantiate —
  so one reader serves a model resolved at runtime.
- `XmlGlobBuilder.write(glob, writer, true)` and `XmlGlobReader.read(accessor, reader, true)` flip the
  default: every simple field becomes a child node instead of an attribute.
- A `GlobField` / `GlobArrayField` becomes a child node named after the field. A union field adds a
  `__type__` attribute holding the tag name of the actual value, and that tag survives the round trip.

## Moving a field between attribute, node and text

| Annotation | Effect on a field |
| --- | --- |
| `XmlAsNode` | child node instead of an attribute; `create(name, mandatory)` renames it and makes it required |
| `XmlValue` | the field is the tag's text content |
| `XmlValueAsCData` | on an `XmlAsNode` field, its text is wrapped in a `CDATA` section |
| `ValueIsXml` | the String field already holds XML — written through untouched, read back verbatim |
| `XmlExportDateFormat` | the pattern (and zone) used to render a date/time field |
| `XmlNS` (on the type) | declares the namespace prefix and URL of that node |
| `XmlUseParentNS` | the node reuses its parent's namespace instead of declaring its own |

```java
NAME = builder.declareStringField("name", XmlAsNode.UNIQUE_INSTANCE);   // <item id="1"><name>foo</name></item>
TEXT = builder.declareStringField("text", XmlValue.UNIQUE_GLOB);         // <note id="1">hello</note>
CONTENT = builder.declareStringField("content", XmlAsNode.UNIQUE_INSTANCE, XmlValueAsCData.UNIQUE_GLOB);
// <doc><content><![CDATA[a<b]]></content></doc>
```

## Namespaces

```java
builder.addAnnotation(XmlNS.create("soapenv", "http://schemas.xmlsoap.org/soap/envelope/"));
```

Reading is tolerant about how the document declares namespaces: the same Glob comes back whether the peer
uses a prefix or a default `xmlns` on the node.

## Repository-oriented API: the `<globs>` format

Next to the annotation-driven mapping, the `org.globsframework.xml` package works against a whole
`GlobRepository`, in the `<globs><type field='...'/></globs>` format core uses for its own test data.
`XmlGlobParser.parse(model, repository, reader, "globs")` reads such a document into a repository, and
`XmlChangeSetWriter` / `XmlChangeSetParser` do the same for a `ChangeSet`. To write, or to read a large
document without holding it all in a repository:

```java
GlobModel model = GlobModelBuilder.create(Dummy.TYPE).get();
GlobRepository repository = GlobRepositoryBuilder.init()
        .add(GlobBuilder.init(Dummy.TYPE).set(Dummy.ID, 1).set(Dummy.NAME, "foo").get())
        .get();
XmlGlobWriter.write(repository.getAll(Dummy.TYPE), repository, writer);   // <globs><dummy id="1" name="foo"/></globs>

GlobStream stream = XmlGlobStreamReader.parse("<root><dummy id='1' name='foo'/></root>", model);
while (stream.next()) {
    Object name = stream.getAccessor(Dummy.NAME).getObjectValue();       // value of the current row
}
stream.close();
```

## Pitfalls

- The default mapping (attributes) is the opposite of what most hand-written XML looks like; pass `true` for
  `defaultToXmlNode` when the document uses nodes for simple values.
- Reading is strict about types: `id='abc'` for an integer field throws. Use `XmlGlobParser.parseIgnoreError`
  (repository API only) to skip bad rows instead.
