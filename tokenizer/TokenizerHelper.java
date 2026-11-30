package tokenizer;
import exceptions.parsingExceptions.*;

/*
Helper functions for the Tokenizer.
Package-private on purpose so that only the parser package can use them.
*/
final class TokenizerHelper {

    // Reads a subscript. pos must be ON the '_'.
    // Appends "_" + subscript to name (so k_{12} -> k_12, x_1 -> x_1)
    // Returns the position of the LAST character it used, so the caller does pos++ like every other branch
        // Reads a subscript. pos must be ON the '_'.
    // Appends "_" + subscript to name (so k_{12} -> k_12, x_1 -> x_1)
    // Returns the position of the LAST character it used, so the caller does pos++ like every other branch
    static int readSubscript(String input, int pos, StringBuilder name) {
        // Nothing after the '_' at all
        if (pos+1 >= input.length()) throw new EmptySubscriptException(pos+1);

        pos++;
        char c = input.charAt(pos);

        // Case 1: one letter or digit -> x_1, x_a
        if (Character.isLetterOrDigit(c)) {
            name.append('_').append(c);
            return pos;
        }

        // Case 2: braces -> k_{12}
        if (c == '{') {
            int braceCol = pos+1;                    // remember where '{' was, for the error
            boolean closed = false;
            StringBuilder subscript = new StringBuilder();

            while (pos+1 < input.length()) {
                pos++;
                c = input.charAt(pos);
                if (c == '}') { closed = true; break; }
                if (c == ' ') continue;
                subscript.append(c);
            }

            // Checks go AFTER the loop, once we know why it stopped
            if (!closed) throw new SubscriptNotClosedException(braceCol);
            if (subscript.isEmpty()) throw new EmptySubscriptException(braceCol);

            name.append('_').append(subscript);
            return pos;                              // pos is on the '}'
        }

        // Case 3: something weird after '_' like x_+
        throw new UnexpectedCharacterException(pos+1, c);
    }
}