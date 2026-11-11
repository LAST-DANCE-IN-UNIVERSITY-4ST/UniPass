package vn.unipass.logging;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.hibernate.Hibernate;
import org.hibernate.collection.spi.PersistentCollection;
import org.hibernate.proxy.HibernateProxy;

/**
 * Renders a database row as {@code memberName=value}. Secret members are named but not printed.
 */
public final class DebugFieldFormat {

    private static final int MAX_VALUE = 2000;
    private static final int MAX_DEPTH = 2;
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final Pattern ASSIGNED = Pattern.compile("([A-Za-z_][A-Za-z0-9_]*)\\s*(?:=|\\+|-)\\s*\\?");

    private DebugFieldFormat() {}

    public static String entityLine(String action, Object entity, Object id, String[] names, Object[] state, Object[] previous) {
        StringBuilder text = new StringBuilder();
        text.append(action).append(' ').append(Hibernate.getClass(entity).getSimpleName());
        if (id != null) {
            text.append(" id=").append(id);
        }
        if (names == null || state == null) {
            return text.toString();
        }
        for (int i = 0; i < names.length && i < state.length; i++) {
            String shown = value(names[i], state[i]);
            if (previous != null && i < previous.length && !same(previous[i], state[i])) {
                shown = shown + " (trước đó " + value(names[i], previous[i]) + ")";
            }
            text.append(" | ").append(names[i]).append('=').append(shown);
        }
        return text.toString();
    }

