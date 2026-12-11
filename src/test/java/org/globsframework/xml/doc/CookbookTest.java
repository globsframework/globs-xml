package org.globsframework.xml.doc;

import org.globsframework.core.metamodel.GlobModel;
import org.globsframework.core.metamodel.GlobModelBuilder;
import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.GlobTypeBuilder;
import org.globsframework.core.metamodel.GlobTypeBuilderFactory;
import org.globsframework.core.metamodel.annotations.KeyField;
import org.globsframework.core.metamodel.fields.*;
import org.globsframework.core.model.Glob;
import org.globsframework.core.model.GlobRepository;
import org.globsframework.core.model.GlobRepositoryBuilder;
import org.globsframework.core.model.MutableGlob;
import org.globsframework.core.model.utils.GlobBuilder;
import org.globsframework.core.streams.GlobStream;
import org.globsframework.xml.XmlGlobStreamReader;
import org.globsframework.xml.XmlGlobWriter;
import org.globsframework.xml.custom.XmlAsNode;
import org.globsframework.xml.custom.XmlGlobBuilder;
import org.globsframework.xml.custom.XmlGlobReader;
import org.globsframework.xml.custom.XmlNS;
import org.globsframework.xml.custom.XmlValue;
import org.globsframework.xml.custom.XmlValueAsCData;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

/**
 * Executes the snippets and claims of {@code doc/cookbook.md}. When one of them changes, change the
 * other.
 */
public class CookbookTest {

