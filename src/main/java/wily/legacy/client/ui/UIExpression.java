package wily.legacy.client.ui;

import java.util.HashMap;
import java.util.Map;

public final class UIExpression {
    private static final Map<String, Node> CACHE = new HashMap<>();

    public interface Resolver {
        Object resolve(String reference);
    }

    interface Node {
        Object eval(Resolver resolver);
    }

    private final String source;
    private int pos;

    private UIExpression(String source) {
        this.source = source;
    }

    public static Object eval(String expression, Resolver resolver) {
        Node node = CACHE.computeIfAbsent(expression, s -> {
            try {
                return new UIExpression(s).parse();
            } catch (RuntimeException exception) {
                return r -> 0;
            }
        });
        return node.eval(resolver);
    }

    public static boolean truthy(Object value) {
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).doubleValue() != 0;
        return value != null;
    }

    public static double number(Object value) {
        if (value instanceof Number) return ((Number) value).doubleValue();
        if (value instanceof Boolean) return (Boolean) value ? 1 : 0;
        return 0;
    }

    private Node parse() {
        Node node = parseOr();
        skipSpaces();
        if (pos < source.length()) throw new IllegalStateException(source);
        return node;
    }

    private void skipSpaces() {
        while (pos < source.length() && Character.isWhitespace(source.charAt(pos))) pos++;
    }

    private boolean accept(String token) {
        skipSpaces();
        if (source.startsWith(token, pos)) {
            pos += token.length();
            return true;
        }
        return false;
    }

    private Node parseOr() {
        Node left = parseAnd();
        while (accept("||")) {
            Node a = left;
            Node b = parseAnd();
            left = r -> truthy(a.eval(r)) || truthy(b.eval(r));
        }
        return left;
    }

    private Node parseAnd() {
        Node left = parseAdditive();
        while (accept("&&")) {
            Node a = left;
            Node b = parseAdditive();
            left = r -> truthy(a.eval(r)) && truthy(b.eval(r));
        }
        return left;
    }

    private Node parseAdditive() {
        Node left = parseMultiplicative();
        while (true) {
            if (accept("+")) left = binary(left, parseMultiplicative(), '+');
            else if (accept("-")) left = binary(left, parseMultiplicative(), '-');
            else return left;
        }
    }

    private Node parseMultiplicative() {
        Node left = parseUnary();
        while (true) {
            if (accept("*")) left = binary(left, parseUnary(), '*');
            else if (accept("/")) left = binary(left, parseUnary(), '/');
            else if (accept("%")) left = binary(left, parseUnary(), '%');
            else return left;
        }
    }

    private Node parseUnary() {
        if (accept("-")) {
            Node inner = parseUnary();
            return r -> {
                Object value = inner.eval(r);
                if (value instanceof Integer) return -(Integer) value;
                return -number(value);
            };
        }
        if (accept("!")) {
            Node inner = parseUnary();
            return r -> !truthy(inner.eval(r));
        }
        return parsePrimary();
    }

    private Node parsePrimary() {
        skipSpaces();
        if (accept("(")) {
            Node inner = parseOr();
            if (!accept(")")) throw new IllegalStateException(source);
            return inner;
        }
        if (accept("${")) {
            int end = source.indexOf('}', pos);
            if (end < 0) throw new IllegalStateException(source);
            String reference = source.substring(pos, end).trim();
            pos = end + 1;
            return r -> r.resolve(reference);
        }
        int start = pos;
        while (pos < source.length() && (Character.isDigit(source.charAt(pos)) || source.charAt(pos) == '.')) pos++;
        if (pos > start) {
            String text = source.substring(start, pos);
            Object value = text.contains(".") ? (Object) Double.parseDouble(text) : (Object) Integer.parseInt(text);
            return r -> value;
        }
        while (pos < source.length() && Character.isLetter(source.charAt(pos))) pos++;
        String word = source.substring(start, pos);
        if (word.equals("true")) return r -> true;
        if (word.equals("false")) return r -> false;
        throw new IllegalStateException(source);
    }

    private static Node binary(Node a, Node b, char op) {
        return r -> {
            Object left = a.eval(r);
            Object right = b.eval(r);
            if (left instanceof Integer && right instanceof Integer) {
                int x = (Integer) left;
                int y = (Integer) right;
                switch (op) {
                    case '+': return x + y;
                    case '-': return x - y;
                    case '*': return x * y;
                    case '/': return y == 0 ? 0 : x / y;
                    default: return y == 0 ? 0 : x % y;
                }
            }
            double x = number(left);
            double y = number(right);
            switch (op) {
                case '+': return x + y;
                case '-': return x - y;
                case '*': return x * y;
                case '/': return y == 0 ? 0 : x / y;
                default: return y == 0 ? 0 : x % y;
            }
        };
    }
}