    public static String sqlLine(String sql, Object[] args, Object result) {
        StringBuilder text = new StringBuilder();
        text.append(verb(sql)).append(' ').append(table(sql));
        List<String> names = columnNames(sql);
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                String name = i < names.size() ? names.get(i) : "p" + (i + 1);
                text.append(" | ").append(name).append('=').append(value(name, args[i]));
            }
        }
        String rendered = renderResult(result);
        if (!rendered.isEmpty()) {
            text.append(" | kết quả=").append(rendered);
        }
        return text.toString();
    }

    public static String value(String memberName, Object raw) {
        if (secret(memberName)) {
            return "<đã ẩn>";
        }
        if (raw == null) {
            return "null";
        }
        if (raw instanceof byte[] bytes) {
            return "byte[" + bytes.length + "]";
        }
        if (raw.getClass().isArray()) {
            return array(raw);
        }
        if (raw instanceof HibernateProxy proxy) {
            return proxy.getHibernateLazyInitializer().getEntityName()
                    + "#" + proxy.getHibernateLazyInitializer().getIdentifier();
        }
        if (raw instanceof PersistentCollection collection) {
            if (!collection.wasInitialized()) {
                return "<collection>";
            }
            if (raw instanceof java.util.Collection<?> values) {
                return "collection[" + values.size() + "]";
            }
            return "<collection>";
        }
        if (raw.getClass().isRecord()) {
            return record(raw);
        }
        if (raw instanceof Enum<?> enumerated) {
            return enumerated.name();
        }
        if (raw.getClass().getName().startsWith("vn.unipass.entity.")) {
            return raw.getClass().getSimpleName();
        }
        if (raw.getClass().getName().startsWith("vn.unipass.") && DEPTH.get() < MAX_DEPTH) {
            return members(raw);
        }
        String text = String.valueOf(raw).replaceAll("\\s+", " ").trim();
        if (text.length() > MAX_VALUE) {
            return text.substring(0, MAX_VALUE) + "…";
        }
        return text;
    }

    public static boolean secret(String memberName) {
        if (memberName == null) {
            return false;
        }
        String lower = memberName.toLowerCase(Locale.ROOT);
        // Hide the secret itself. A related flag or clock (mustChangePassword, pinSetAt, tokenLast4, tapInId) stays visible.
        if (lower.contains("password") && !lower.contains("changedat") && !lower.startsWith("mustchange")) {
            return true;
        }
        return lower.equals("pin")
                || lower.equals("currentpin")
                || lower.equals("newpin")
                || lower.equals("oldpin")
                || lower.contains("pinhash")
                || lower.contains("pincode")
                || lower.contains("otphash")
                || lower.contains("codehash")
                || lower.equals("otp")
                || lower.contains("tokenhash")
                || lower.equals("token")
                || lower.contains("phonehash")
                || lower.contains("idnumberhash")
                || lower.contains("secrethash")
                || lower.contains("hashsecret")
                || lower.contains("securehash")
                || lower.contains("secretenc")
                || lower.equals("secret")
                || lower.contains("pepper")
                || lower.contains("cipher")
                || lower.contains("signature")
                || lower.contains("salt");
    }

    static List<String> columnNames(String sql) {
        String lower = sql.toLowerCase(Locale.ROOT);
        int valuesAt = lower.indexOf(" values");
        int open = sql.indexOf('(');
        if (lower.startsWith("insert") && open >= 0 && valuesAt > open) {
            String inside = sql.substring(open + 1, valuesAt);
            int close = inside.lastIndexOf(')');
            if (close >= 0) {
                inside = inside.substring(0, close);
            }
            List<String> names = new ArrayList<>();
            for (String part : inside.split(",")) {
                String name = part.trim().replace("\"", "");
                if (!name.isEmpty()) {
                    names.add(name);
                }
            }
            return names;
        }
        List<String> names = new ArrayList<>();
        Matcher matcher = ASSIGNED.matcher(sql);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    private static String renderResult(Object result) {
        if (result == null || result instanceof Number || result instanceof CharSequence) {
            return result == null ? "" : value("kết quả", result);
        }
        if (result instanceof List<?> rows) {
            if (rows.isEmpty()) {
                return "[]";
            }
            StringBuilder text = new StringBuilder();
            int limit = Math.min(rows.size(), 40);
            for (int i = 0; i < limit; i++) {
                if (i > 0) {
                    text.append(" ;; ");
                }
                text.append(value("row", rows.get(i)));
            }
            if (rows.size() > limit) {
                text.append(" ;; … ").append(rows.size() - limit).append(" dòng nữa");
            }
            return text.toString();
        }
        return value("kết quả", result);
    }

    private static String array(Object raw) {
        int length = java.lang.reflect.Array.getLength(raw);
        StringBuilder text = new StringBuilder("[");
        int limit = Math.min(length, 30);
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(value("item", java.lang.reflect.Array.get(raw, i)));
        }
        if (length > limit) {
            text.append(", …").append(length - limit);
        }
        return text.append(']').toString();
    }

    /** Declared fields of a DTO or dashboard row, so a class without toString still prints member=value. */
    private static String members(Object raw) {
        DEPTH.set(DEPTH.get() + 1);
        try {
            StringBuilder text = new StringBuilder(raw.getClass().getSimpleName()).append('{');
            boolean any = false;
            for (Class<?> type = raw.getClass(); type != null && type.getName().startsWith("vn.unipass."); type = type.getSuperclass()) {
                for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                        continue;
                    }
                    if (any) {
                        text.append(", ");
                    }
                    any = true;
                    Object fieldValue;
                    try {
                        field.setAccessible(true);
                        fieldValue = field.get(raw);
                    } catch (ReflectiveOperationException | RuntimeException exception) {
                        fieldValue = "<không đọc được>";
                    }
                    text.append(field.getName()).append('=').append(value(field.getName(), fieldValue));
                }
            }
            return text.append('}').toString();
        } finally {
            int next = DEPTH.get() - 1;
            if (next <= 0) {
                DEPTH.remove();
            } else {
                DEPTH.set(next);
            }
        }
    }

    private static String record(Object raw) {
        StringBuilder text = new StringBuilder(raw.getClass().getSimpleName()).append('{');
        RecordComponent[] components = raw.getClass().getRecordComponents();
        for (int i = 0; i < components.length; i++) {
            if (i > 0) {
                text.append(", ");
            }
            RecordComponent component = components[i];
            Object field = null;
            try {
                field = component.getAccessor().invoke(raw);
            } catch (ReflectiveOperationException exception) {
                field = "<không đọc được>";
            }
            text.append(component.getName()).append('=').append(value(component.getName(), field));
        }
        return text.append('}').toString();
    }

    private static boolean same(Object left, Object right) {
        if (left instanceof byte[] || right instanceof byte[]) {
            return left instanceof byte[] && right instanceof byte[] && java.util.Arrays.equals((byte[]) left, (byte[]) right);
        }
        return java.util.Objects.equals(left, right);
    }

    private static String verb(String sql) {
        String trimmed = sql.stripLeading().toLowerCase(Locale.ROOT);
        int space = trimmed.indexOf(' ');
        return (space < 0 ? trimmed : trimmed.substring(0, space)).toUpperCase(Locale.ROOT);
    }

    private static String table(String sql) {
        String padded = " " + sql.toLowerCase(Locale.ROOT);
        for (String marker : List.of(" into ", " update ", " from ", " join ")) {
            int at = padded.indexOf(marker);
            if (at < 0) {
                continue;
            }
            String rest = sql.substring(at + marker.length() - 1).stripLeading();
            int end = rest.length();
            for (int i = 0; i < rest.length(); i++) {
                char ch = rest.charAt(i);
                if (ch == ' ' || ch == '(' || ch == '\n' || ch == '\r') {
                    end = i;
                    break;
                }
            }
            return rest.substring(0, end).replace("\"", "");
        }
        return "sql";
    }
}
