package org.netbeans.modules.oskel;

import java.util.prefs.Preferences;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import org.netbeans.api.editor.mimelookup.MimeLookup;
import org.netbeans.api.editor.mimelookup.MimePath;
import org.netbeans.api.editor.mimelookup.MimeRegistration;
import org.netbeans.api.editor.settings.SimpleValueNames;
import org.netbeans.spi.editor.typinghooks.TypedBreakInterceptor;

/**
 * The Enter key: keeps the current indentation, indents one level after an
 * unclosed bracket and splits a bracket pair onto three lines.
 *
 * <p>The decision is in {@link OskelIndentation}; this class only reads the line
 * and the editor's indent width and replaces the typed newline, so the rules
 * stay unit-testable.
 */
public final class OskelTypedBreakInterceptor implements TypedBreakInterceptor {

    @MimeRegistration(mimeType = OskelDataObject.MIME_TYPE, service = TypedBreakInterceptor.Factory.class)
    public static final class Factory implements TypedBreakInterceptor.Factory {

        @Override
        public TypedBreakInterceptor createTypedBreakInterceptor(MimePath mimePath) {
            return new OskelTypedBreakInterceptor(mimePath);
        }
    }

    private final MimePath mimePath;

    OskelTypedBreakInterceptor(MimePath mimePath) {
        this.mimePath = mimePath;
    }

    @Override
    public boolean beforeInsert(Context context) throws BadLocationException {
        return false;
    }

    @Override
    public void insert(MutableContext context) throws BadLocationException {
        Document document = context.getDocument();
        int offset = context.getBreakInsertOffset();
        String before = lineBefore(document, offset);
        String after = lineAfter(document, offset);
        OskelIndentation.Indent indent = OskelIndentation.onEnter(
                previousLine(document, offset), before, after,
                OskelIndentation.unitFor(before, indentWidth()));
        context.setText(indent.getText(), 0, indent.getCaretOffset());
    }

    /**
     * The indent width Options -&gt; Editor declares for this mime type. It is
     * read on every key press, not cached, because the user can change it while
     * a document is open.
     */
    private int indentWidth() {
        Preferences preferences = MimeLookup.getLookup(mimePath).lookup(Preferences.class);
        if (preferences == null) {
            return OskelIndentation.DEFAULT_WIDTH;
        }
        return preferences.getInt(SimpleValueNames.INDENT_SHIFT_WIDTH, OskelIndentation.DEFAULT_WIDTH);
    }

    @Override
    public void afterInsert(Context context) throws BadLocationException {
    }

    @Override
    public void cancelled(Context context) {
    }

    /** The text from the start of the line to {@code offset}. */
    static String lineBefore(Document document, int offset) throws BadLocationException {
        int start = offset;
        while (start > 0 && document.getText(start - 1, 1).charAt(0) != '\n') {
            start--;
        }
        return document.getText(start, offset - start);
    }

    /** The whole line above the one {@code offset} is on, or "" at the top. */
    static String previousLine(Document document, int offset) throws BadLocationException {
        int start = offset;
        while (start > 0 && document.getText(start - 1, 1).charAt(0) != '\n') {
            start--;
        }
        if (start == 0) {
            return "";
        }
        int end = start - 1;
        int begin = end;
        while (begin > 0 && document.getText(begin - 1, 1).charAt(0) != '\n') {
            begin--;
        }
        return document.getText(begin, end - begin);
    }

    /** The text from {@code offset} to the end of the line. */
    static String lineAfter(Document document, int offset) throws BadLocationException {
        int end = offset;
        while (end < document.getLength() && document.getText(end, 1).charAt(0) != '\n') {
            end++;
        }
        return document.getText(offset, end - offset);
    }
}
