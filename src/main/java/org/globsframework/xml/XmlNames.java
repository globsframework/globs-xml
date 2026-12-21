package org.globsframework.xml;

import org.globsframework.core.metamodel.GlobType;
import org.globsframework.core.metamodel.annotations.FieldName;
import org.globsframework.core.metamodel.fields.Field;

/**
 * XML names of types and fields: the type name, and the field name (or its {@link FieldName} annotation).
 */
public class XmlNames {

    private XmlNames() {
    }

    public static String getXmlName(GlobType globType) {
        return globType.getName();
    }

    public static String getXmlName(Field field) {
        return FieldName.getName(field);
    }
}
