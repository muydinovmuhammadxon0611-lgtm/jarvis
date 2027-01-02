package uz.jarvis;

import java.math.*;
import java.util.regex.*;

public class Calc {
    static final Pattern P = Pattern.compile("(?:what is |what's |calculate )?(-?\\d+(?:\\.\\d+)?)\\s*"
            + "(\\+|plus|-|minus|\\*|x|×|times|multiplied by|/|÷|divided by|over|percent of|% of)\\s*"
            + "(-?\\d+(?:\\.\\d+)?)");

    // hisoblay olmasa null qaytaradi
    static String answer(String c) {
        Matcher m = P.matcher(c.replaceAll("(?<=\\d),(?=\\d{3})", ""));
        if (!m.matches()) return null;
        BigDecimal a = new BigDecimal(m.group(1)), b = new BigDecimal(m.group(3)), r;
        String op = m.group(2);
        if (op.equals("+") || op.equals("plus")) r = a.add(b);
        else if (op.equals("-") || op.equals("minus")) r = a.subtract(b);
        else if (op.startsWith("percent") || op.startsWith("%")) r = a.multiply(b).movePointLeft(2);
        else if (op.equals("/") || op.equals("÷") || op.equals("divided by") || op.equals("over")) {
            if (b.signum() == 0) return "I cannot divide by zero";
            r = a.divide(b, 4, RoundingMode.HALF_UP);
        } else r = a.multiply(b);
        return "The answer is " + r.stripTrailingZeros().toPlainString();
    }
}