    public static class Dummy {
        public static final GlobType TYPE;
        public static final IntegerField ID;
        public static final StringField NAME;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("dummy");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            NAME = builder.declareStringField("name");
            TYPE = builder.build();
        }
    }

    public static class Item {
        public static final GlobType TYPE;
        public static final IntegerField ID;
        public static final StringField NAME;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("item");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            NAME = builder.declareStringField("name", XmlAsNode.UNIQUE_INSTANCE);
            TYPE = builder.build();
        }
    }

    public static class Note {
        public static final GlobType TYPE;
        public static final IntegerField ID;
        public static final StringField TEXT;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("note");
            ID = builder.declareIntegerField("id", KeyField.ZERO);
            TEXT = builder.declareStringField("text", XmlValue.UNIQUE_GLOB);
            TYPE = builder.build();
        }
    }

    public static class Doc {
        public static final GlobType TYPE;
        public static final StringField CONTENT;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("doc");
            CONTENT = builder.declareStringField("content", XmlAsNode.UNIQUE_INSTANCE, XmlValueAsCData.UNIQUE_GLOB);
            TYPE = builder.build();
        }
    }

    public static class Circle {
        public static final GlobType TYPE;
        public static final DoubleField RADIUS;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("circle");
            RADIUS = builder.declareDoubleField("radius");
            TYPE = builder.build();
        }
    }

    public static class Rect {
        public static final GlobType TYPE;
        public static final DoubleField WIDTH;
        public static final DoubleField HEIGHT;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("rect");
            WIDTH = builder.declareDoubleField("width");
            HEIGHT = builder.declareDoubleField("height");
            TYPE = builder.build();
        }
    }

    public static class Drawing {
        public static final GlobType TYPE;
        public static final StringField TITLE;
        public static final GlobUnionField SHAPE;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("drawing");
            TITLE = builder.declareStringField("title");
            SHAPE = builder.declareGlobUnionField("shape", List.of(() -> Circle.TYPE, () -> Rect.TYPE));
            TYPE = builder.build();
        }
    }

    public static class Body {
        public static final GlobType TYPE;
        public static final StringField MESSAGE;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Body");
            MESSAGE = builder.declareStringField("message", XmlAsNode.UNIQUE_INSTANCE);
            TYPE = builder.build();
        }
    }

    public static class Envelope {
        public static final GlobType TYPE;
        public static final GlobField<Body> BODY;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("Envelope");
            builder.addAnnotation(XmlNS.create("soapenv", "http://schemas.xmlsoap.org/soap/envelope/"));
            BODY = builder.declareGlobField("Body", () -> Body.TYPE, XmlAsNode.UNIQUE_INSTANCE);
            TYPE = builder.build();
        }
    }

    private static String write(Glob glob) throws IOException {
        StringWriter writer = new StringWriter();
        XmlGlobBuilder.write(glob, writer);
        return writer.toString();
    }

    private static String roundTrip(Glob glob, java.util.function.Function<String, GlobType> accessor) throws IOException {
        String xml = write(glob);
        Glob back = XmlGlobReader.read(accessor::apply, new StringReader(xml));
        return write(back);
    }

    @Test
    public void simpleFieldsAreAttributesByDefault() throws IOException {
        MutableGlob glob = Dummy.TYPE.instantiate().set(Dummy.ID, 1).set(Dummy.NAME, "foo");
        String xml = write(glob);
        assertTrue(xml.contains("id=\"1\"") && xml.contains("name=\"foo\""), xml);
        Glob back = XmlGlobReader.read(tag -> Dummy.TYPE, new StringReader(xml));
        assertEquals(1, back.get(Dummy.ID).intValue());
        assertEquals("foo", back.get(Dummy.NAME));
        assertEquals(xml, write(back));
    }

    @Test
    public void xmlAsNodeMakesAChildNode() throws IOException {
        MutableGlob glob = Item.TYPE.instantiate().set(Item.ID, 1).set(Item.NAME, "foo");
        String xml = write(glob);
        assertTrue(xml.contains("<name>foo</name>"), xml);
        Glob back = XmlGlobReader.read(tag -> Item.TYPE, new StringReader(xml));
        assertEquals("foo", back.get(Item.NAME));
    }

    @Test
    public void xmlValueAndCDataAreTextContent() throws IOException {
        MutableGlob note = Note.TYPE.instantiate().set(Note.ID, 1).set(Note.TEXT, "hello");
        String noteXml = write(note);
        assertTrue(noteXml.contains(">hello</note>"), noteXml);
        assertEquals("hello", XmlGlobReader.read(tag -> Note.TYPE, new StringReader(noteXml)).get(Note.TEXT));

        MutableGlob doc = Doc.TYPE.instantiate().set(Doc.CONTENT, "a<b");
        String docXml = write(doc);
        assertTrue(docXml.contains("<content><![CDATA[a<b]]></content>"), docXml);
        assertEquals("a<b", XmlGlobReader.read(tag -> Doc.TYPE, new StringReader(docXml)).get(Doc.CONTENT));
    }

    @Test
    public void unionFieldKeepsTheTypeInAnAttribute() throws IOException {
        MutableGlob drawing = Drawing.TYPE.instantiate().set(Drawing.TITLE, "t")
                .set(Drawing.SHAPE, Circle.TYPE.instantiate().set(Circle.RADIUS, 1.5));
        String xml = write(drawing);
        assertTrue(xml.contains("__type__=\"circle\""), xml);
        Glob back = XmlGlobReader.read(tag -> tag.equals("drawing") ? Drawing.TYPE
                        : tag.equals("circle") ? Circle.TYPE : Rect.TYPE,
                new StringReader(xml));
        assertEquals(1.5, back.get(Drawing.SHAPE).get(Circle.RADIUS), 0.0001);
    }

    @Test
    public void namespaceOnTheType() throws IOException {
        MutableGlob envelope = Envelope.TYPE.instantiate()
                .set(Envelope.BODY, Body.TYPE.instantiate().set(Body.MESSAGE, "hi"));
        String xml = write(envelope);
        assertTrue(xml.contains("Envelope") && xml.contains("soapenv"), xml);
        Glob back = XmlGlobReader.read(tag -> Envelope.TYPE, new StringReader(xml));
        assertEquals("hi", back.get(Envelope.BODY).get(Body.MESSAGE));
    }

    public static class Receipt {
        public static final GlobType TYPE;
        public static final StringField CODE;
        public static final DoubleField AMOUNT;

        static {
            GlobTypeBuilder builder = GlobTypeBuilderFactory.create("receipt");
            builder.addAnnotation(XmlNS.create("rc", "urn:example:receipt"));
            CODE = builder.declareStringField("code");
            AMOUNT = builder.declareDoubleField("amount");
            TYPE = builder.build();
        }
    }

    @Test
    public void namespacedAttributesAndTolerantReading() throws IOException {
        String xml = write(Receipt.TYPE.instantiate().set(Receipt.CODE, "R-1").set(Receipt.AMOUNT, 2.5));
        assertEquals("<rc:receipt xmlns:rc=\"urn:example:receipt\" rc:code=\"R-1\" rc:amount=\"2.5\"/>", xml);
        java.util.List<String> tags = new java.util.ArrayList<>();
        Glob own = XmlGlobReader.read(tag -> { tags.add(tag); return Receipt.TYPE; }, new StringReader(xml));
        assertEquals(2.5, own.get(Receipt.AMOUNT));
        Glob prefixed = XmlGlobReader.read(tag -> Receipt.TYPE,
                new StringReader("<rc:receipt xmlns:rc=\"urn:example:receipt\" code=\"R-2\"/>"));
        assertEquals("R-2", prefixed.get(Receipt.CODE));
        Glob byDefault = XmlGlobReader.read(tag -> { tags.add(tag); return Receipt.TYPE; },
                new StringReader("<receipt xmlns=\"urn:example:receipt\" code=\"R-3\"/>"));
        assertEquals("R-3", byDefault.get(Receipt.CODE));
        assertEquals(java.util.List.of("receipt", "receipt"), tags);
    }

    @Test
    public void repositoryWriterEmitsTheGlobsFormat() throws Exception {
        GlobRepository repository = GlobRepositoryBuilder.init()
                .add(GlobBuilder.init(Dummy.TYPE).set(Dummy.ID, 1).set(Dummy.NAME, "foo").get())
                .get();
        StringWriter writer = new StringWriter();
        XmlGlobWriter.write(repository.getAll(Dummy.TYPE), repository, writer);
        String xml = writer.toString();
        assertTrue(xml.startsWith("<globs>") && xml.contains("<dummy id=\"1\" name=\"foo\"/>"), xml);
    }

    @Test
    public void streamReaderIteratesWithoutRepository() throws Exception {
        GlobModel model = GlobModelBuilder.create(Dummy.TYPE).get();
        String xml = "<root><dummy id='1' name='foo'/><dummy id='2' name='bar'/></root>";
        GlobStream stream = XmlGlobStreamReader.parse(xml, model);
        int count = 0;
        while (stream.next()) {
            stream.getAccessor(Dummy.NAME).getObjectValue();
            count++;
        }
        stream.close();
        assertEquals(2, count);
    }
}
