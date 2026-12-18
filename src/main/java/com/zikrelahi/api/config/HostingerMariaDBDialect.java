
package com.zikrelahi.api.config;

import org.hibernate.dialect.MariaDBDialect;
import org.hibernate.type.SqlTypes;

import java.sql.Types;

/**
 * MariaDB compatibility dialect for Hibernate 6.5.
 *
 * MariaDB stores JSON using LONGTEXT with JSON validation
 * enforced by CHECK constraints.
 *
 * Hibernate maps JsonNode fields using SqlTypes.JSON.
 * Treat the database LONGVARCHAR representation as equivalent.
 */
public class HostingerMariaDBDialect extends MariaDBDialect {

    @Override
    public boolean equivalentTypes(int typeCode1, int typeCode2) {

        boolean jsonLongTextEquivalent =
                (typeCode1 == SqlTypes.JSON
                        && typeCode2 == Types.LONGVARCHAR)
                ||
                (typeCode1 == Types.LONGVARCHAR
                        && typeCode2 == SqlTypes.JSON);

        return jsonLongTextEquivalent
                || super.equivalentTypes(typeCode1, typeCode2);
    }
}
