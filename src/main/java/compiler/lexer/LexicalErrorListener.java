package compiler.lexer;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

import java.util.ArrayList;
import java.util.List;

// Catches lexical errors (unrecognized characters like @, #, $)
// - Overrides ANTLR's default error listener
// - syntaxError() is called by the lexer when a character matches no token rule
// - Collects all errors in a list (does NOT stop at first error)
public class LexicalErrorListener extends BaseErrorListener {
    private final List<String> errors = new ArrayList<>();

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                            int line, int charPositionInLine, String msg,
                            RecognitionException e) {
        errors.add("Line " + line + ":" + charPositionInLine + " Lexical Error: " + msg);
    }

    public List<String> getErrors() {
        return errors;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }
}
