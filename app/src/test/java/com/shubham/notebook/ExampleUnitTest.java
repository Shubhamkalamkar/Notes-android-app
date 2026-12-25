package com.shubham.notebook;

import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ExampleUnitTest {

    @Test
    public void isValidPassword_validatesLength() {
        assertFalse(utility.isValidPassword(null));
        assertFalse(utility.isValidPassword(""));
        assertFalse(utility.isValidPassword("12345"));
        assertTrue(utility.isValidPassword("123456"));
        assertTrue(utility.isValidPassword("securePass123"));
    }

    @Test
    public void isValidNoteTitle_rejectsBlankTitles() {
        assertFalse(utility.isValidNoteTitle(null));
        assertFalse(utility.isValidNoteTitle(""));
        assertFalse(utility.isValidNoteTitle("   \n\t  "));
        assertTrue(utility.isValidNoteTitle("Shopping List"));
    }

    @Test
    public void matchesNoteQuery_filtersTitleAndContentCaseInsensitively() {
        assertTrue(utility.matchesNoteQuery("Grocery", "Milk and oats", null));
        assertTrue(utility.matchesNoteQuery("Grocery", "Milk and oats", "   "));
        assertTrue(utility.matchesNoteQuery("Grocery", "Milk and oats", "GROC"));
        assertTrue(utility.matchesNoteQuery("Grocery", "Milk and oats", "oats"));
        assertFalse(utility.matchesNoteQuery("Grocery", "Milk and oats", "coffee"));
        assertFalse(utility.matchesNoteQuery(null, null, "test"));
    }

    @Test
    public void timestampToString_handlesNullGracefully() {
        assertEquals("", utility.timestampToString(null));
        assertEquals("", utility.formatDate(null));
        assertFalse(utility.formatDate(new Date(0)).isEmpty());
    }

    @Test
    public void getErrorMessage_returnsMessageOrFallback() {
        assertEquals("Fallback", utility.getErrorMessage(null, "Fallback"));
        assertEquals("Fallback", utility.getErrorMessage(new Exception("   "), "Fallback"));
        assertEquals("Boom", utility.getErrorMessage(new Exception("Boom"), "Fallback"));
    }
}
