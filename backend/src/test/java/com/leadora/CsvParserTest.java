package com.leadora;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvParserTest {
    @SuppressWarnings("unchecked")
    private List<List<String>> parse(String s) throws Exception {
        Class<?> c = Class.forName("com.leadora.service.CsvParser");
        Method m = c.getDeclaredMethod("parse", String.class);
        m.setAccessible(true);
        return (List<List<String>>) m.invoke(null, s);
    }

    @Test
    void handlesQuotesAndEmbeddedCommas() throws Exception {
        var rows = parse("name,company\r\n\"Doe, Jane\",\"Acme \"\"Corp\"\"\"\n");
        assertEquals(2, rows.size());
        assertEquals("Doe, Jane", rows.get(1).get(0));
        assertEquals("Acme \"Corp\"", rows.get(1).get(1));
    }
}
